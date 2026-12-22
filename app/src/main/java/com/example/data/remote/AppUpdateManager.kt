package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

class AppUpdateManager(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val updatesDir: File
        get() = File(appContext.cacheDir, UPDATES_DIR_NAME).apply { mkdirs() }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Volatile
    private var activeCall: Call? = null

    /**
     * Removes downloaded APK files once the app has been upgraded to that version (or newer),
     * as well as any stale partial/temporary download files.
     */
    fun cleanupAfterUpgrade(currentVersion: String = BuildConfig.VERSION_NAME) {
        val dir = File(appContext.cacheDir, UPDATES_DIR_NAME)
        if (!dir.exists()) return

        val pendingVersion = prefs.getString(KEY_PENDING_VERSION, null)
        val pendingFileName = prefs.getString(KEY_PENDING_APK_NAME, null)
        val upgradeCompleted = !pendingVersion.isNullOrBlank() &&
            !VersionComparator.isNewerVersion(pendingVersion, currentVersion)

        dir.listFiles()?.forEach { file ->
            when {
                file.name.endsWith(".part") || file.name.endsWith(".tmp") -> {
                    file.delete()
                }
                upgradeCompleted -> {
                    file.delete()
                }
                pendingFileName.isNullOrBlank() || file.name != pendingFileName -> {
                    file.delete()
                }
            }
        }

        if (upgradeCompleted || pendingFileName.isNullOrBlank()) {
            clearPendingMetadata()
        }
    }

    /**
     * Deletes every file inside the private updates cache folder.
     */
    fun cleanupAllUpdateFiles() {
        val dir = File(appContext.cacheDir, UPDATES_DIR_NAME)
        if (dir.exists()) {
            dir.listFiles()?.forEach { it.delete() }
        }
        clearPendingMetadata()
    }

    fun getPendingApkFile(): File? {
        val name = prefs.getString(KEY_PENDING_APK_NAME, null) ?: return null
        val file = File(updatesDir, name)
        return file.takeIf { it.exists() && it.length() > 0L }
    }

    fun cancelActiveDownload() {
        activeCall?.cancel()
        activeCall = null
    }

    suspend fun downloadApk(
        url: String,
        versionName: String,
        fileName: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        if (!url.startsWith("https://", ignoreCase = true)) {
            throw IOException("URL unduhan tidak valid atau tidak aman.")
        }

        val safeName = sanitizeFileName(fileName, versionName)
        val targetFile = File(updatesDir, safeName)
        val partFile = File(updatesDir, "$safeName.part")

        // Remove older cached files before downloading a fresh APK
        updatesDir.listFiles()?.forEach { file ->
            if (file.name != safeName && file.name != "$safeName.part") {
                file.delete()
            }
        }
        if (partFile.exists()) {
            partFile.delete()
        }

        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/octet-stream, application/vnd.android.package-archive")
            .build()

        val call = client.newCall(request)
        activeCall = call

        try {
            val response = call.execute()
            response.use { res ->
                if (!res.isSuccessful) {
                    throw IOException("Gagal mengunduh update (HTTP ${res.code}).")
                }
                val body = res.body ?: throw IOException("File update kosong dari server.")
                val totalBytes = body.contentLength()
                var downloadedBytes = 0L
                var lastEmitTime = 0L

                onProgress(0L, totalBytes)

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE * 2)
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitTime >= PROGRESS_EMIT_INTERVAL_MS ||
                                (totalBytes > 0L && downloadedBytes >= totalBytes)
                            ) {
                                lastEmitTime = now
                                onProgress(downloadedBytes, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }

                if (downloadedBytes <= 0L) {
                    throw IOException("File update yang diunduh kosong.")
                }

                if (targetFile.exists()) {
                    targetFile.delete()
                }
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }

                prefs.edit()
                    .putString(KEY_PENDING_APK_NAME, targetFile.name)
                    .putString(KEY_PENDING_VERSION, versionName)
                    .apply()

                targetFile
            }
        } catch (e: CancellationException) {
            partFile.delete()
            throw e
        } catch (e: Exception) {
            partFile.delete()
            throw e
        } finally {
            activeCall = null
        }
    }

    fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createInstallIntent(apkFile: File): Intent {
        val apkUri: Uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            apkFile,
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun createUnknownSourcesIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    private fun clearPendingMetadata() {
        prefs.edit()
            .remove(KEY_PENDING_APK_NAME)
            .remove(KEY_PENDING_VERSION)
            .apply()
    }

    private fun sanitizeFileName(rawName: String, versionName: String): String {
        val cleaned = rawName.trim().replace(Regex("[^A-Za-z0-9._-]"), "_")
        return when {
            cleaned.isBlank() -> "Alurna-${versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")}.apk"
            cleaned.endsWith(".apk", ignoreCase = true) -> cleaned
            else -> "$cleaned.apk"
        }
    }

    companion object {
        private const val PREFS_NAME = "alurna_update_prefs"
        private const val UPDATES_DIR_NAME = "updates"
        private const val KEY_PENDING_APK_NAME = "pending_apk_name"
        private const val KEY_PENDING_VERSION = "pending_version"
        private const val PROGRESS_EMIT_INTERVAL_MS = 100L

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 KB"
            val kb = bytes / 1024.0
            val mb = kb / 1024.0
            return if (mb >= 1.0) {
                String.format(Locale("id", "ID"), "%.1f MB", mb)
            } else {
                String.format(Locale("id", "ID"), "%.0f KB", kb.coerceAtLeast(1.0))
            }
        }
    }
}
