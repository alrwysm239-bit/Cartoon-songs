package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AudioDownloadManager
import com.example.data.model.AppLanguage
import com.example.data.model.Song
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.formatLocalizedDigits

@Composable
fun OfflineAudioControlCard(
    audioSongs: List<Song>,
    downloadedAudioIds: Set<String>,
    offlineStorageBytes: Long,
    isDownloadingAll: Boolean,
    downloadAllCompleted: Int,
    downloadAllTotal: Int,
    onDownloadAll: (List<Song>) -> Unit,
    onDeleteAllDownloads: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    var showConfirmDeleteAll by remember { mutableStateOf(false) }

    val downloadableSongs = remember(audioSongs) {
        audioSongs.filter { it.isAudioFile && !it.audioUrl.isNullOrBlank() }
    }
    val downloadedCount = remember(downloadableSongs, downloadedAudioIds) {
        downloadableSongs.count { it.id in downloadedAudioIds }
    }
    val remainingCount = (downloadableSongs.size - downloadedCount).coerceAtLeast(0)
    val storageLabel = remember(offlineStorageBytes) {
        AudioDownloadManager.formatStorageSize(offlineStorageBytes)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.cardBackground,
        modifier = modifier
            .fillMaxWidth()
            .testTag("offline_audio_control_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.turquoise.copy(alpha = 0.2f),
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.OfflinePin,
                            contentDescription = null,
                            tint = colors.turquoise,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (strings.language == AppLanguage.AR) {
                            "أناشيد بدون إنترنت"
                        } else {
                            "Offline Nasheeds"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = if (strings.language == AppLanguage.AR) {
                            "المنزّل: ${formatLocalizedDigits(downloadedCount.toString(), strings.language)} / ${formatLocalizedDigits(downloadableSongs.size.toString(), strings.language)} • المساحة: $storageLabel"
                        } else {
                            "Downloaded: $downloadedCount / ${downloadableSongs.size} • Storage: $storageLabel"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }

            if (isDownloadingAll && downloadAllTotal > 0) {
                val progress = downloadAllCompleted.toFloat() / downloadAllTotal.toFloat()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        color = colors.turquoise,
                        trackColor = colors.cardElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("offline_download_all_progress"),
                    )
                    Text(
                        text = if (strings.language == AppLanguage.AR) {
                            "جاري التنزيل: ${formatLocalizedDigits(downloadAllCompleted.toString(), strings.language)} / ${formatLocalizedDigits(downloadAllTotal.toString(), strings.language)}"
                        } else {
                            "Downloading: $downloadAllCompleted / $downloadAllTotal"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.turquoise,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { onDownloadAll(downloadableSongs) },
                    enabled = !isDownloadingAll && remainingCount > 0,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.turquoise,
                        contentColor = NavyDeep,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("offline_download_all_btn"),
                ) {
                    if (isDownloadingAll) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = NavyDeep,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.DownloadForOffline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isDownloadingAll -> if (strings.language == AppLanguage.AR) "جاري..." else "Loading..."
                            remainingCount == 0 && downloadableSongs.isNotEmpty() -> if (strings.language == AppLanguage.AR) "الكل منزّل" else "All saved"
                            else -> if (strings.language == AppLanguage.AR) "تنزيل الكل" else "Download All"
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (downloadedAudioIds.isNotEmpty() || offlineStorageBytes > 0L) {
                    OutlinedButton(
                        onClick = { showConfirmDeleteAll = true },
                        enabled = !isDownloadingAll,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("offline_delete_all_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            tint = colors.pink,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (strings.language == AppLanguage.AR) "حذف المنزّل" else "Delete All",
                            color = colors.pink,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Text(
                text = if (strings.language == AppLanguage.AR) {
                    "تُحفظ الملفات الصوتية مع الغلاف والكلمات داخل التطبيق فقط. لا يدعم التنزيل لأناشيد يوتيوب أو SoundCloud."
                } else {
                    "Audio, cover art, and lyrics are saved inside the app. YouTube and SoundCloud cannot be downloaded."
                },
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
        }
    }

    if (showConfirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteAll = false },
            containerColor = colors.cardBackground,
            title = {
                Text(
                    text = if (strings.language == AppLanguage.AR) "حذف كل المنزّل؟" else "Delete all downloads?",
                    color = colors.pink,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = if (strings.language == AppLanguage.AR) {
                        "سيتم حذف جميع الملفات الصوتية والأغلفة والكلمات المحفوظة ($storageLabel) وتفريغ المساحة من التطبيق."
                    } else {
                        "All saved offline audio, covers, and lyrics ($storageLabel) will be removed from app storage."
                    },
                    color = colors.textPrimary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeleteAll = false
                        onDeleteAllDownloads()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.pink,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.testTag("offline_confirm_delete_all_btn"),
                ) {
                    Text(
                        text = if (strings.language == AppLanguage.AR) "حذف الكل" else "Delete",
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteAll = false }) {
                    Text(strings.cancel, color = colors.textSecondary)
                }
            },
        )
    }
}
