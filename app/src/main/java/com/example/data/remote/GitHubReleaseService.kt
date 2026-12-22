package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Headers
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GitHubReleaseAsset(
    val name: String,
    @Json(name = "browser_download_url") val browserDownloadUrl: String,
    val size: Long = 0L,
)

@JsonClass(generateAdapter = true)
data class GitHubReleaseDto(
    @Json(name = "tag_name") val tagName: String,
    val name: String? = null,
    val body: String? = null,
    @Json(name = "html_url") val htmlUrl: String,
    @Json(name = "published_at") val publishedAt: String? = null,
    val assets: List<GitHubReleaseAsset> = emptyList(),
)

interface GitHubApiService {
    @Headers(
        "Accept: application/vnd.github+json",
        "X-GitHub-Api-Version: 2022-11-28",
    )
    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun getLatestRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
    ): GitHubReleaseDto
}

object GitHubUpdateClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val api: GitHubApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.github.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(GitHubApiService::class.java)
    }
}

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val currentVersion: String) : UpdateCheckState
    data class UpdateAvailable(
        val currentVersion: String,
        val latestVersion: String,
        val releaseNotes: String,
        val downloadUrl: String,
        val releasePageUrl: String,
        val apkName: String?,
    ) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState

    data class Downloading(
        val versionName: String,
        val fileName: String,
        val downloadUrl: String,
        val releaseNotes: String,
        val downloadedBytes: Long = 0L,
        val totalBytes: Long = -1L,
        val progress: Float = 0f,
    ) : UpdateDownloadState

    data class NeedsPermission(
        val versionName: String,
        val fileName: String,
        val apkPath: String,
    ) : UpdateDownloadState

    data class ReadyToInstall(
        val versionName: String,
        val fileName: String,
        val apkPath: String,
    ) : UpdateDownloadState

    data class Failed(
        val versionName: String,
        val fileName: String,
        val downloadUrl: String,
        val releaseNotes: String,
        val message: String,
    ) : UpdateDownloadState
}

object VersionComparator {
    fun isNewerVersion(latestTag: String, currentVersion: String): Boolean {
        val latestParts = parseParts(latestTag)
        val currentParts = parseParts(currentVersion)
        val maxLen = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }

    private fun parseParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
        return cleaned.split(".", "-", "_")
            .mapNotNull { segment -> segment.takeWhile { it.isDigit() }.toIntOrNull() }
    }
}
