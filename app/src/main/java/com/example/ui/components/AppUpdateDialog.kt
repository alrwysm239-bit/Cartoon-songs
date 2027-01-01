package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.toArabicDigits
import com.example.ui.AppUpdateUiState
import com.example.ui.UpdateDownloadStage
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.NavyDeep
import kotlin.math.roundToInt

@Composable
fun AppUpdateDialog(
    updateState: AppUpdateUiState,
    onStartDownload: () -> Unit,
    onRequestInstallPermission: () -> Unit,
    onInstallNow: () -> Unit,
    onDismiss: () -> Unit,
) {
    val update = updateState.availableUpdate ?: return
    val colors = LocalAppColors.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary,
        icon = {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(colors.turquoise),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = NavyDeep,
                    modifier = Modifier.size(28.dp),
                )
            }
        },
        title = {
            Text(
                text = "يتوفر تحديث",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.yellow,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.cardElevated,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "الإصدار الجديد: ${update.tagName} (رقم ${toArabicDigits(update.versionCode.toString())})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.turquoise,
                        )
                        Text(
                            text = "الإصدار الحالي: ${toArabicDigits(BuildConfig.VERSION_NAME)} (رقم ${toArabicDigits(BuildConfig.VERSION_CODE.toString())})",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }

                if (update.releaseNotes.isNotBlank() && updateState.downloadStage == UpdateDownloadStage.IDLE) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = com.example.ui.theme.LocalAppStrings.current.whatsNewLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.yellow,
                        )
                        Text(
                            text = update.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }

                when (updateState.downloadStage) {
                    UpdateDownloadStage.IDLE -> {
                        Text(
                            text = "هل ترغب بتنزيل التحديث وتثبيته الآن؟",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                        )
                    }

                    UpdateDownloadStage.DOWNLOADING -> {
                        Text(
                            text = "جاري تنزيل التحديث...",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.yellow,
                            fontWeight = FontWeight.Bold,
                        )
                        if (updateState.totalBytes > 0L) {
                            LinearProgressIndicator(
                                progress = { updateState.downloadProgress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .testTag("update_download_progress"),
                                color = colors.turquoise,
                                trackColor = colors.cardElevated,
                            )
                            val percent = (updateState.downloadProgress * 100f).roundToInt().coerceIn(0, 100)
                            val downloadedMb = formatMegabytes(updateState.downloadedBytes)
                            val totalMb = formatMegabytes(updateState.totalBytes)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${toArabicDigits(percent.toString())}٪",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.turquoise,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${toArabicDigits(downloadedMb)} / ${toArabicDigits(totalMb)} م.ب",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .testTag("update_download_progress"),
                                color = colors.turquoise,
                                trackColor = colors.cardElevated,
                            )
                        }
                    }

                    UpdateDownloadStage.READY_TO_INSTALL -> {
                        Text(
                            text = "اكتمل تنزيل حزمة التحديث بنجاح، يمكنك متابعة التثبيت الآن.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.turquoise,
                        )
                    }

                    UpdateDownloadStage.NEEDS_INSTALL_PERMISSION -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.yellow.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = updateState.errorMessage
                                    ?: "يتطلب نظام أندرويد السماح بتثبيت التطبيقات من هذا المصدر لإتمام التحديث.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.yellow,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    UpdateDownloadStage.ERROR -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.pink.copy(alpha = 0.18f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = updateState.errorMessage ?: "تعذر إكمال التحديث",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.pink,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (updateState.downloadStage) {
                UpdateDownloadStage.IDLE -> {
                    Button(
                        onClick = onStartDownload,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.yellow,
                            contentColor = NavyDeep,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("update_dialog_confirm_btn"),
                    ) {
                        Text("تحديث", fontWeight = FontWeight.Bold)
                    }
                }
                UpdateDownloadStage.DOWNLOADING -> Unit
                UpdateDownloadStage.READY_TO_INSTALL -> {
                    Button(
                        onClick = onInstallNow,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.turquoise,
                            contentColor = NavyDeep,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("update_dialog_confirm_btn"),
                    ) {
                        Text("تثبيت الآن", fontWeight = FontWeight.Bold)
                    }
                }
                UpdateDownloadStage.NEEDS_INSTALL_PERMISSION -> {
                    Button(
                        onClick = onRequestInstallPermission,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.yellow,
                            contentColor = NavyDeep,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("update_dialog_confirm_btn"),
                    ) {
                        Text("منح إذن التثبيت", fontWeight = FontWeight.Bold)
                    }
                }
                UpdateDownloadStage.ERROR -> {
                    Button(
                        onClick = onStartDownload,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.yellow,
                            contentColor = NavyDeep,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("update_dialog_confirm_btn"),
                    ) {
                        Text("إعادة المحاولة", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("update_dialog_later_btn"),
            ) {
                Text(
                    text = if (updateState.downloadStage == UpdateDownloadStage.DOWNLOADING) "إلغاء" else "لاحقاً",
                    color = colors.textSecondary,
                )
            }
        },
    )
}

private fun formatMegabytes(bytes: Long): String {
    if (bytes <= 0L) return "0.0"
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(java.util.Locale.US, "%.1f", mb)
}
