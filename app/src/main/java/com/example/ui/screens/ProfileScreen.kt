package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.model.PaymentPreference
import com.example.data.model.ThemeMode
import com.example.data.remote.UpdateCheckState
import com.example.ui.MoneyTrackUiState
import com.example.ui.MoneyTrackViewModel
import com.example.ui.auth.getAppSigningFingerprint
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.MoneyTrackBlue
import com.example.util.Formatters

@Composable
fun ProfileScreen(
    state: MoneyTrackUiState,
    isDarkTheme: Boolean,
    onUpdateProfile: (String, String) -> Unit,
    onUpdateBudget: (Long) -> Unit,
    onUpdateTheme: (ThemeMode) -> Unit,
    onUpdatePaymentPref: (PaymentPreference) -> Unit,
    onTogglePinEnabled: (Boolean) -> Unit,
    onSavePin: (String, Boolean) -> Unit,
    onCheckUpdatesNow: () -> Unit,
    onDownloadUpdate: (UpdateCheckState.UpdateAvailable) -> Unit,
    onClearAllData: () -> Unit,
    onSignInSuccess: () -> Unit,
    onOpenEmailLogin: () -> Unit = {},
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val appSha1 = remember(context) { getAppSigningFingerprint(context, "SHA-1") }
    var isSigningIn by remember { mutableStateOf(false) }
    var signInError by remember { mutableStateOf<String?>(null) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var enablePinAfterSave by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showSignOutConfirmDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = "Profil & Pengaturan",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }

            // User Profile Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_profile_avatar),
                                contentDescription = "Avatar Pengguna",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.settings.userName,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = state.settings.userEmail,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { showEditProfileDialog = true },
                                modifier = Modifier.testTag("profile_edit_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Edit Profil",
                                    tint = MoneyTrackBlue,
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            ProfileStatItem(
                                label = "Transaksi",
                                value = "${state.allTransactions.size}",
                                color = MoneyTrackBlue,
                                modifier = Modifier.weight(1f),
                            )
                            ProfileStatItem(
                                label = "Total Masuk",
                                value = Formatters.formatCompactRupiah(state.totalIncomeAllTime),
                                color = IncomeEmerald,
                                modifier = Modifier.weight(1f),
                            )
                            ProfileStatItem(
                                label = "Total Keluar",
                                value = Formatters.formatCompactRupiah(state.totalExpenseAllTime),
                                color = ExpenseCoral,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Akun & Sinkronisasi Cloud Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.testTag("profile_cloud_sync_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val localRecordCount = state.allTransactions.size +
                            state.savingsAccounts.size +
                            state.billItems.size

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        (if (state.isGuestMode) MoneyTrackBlue else IncomeEmerald).copy(alpha = 0.14f),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (state.isGuestMode) {
                                        Icons.Rounded.CloudUpload
                                    } else {
                                        Icons.Rounded.CloudDone
                                    },
                                    contentDescription = null,
                                    tint = if (state.isGuestMode) MoneyTrackBlue else IncomeEmerald,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (state.isGuestMode) {
                                        "Mode Tamu Lokal"
                                    } else {
                                        "Akun & Sinkronisasi Cloud"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = when {
                                        state.isGuestMode -> {
                                            if (localRecordCount > 0) {
                                                "$localRecordCount catatan tersimpan di perangkat ini"
                                            } else {
                                                "Belum terhubung ke email Google"
                                            }
                                        }
                                        state.cloudError != null -> state.cloudError
                                        state.isCloudSyncing -> "Menyinkronkan data..."
                                        state.isCloudSynced -> "Aktif • ${state.authEmail.ifBlank { state.settings.userEmail }}"
                                        else -> state.authEmail.ifBlank { state.settings.userEmail }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (!state.isGuestMode && state.cloudError != null) {
                                        ExpenseCoral
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (state.isGuestMode) {
                            Text(
                                text = "Semua catatan yang kamu buat sekarang tetap tersimpan di perangkat. Saat masuk dengan email Google, seluruh catatan otomatis dicadangkan dan disinkronkan ke cloud.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            if (signInError != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ExpenseCoral.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, ExpenseCoral.copy(alpha = 0.35f)),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ErrorOutline,
                                                contentDescription = null,
                                                tint = ExpenseCoral,
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(18.dp),
                                            )
                                            Text(
                                                text = signInError!!,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ExpenseCoral,
                                            )
                                        }
                                        if (!appSha1.isNullOrBlank()) {
                                            HorizontalDivider(color = ExpenseCoral.copy(alpha = 0.25f))
                                            Text(
                                                text = "SHA-1 APK terpasang (pastikan terdaftar di Firebase Console → ${context.packageName}):",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = appSha1,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            OutlinedButton(
                                                onClick = {
                                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    clipboard?.setPrimaryClip(ClipData.newPlainText("Alurna SHA-1", appSha1))
                                                    Toast.makeText(context, "SHA-1 disalin", Toast.LENGTH_SHORT).show()
                                                },
                                                border = BorderStroke(1.dp, ExpenseCoral.copy(alpha = 0.45f)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseCoral),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("profile_copy_sha1_button"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Salin SHA-1", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    signInError = null
                                    isSigningIn = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isSigningIn = false
                                            onSignInSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isSigningIn = false
                                            signInError = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = { reason ->
                                            isSigningIn = false
                                            signInError = when {
                                                reason?.contains("activity is cancelled", ignoreCase = true) == true ->
                                                    "Google Play Services menutup jendela login secara otomatis. Ini hampir selalu karena SHA-1 APK di bawah belum terdaftar di Firebase Console, atau email belum masuk Test Users di OAuth consent screen."
                                                !reason.isNullOrBlank() ->
                                                    "Masuk dibatalkan: $reason"
                                                else ->
                                                    "Proses masuk dibatalkan. Jika jendela akun Google tidak muncul atau langsung menutup, cocokkan SHA-1 di bawah dengan Firebase Console."
                                            }
                                        },
                                    )
                                },
                                enabled = !isSigningIn,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MoneyTrackBlue,
                                    contentColor = Color.White,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("profile_google_sign_in_button"),
                            ) {
                                if (isSigningIn) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Menghubungkan akun...")
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Masuk dengan Email Google")
                                }
                            }

                            OutlinedButton(
                                onClick = onOpenEmailLogin,
                                enabled = !isSigningIn,
                                border = BorderStroke(1.dp, MoneyTrackBlue.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MoneyTrackBlue),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("profile_email_login_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Email,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Masuk / Daftar dengan Email")
                            }
                        } else {
                            Text(
                                text = "Masuk dengan email yang sama di perangkat lain untuk membuka seluruh saldo, rekening, transaksi, dan anggaran secara otomatis.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            OutlinedButton(
                                onClick = { showSignOutConfirmDialog = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseCoral),
                                border = BorderStroke(1.dp, ExpenseCoral.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("profile_sign_out_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Keluar Akun")
                            }
                        }
                    }
                }
            }

            // Keamanan PIN Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.testTag("profile_pin_security_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MoneyTrackBlue.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MoneyTrackBlue,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Keamanan PIN",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = if (state.settings.hasPinConfigured) {
                                        "PIN 6 digit sudah diatur"
                                    } else {
                                        "Belum ada PIN yang diatur"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Aktifkan PIN saat masuk aplikasi",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = if (state.settings.pinEnabled) {
                                        "PIN diminta setiap membuka Alurna"
                                    } else {
                                        "Masuk langsung tanpa verifikasi PIN"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = state.settings.pinEnabled,
                                onCheckedChange = { shouldEnable ->
                                    if (shouldEnable && !state.settings.hasPinConfigured) {
                                        enablePinAfterSave = true
                                        showPinSetupDialog = true
                                    } else {
                                        onTogglePinEnabled(shouldEnable)
                                    }
                                },
                                modifier = Modifier.testTag("profile_pin_toggle"),
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                enablePinAfterSave = state.settings.pinEnabled
                                showPinSetupDialog = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_set_pin_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Password,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (state.settings.hasPinConfigured) "Ubah PIN" else "Atur PIN Baru")
                        }
                    }
                }
            }

            // Cek Update GitHub Card (Fixed to https://github.com/nOize01/MoneyTrack)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.testTag("profile_github_update_card"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MoneyTrackBlue.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = MoneyTrackBlue,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pembaruan Aplikasi",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "Versi terpasang: v${state.appVersionName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        when (val update = state.updateCheckState) {
                            UpdateCheckState.Idle -> Unit
                            UpdateCheckState.Checking -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MoneyTrackBlue,
                                    )
                                    Text(
                                        text = "Memeriksa rilis terbaru dari GitHub...",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                            is UpdateCheckState.UpToDate -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = IncomeEmerald,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Aplikasi sudah versi terbaru (v${update.currentVersion})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IncomeEmerald,
                                    )
                                }
                            }
                            is UpdateCheckState.UpdateAvailable -> {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = "Versi Baru ${update.latestVersion} Tersedia!",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                        Text(
                                            text = update.releaseNotes,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Button(
                                            onClick = {
                                                if (!update.apkName.isNullOrBlank() &&
                                                    update.downloadUrl.endsWith(".apk", ignoreCase = true)
                                                ) {
                                                    onDownloadUpdate(update)
                                                } else {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse(update.downloadUrl)),
                                                    )
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MoneyTrackBlue,
                                                contentColor = Color.White,
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CloudDownload,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Unduh ${update.apkName ?: "Update APK"}")
                                        }
                                    }
                                }
                            }
                            is UpdateCheckState.Error -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = ExpenseCoral,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = update.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ExpenseCoral,
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            context.startActivity(
                                                Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse(MoneyTrackViewModel.GITHUB_RELEASES_URL),
                                                ),
                                            )
                                        },
                                    ) {
                                        Text("Buka Halaman Rilis GitHub")
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = onCheckUpdatesNow,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MoneyTrackBlue,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("check_updates_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Cek Update")
                        }
                    }
                }
            }

            // App Settings Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = "Pengaturan Aplikasi",
                            style = MaterialTheme.typography.titleMedium,
                        )

                        // Monthly Budget Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showBudgetDialog = true }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MoneyTrackBlue,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Target Anggaran Bulanan", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = Formatters.formatRupiah(state.settings.monthlyBudget),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Ubah Anggaran",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Dark Mode Switch + Theme Mode
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DarkMode,
                                        contentDescription = null,
                                        tint = MoneyTrackBlue,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Column {
                                        Text("Dark Mode", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = if (isDarkTheme) "Tampilan gelap aktif" else "Tampilan biru muda & putih",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Switch(
                                    checked = isDarkTheme,
                                    onCheckedChange = { enableDark ->
                                        onUpdateTheme(if (enableDark) ThemeMode.DARK else ThemeMode.LIGHT)
                                    },
                                    modifier = Modifier.testTag("profile_dark_mode_switch"),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = state.settings.themeMode == mode,
                                        onClick = { onUpdateTheme(mode) },
                                        label = { Text(mode.label) },
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Default Payment Method Preference
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Payments,
                                    contentDescription = null,
                                    tint = MoneyTrackBlue,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text("Metode Pembayaran Default", style = MaterialTheme.typography.titleSmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PaymentPreference.entries.forEach { pref ->
                                    FilterChip(
                                        selected = state.settings.paymentPreference == pref,
                                        onClick = { onUpdatePaymentPref(pref) },
                                        label = {
                                            Text(
                                                when (pref) {
                                                    PaymentPreference.AUTO -> "Otomatis"
                                                    PaymentPreference.CASH -> "Cash"
                                                    PaymentPreference.TRANSFER -> "Transfer"
                                                },
                                            )
                                        },
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // Clear All Data
                        OutlinedButton(
                            onClick = { showClearConfirmDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseCoral),
                            border = BorderStroke(1.dp, ExpenseCoral.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Hapus Semua Catatan Transaksi")
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showEditProfileDialog) {
        var name by remember { mutableStateOf(state.settings.userName) }
        var email by remember { mutableStateOf(state.settings.userEmail) }
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Informasi Pengguna") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama Pengguna") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateProfile(name, email)
                        showEditProfileDialog = false
                    },
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Batal")
                }
            },
        )
    }

    if (showPinSetupDialog) {
        var pinInput by remember { mutableStateOf("") }
        var confirmPinInput by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = {
                Text(if (state.settings.hasPinConfigured) "Ubah PIN Aplikasi" else "Atur PIN 6 Digit")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "PIN digunakan untuk mengamankan akses sebelum masuk ke aplikasi Alurna.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { raw ->
                            pinInput = raw.filter { it.isDigit() }.take(6)
                            errorMsg = null
                        },
                        label = { Text("PIN Baru (6 digit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.testTag("pin_setup_input"),
                    )
                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = { raw ->
                            confirmPinInput = raw.filter { it.isDigit() }.take(6)
                            errorMsg = null
                        },
                        label = { Text("Konfirmasi PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.testTag("pin_setup_confirm_input"),
                    )
                    if (errorMsg != null) {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = ExpenseCoral,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when {
                            pinInput.length != 6 -> errorMsg = "PIN harus tepat 6 digit angka."
                            pinInput != confirmPinInput -> errorMsg = "Konfirmasi PIN tidak cocok."
                            else -> {
                                onSavePin(pinInput, enablePinAfterSave)
                                showPinSetupDialog = false
                            }
                        }
                    },
                    modifier = Modifier.testTag("pin_setup_save_button"),
                ) {
                    Text("Simpan PIN")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinSetupDialog = false }) {
                    Text("Batal")
                }
            },
        )
    }

    if (showBudgetDialog) {
        var budgetText by remember { mutableStateOf(state.settings.monthlyBudget.toString()) }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text("Atur Target Anggaran Bulanan") },
            text = {
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.filter { ch -> ch.isDigit() }.take(12) },
                    label = { Text("Target (Rp)") },
                    prefix = { Text("Rp ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateBudget(budgetText.toLongOrNull() ?: 0L)
                        showBudgetDialog = false
                    },
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) {
                    Text("Batal")
                }
            },
        )
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text("Hapus Semua Transaksi?") },
            text = {
                Text(
                    if (state.isGuestMode) {
                        "Seluruh catatan pemasukan dan pengeluaran lokal di perangkat ini akan dihapus permanen. Tindakan ini tidak dapat dibatalkan."
                    } else {
                        "Seluruh catatan pemasukan dan pengeluaran yang tersinkron di akun cloud kamu akan dihapus permanen. Tindakan ini tidak dapat dibatalkan."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearAllData()
                        showClearConfirmDialog = false
                    },
                ) {
                    Text("Hapus Semua", color = ExpenseCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Batal")
                }
            },
        )
    }

    if (showSignOutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirmDialog = false },
            title = { Text("Keluar dari Akun?") },
            text = {
                Text("Data kamu tetap tersimpan aman di cloud (${state.authEmail.ifBlank { state.settings.userEmail }}). Masuk kembali kapan saja untuk melanjutkan sinkronisasi.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutConfirmDialog = false
                        onSignOut()
                    },
                    modifier = Modifier.testTag("confirm_sign_out_button"),
                ) {
                    Text("Keluar", color = ExpenseCoral)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirmDialog = false }) {
                    Text("Batal")
                }
            },
        )
    }
}

@Composable
private fun ProfileStatItem(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
