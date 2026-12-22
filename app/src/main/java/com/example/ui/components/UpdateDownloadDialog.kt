package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.remote.AppUpdateManager
import com.example.data.remote.UpdateDownloadState
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.MoneyTrackBlue

@Composable
fun UpdateDownloadDialog(
    state: UpdateDownloadState,
    onCancel: () -> Unit,
    onInstallNow: () -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onRetry: () -> Unit,
) {
    if (state is UpdateDownloadState.Idle) return

    val isDownloading = state is UpdateDownloadState.Downloading
    val icon = when (state) {
        is UpdateDownloadState.Downloading -> Icons.Rounded.SystemUpdate
        is UpdateDownloadState.NeedsPermission -> Icons.Rounded.Security
        is UpdateDownloadState.ReadyToInstall -> Icons.Rounded.CheckCircle
        is UpdateDownloadState.Failed -> Icons.Rounded.ErrorOutline
        UpdateDownloadState.Idle -> Icons.Rounded.SystemUpdate
    }
    val iconTint = when (state) {
        is UpdateDownloadState.ReadyToInstall -> IncomeEmerald
        is UpdateDownloadState.Failed -> ExpenseCoral
        else -> MoneyTrackBlue
    }
    val title = when (state) {
        is UpdateDownloadState.Downloading -> "Mengunduh Pembaruan"
        is UpdateDownloadState.NeedsPermission -> "Izin Instalasi Diperlukan"
        is UpdateDownloadState.ReadyToInstall -> "Siap Dipasang"
        is UpdateDownloadState.Failed -> "Unduhan Gagal"
        UpdateDownloadState.Idle -> ""
    }
    val versionBadge = when (state) {
        is UpdateDownloadState.Downloading -> state.versionName
        is UpdateDownloadState.NeedsPermission -> state.versionName
        is UpdateDownloadState.ReadyToInstall -> state.versionName
        is UpdateDownloadState.Failed -> state.versionName
        UpdateDownloadState.Idle -> ""
    }

    AlertDialog(
        onDismissRequest = {
            if (!isDownloading) onCancel()
        },
        properties = DialogProperties(
            dismissOnBackPress = !isDownloading,
            dismissOnClickOutside = !isDownloading,
        ),
        modifier = Modifier.testTag("update_download_dialog"),
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(28.dp),
                )
            }
        },
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                if (versionBadge.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50),
                    ) {
                        Text(
                            text = "Alurna $versionBadge",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (state) {
                    is UpdateDownloadState.Downloading -> {
                        val hasKnownTotal = state.totalBytes > 0L
                        val animatedProgress by animateFloatAsState(
                            targetValue = state.progress.coerceIn(0f, 1f),
                            label = "update_download_progress",
                        )
                        if (hasKnownTotal) {
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = MoneyTrackBlue,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round,
                            )
                            val percent = (animatedProgress * 100f).toInt().coerceIn(0, 100)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${AppUpdateManager.formatBytes(state.downloadedBytes)} / ${AppUpdateManager.formatBytes(state.totalBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "$percent%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MoneyTrackBlue,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = MoneyTrackBlue,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round,
                            )
                            Text(
                                text = "Terunduh: ${AppUpdateManager.formatBytes(state.downloadedBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "Instalasi akan terbuka otomatis setelah selesai dan file unduhan dihapus setelah pembaruan berhasil.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is UpdateDownloadState.NeedsPermission -> {
                        Text(
                            text = "File update sudah siap. Izinkan Alurna memasang aplikasi dari sumber ini agar pembaruan dapat dilanjutkan otomatis.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    is UpdateDownloadState.ReadyToInstall -> {
                        Text(
                            text = "File pembaruan selesai diunduh (${state.fileName}). Konfirmasi pada jendela sistem untuk menyelesaikan instalasi. File unduhan akan dihapus otomatis setelah aplikasi diperbarui.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    is UpdateDownloadState.Failed -> {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    UpdateDownloadState.Idle -> Unit
                }
            }
        },
        confirmButton = {
            when (state) {
                is UpdateDownloadState.Downloading -> Unit
                is UpdateDownloadState.NeedsPermission -> {
                    Button(
                        onClick = onOpenPermissionSettings,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoneyTrackBlue,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_permission_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Buka Izin")
                    }
                }
                is UpdateDownloadState.ReadyToInstall -> {
                    Button(
                        onClick = onInstallNow,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IncomeEmerald,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_install_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.InstallMobile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pasang Sekarang")
                    }
                }
                is UpdateDownloadState.Failed -> {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoneyTrackBlue,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_retry_button"),
                    ) {
                        Text("Coba Lagi")
                    }
                }
                UpdateDownloadState.Idle -> Unit
            }
        },
        dismissButton = {
            TextButton(
                onClick = onCancel,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("update_cancel_button"),
            ) {
                Text(
                    text = if (isDownloading) "Batal" else "Tutup",
                )
            }
        },
    )
}
