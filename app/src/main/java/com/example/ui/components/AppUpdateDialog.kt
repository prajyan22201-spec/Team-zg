package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.ChristmasGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.FrostCyan
import com.example.ui.theme.FrostDeepBlue
import com.example.ui.theme.FrostGlassBorder
import com.example.ui.theme.FrostGlassElevated
import com.example.ui.theme.FrostIce
import com.example.ui.theme.FrostNightBg
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.SnowPure
import com.example.update.AppUpdateInfo
import com.example.update.AppUpdateManager
import com.example.update.UpdateUiState
import java.io.File
import java.util.Locale

private fun formatMb(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    return String.format(Locale.US, "%.1f MB", bytes.toDouble() / (1024.0 * 1024.0))
}

@Composable
fun InAppUpdateDialog(
    state: UpdateUiState,
    onStartDownload: (AppUpdateInfo) -> Unit,
    onInstallApk: (AppUpdateInfo, File) -> Unit,
    onAllowInstallPermission: () -> Unit,
    onOpenBrowserFallback: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val info: AppUpdateInfo? = when (state) {
        is UpdateUiState.Available -> state.info
        is UpdateUiState.Downloading -> state.info
        is UpdateUiState.ReadyToInstall -> state.info
        is UpdateUiState.NeedsInstallPermission -> state.info
        is UpdateUiState.Error -> state.info
        else -> null
    }
    if (state !is UpdateUiState.Available &&
        state !is UpdateUiState.Downloading &&
        state !is UpdateUiState.ReadyToInstall &&
        state !is UpdateUiState.NeedsInstallPermission &&
        state !is UpdateUiState.Error
    ) {
        return
    }

    val isForced = info?.forceUpdate == true
    val canDismiss = !isForced && state !is UpdateUiState.Downloading

    Dialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = canDismiss,
        ),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = FrostGlassElevated,
            border = BorderStroke(
                width = 1.5.dp,
                brush = Brush.verticalGradient(listOf(SnowPure.copy(alpha = 0.8f), FrostGlassBorder)),
            ),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("in_app_update_dialog"),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                SnowCapOverlay(
                    height = 20.dp,
                    icicleAlpha = 0.88f,
                    modifier = Modifier.align(Alignment.TopCenter),
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = FrostCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, FrostCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.size(52.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (state) {
                                    is UpdateUiState.NeedsInstallPermission -> Icons.Rounded.Security
                                    is UpdateUiState.ReadyToInstall -> Icons.Rounded.InstallMobile
                                    is UpdateUiState.Error -> Icons.Rounded.ErrorOutline
                                    else -> Icons.Rounded.SystemUpdate
                                },
                                contentDescription = "App update",
                                tint = if (state is UpdateUiState.Error) DangerCrimson else FrostCyan,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }

                    Text(
                        text = when (state) {
                            is UpdateUiState.NeedsInstallPermission -> "ALLOW APP INSTALL"
                            is UpdateUiState.ReadyToInstall -> "UPDATE READY"
                            is UpdateUiState.Downloading -> "DOWNLOADING UPDATE"
                            is UpdateUiState.Error -> "UPDATE FAILED"
                            else -> "NEW UPDATE AVAILABLE"
                        },
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        letterSpacing = 1.sp,
                        color = SnowPure,
                        textAlign = TextAlign.Center,
                    )

                    if (info != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = FrostNightBg.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, ChristmasGold.copy(alpha = 0.65f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AcUnit,
                                    contentDescription = null,
                                    tint = FrostCyan,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "v${AppUpdateManager.currentVersionName()}  →  v${info.versionName}",
                                    fontFamily = RajdhaniFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = ChristmasGold,
                                )
                            }
                        }

                        if (state is UpdateUiState.Available && info.releaseNotes.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = FrostNightBg.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, FrostGlassBorder.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "WHAT'S NEW",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp,
                                        ),
                                        color = FrostCyan,
                                    )
                                    Text(
                                        text = info.releaseNotes,
                                        fontFamily = InterFontFamily,
                                        fontSize = 12.sp,
                                        color = FrostIce,
                                    )
                                    if (info.fileSizeBytes > 0L) {
                                        Text(
                                            text = "Size: ${formatMb(info.fileSizeBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FrostIce.copy(alpha = 0.7f),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    when (state) {
                        is UpdateUiState.Available -> {
                            Button(
                                onClick = { onStartDownload(state.info) },
                                shape = RoundedCornerShape(30.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                contentPadding = PaddingValues(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(30.dp))
                                    .background(Brush.horizontalGradient(listOf(FrostDeepBlue, FrostCyan, AuroraMint)))
                                    .testTag("update_now_button"),
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = FrostNightBg, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "UPDATE NOW",
                                    fontFamily = RajdhaniFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    letterSpacing = 1.sp,
                                    color = FrostNightBg,
                                )
                            }
                        }

                        is UpdateUiState.Downloading -> {
                            val pct = (state.progress * 100f).toInt().coerceIn(0, 100)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                LinearProgressIndicator(
                                    progress = { state.progress },
                                    color = FrostCyan,
                                    trackColor = FrostNightBg.copy(alpha = 0.8f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                )
                                Text(
                                    text = if (state.totalBytes > 0L) {
                                        "${formatMb(state.downloadedBytes)} / ${formatMb(state.totalBytes)}  ($pct%)"
                                    } else {
                                        "Downloaded ${formatMb(state.downloadedBytes)}..."
                                    },
                                    fontFamily = InterFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = FrostIce,
                                )
                                Text(
                                    text = "Please keep the app open while downloading",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FrostIce.copy(alpha = 0.72f),
                                )
                            }
                        }

                        is UpdateUiState.NeedsInstallPermission -> {
                            Text(
                                text = "One-time step: enable \"Allow from this source\" so Team ZG Play can install updates directly inside the app.",
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                color = FrostIce,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = onAllowInstallPermission,
                                shape = RoundedCornerShape(30.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ChristmasGold, contentColor = FrostNightBg),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("allow_install_button"),
                            ) {
                                Text(
                                    text = "ALLOW & CONTINUE",
                                    fontFamily = RajdhaniFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    letterSpacing = 1.sp,
                                )
                            }
                        }

                        is UpdateUiState.ReadyToInstall -> {
                            Text(
                                text = "Download complete! Tap below to install the update over your current app.",
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                color = FrostIce,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = { onInstallApk(state.info, state.apkFile) },
                                shape = RoundedCornerShape(30.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                contentPadding = PaddingValues(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(30.dp))
                                    .background(Brush.horizontalGradient(listOf(FrostDeepBlue, FrostCyan, AuroraMint)))
                                    .testTag("install_update_button"),
                            ) {
                                Icon(Icons.Rounded.InstallMobile, contentDescription = null, tint = FrostNightBg, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "INSTALL UPDATE",
                                    fontFamily = RajdhaniFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    letterSpacing = 1.sp,
                                    color = FrostNightBg,
                                )
                            }
                        }

                        is UpdateUiState.Error -> {
                            Text(
                                text = state.message,
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                color = SnowPure,
                                textAlign = TextAlign.Center,
                            )
                            if (state.info != null) {
                                Button(
                                    onClick = { onStartDownload(state.info) },
                                    shape = RoundedCornerShape(30.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = FrostCyan, contentColor = FrostNightBg),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("retry_update_button"),
                                ) {
                                    Text("RETRY DOWNLOAD", fontFamily = RajdhaniFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                                OutlinedButton(
                                    onClick = { onOpenBrowserFallback(state.info.apkUrl) },
                                    shape = RoundedCornerShape(30.dp),
                                    border = BorderStroke(1.dp, FrostGlassBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = FrostIce),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("OPEN DIRECT LINK", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }

                        else -> Unit
                    }

                    if (canDismiss) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text(
                                text = if (state is UpdateUiState.Error) "CLOSE" else "LATER",
                                fontFamily = RajdhaniFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                letterSpacing = 0.8.sp,
                                color = FrostIce.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }
        }
    }
}
