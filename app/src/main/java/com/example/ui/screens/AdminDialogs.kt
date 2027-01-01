package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppLanguage
import com.example.data.model.BulkOperationState
import com.example.data.model.Category
import com.example.ui.AdminUiState
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.formatLocalizedDigits

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun YouTubePlaylistImportDialog(
    categories: List<Category>,
    adminState: AdminUiState,
    initialSavedApiKey: String,
    onSaveApiKey: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onFetchPlaylistPreview: (playlistUrl: String, apiKeyInput: String) -> Unit,
    onTogglePreviewItem: (videoId: String) -> Unit,
    onSetAllPreviewSelected: (Boolean) -> Unit,
    onImportSelectedPreview: (categoryId: String?) -> Unit,
    onClearPreview: () -> Unit,
    onImportRssPlaylist: (String, String?) -> Unit,
    onImportBatchLinks: (String, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR

    var mode by remember { mutableIntStateOf(0) } // 0 = Data API v3, 1 = RSS fallback, 2 = Multi-line links
    var playlistUrl by remember { mutableStateOf("") }
    var apiKeyInput by remember { mutableStateOf(initialSavedApiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var multiLinksText by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf(categories.firstOrNull()?.id) }

    val previewItems = adminState.playlistPreviewItems
    val selectedPreviewCount = previewItems.count { it.selected && !it.isDuplicate }
    val selectableCount = previewItems.count { !it.isDuplicate }
    val isBusy = adminState.isImportingBatch || adminState.isFetchingPlaylistPreview

    AlertDialog(
        onDismissRequest = {
            if (!isBusy) {
                onClearPreview()
                onDismiss()
            }
        },
        containerColor = colors.cardBackground,
        title = {
            Text(
                text = if (isAr) "استيراد من يوتيوب كمسودات" else "Import from YouTube as Drafts",
                color = colors.yellow,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Mode selector chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val modes = if (isAr) {
                        listOf("YouTube API v3", "خلاصة RSS", "عدة روابط")
                    } else {
                        listOf("YouTube API v3", "RSS Feed", "Multi Links")
                    }
                    modes.forEachIndexed { idx, label ->
                        FilterChip(
                            selected = mode == idx,
                            onClick = { mode = idx },
                            label = { Text(label, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.turquoise,
                                selectedLabelColor = NavyDeep,
                                containerColor = colors.cardElevated,
                                labelColor = colors.textSecondary,
                            ),
                            border = null,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("import_mode_chip_$idx"),
                        )
                    }
                }

                when (mode) {
                    0 -> {
                        // Encrypted local YouTube Data API v3 Key box
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.cardElevated,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Key,
                                        contentDescription = null,
                                        tint = if (adminState.hasSavedYouTubeApiKey) colors.turquoise else colors.yellow,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = if (adminState.hasSavedYouTubeApiKey) {
                                            if (isAr) "المفتاح محفوظ مشفراً على جهازك فقط" else "Key encrypted on this device"
                                        } else {
                                            if (isAr) "مفتاح YouTube API (يُحفظ مشفراً بجهازك فقط)" else "YouTube API Key (encrypted locally)"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (adminState.hasSavedYouTubeApiKey) colors.turquoise else colors.yellow,
                                    )
                                }

                                OutlinedTextField(
                                    value = apiKeyInput,
                                    onValueChange = { apiKeyInput = it },
                                    label = { Text(if (isAr) "مفتاح YouTube Data API v3" else "YouTube Data API v3 Key") },
                                    singleLine = true,
                                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showApiKey = !showApiKey }) {
                                            Icon(
                                                imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = null,
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_yt_api_key_input"),
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { onSaveApiKey(apiKeyInput) },
                                        enabled = apiKeyInput.isNotBlank(),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_save_yt_key_btn"),
                                    ) {
                                        Text(
                                            text = if (isAr) "حفظ مشفر" else "Save Encrypted",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (adminState.hasSavedYouTubeApiKey || apiKeyInput.isNotBlank()) {
                                        TextButton(
                                            onClick = {
                                                apiKeyInput = ""
                                                onClearApiKey()
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.pink, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isAr) "مسح" else "Clear", color = colors.pink)
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = playlistUrl,
                            onValueChange = { playlistUrl = it },
                            label = {
                                Text(if (isAr) "رابط قائمة تشغيل يوتيوب أو list=..." else "YouTube Playlist URL or ID")
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_playlist_url_input"),
                        )

                        Button(
                            onClick = { onFetchPlaylistPreview(playlistUrl, apiKeyInput) },
                            enabled = !isBusy && playlistUrl.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.turquoise, contentColor = NavyDeep),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_fetch_playlist_preview_btn"),
                        ) {
                            if (adminState.isFetchingPlaylistPreview) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NavyDeep)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isAr) "جاري جلب كل الصفحات..." else "Fetching all pages...", fontWeight = FontWeight.Bold)
                            } else {
                                Text(
                                    text = if (isAr) "جلب ومعاينة القائمة كاملة" else "Fetch & Preview Full Playlist",
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        if (!adminState.playlistPreviewError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.pink.copy(alpha = 0.16f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = adminState.playlistPreviewError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.pink,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }

                        // Preview List
                        if (previewItems.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.turquoise.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (isAr) {
                                        "تم جلب ${formatLocalizedDigits(previewItems.size.toString(), strings.language)} فيديو " +
                                            "(${formatLocalizedDigits(adminState.playlistPagesFetched.toString(), strings.language)} صفحة) • " +
                                            "تجاهل الخاص/المحذوف: ${formatLocalizedDigits(adminState.playlistSkippedPrivateOrDeleted.toString(), strings.language)} • " +
                                            "مكرر: ${formatLocalizedDigits(adminState.playlistDuplicateCount.toString(), strings.language)}"
                                    } else {
                                        "Fetched ${previewItems.size} videos (${adminState.playlistPagesFetched} pages) • " +
                                            "Skipped private/deleted: ${adminState.playlistSkippedPrivateOrDeleted} • " +
                                            "Duplicates: ${adminState.playlistDuplicateCount}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isAr) {
                                        "المحدد: ${formatLocalizedDigits(selectedPreviewCount.toString(), strings.language)} / ${formatLocalizedDigits(selectableCount.toString(), strings.language)}"
                                    } else {
                                        "Selected: $selectedPreviewCount / $selectableCount"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.yellow,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { onSetAllPreviewSelected(true) }) {
                                        Text(if (isAr) "تحديد الكل" else "All", color = colors.turquoise)
                                    }
                                    TextButton(onClick = { onSetAllPreviewSelected(false) }) {
                                        Text(if (isAr) "إلغاء الكل" else "None", color = colors.textSecondary)
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.cardElevated.copy(alpha = 0.55f))
                                    .padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                previewItems.forEach { item ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (item.isDuplicate) colors.cardElevated.copy(alpha = 0.4f) else colors.cardBackground,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !item.isDuplicate) {
                                                onTogglePreviewItem(item.info.videoId)
                                            },
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(8.dp),
                                            verticalAlignment = Alignment.Top,
                                        ) {
                                            Checkbox(
                                                checked = item.selected && !item.isDuplicate,
                                                enabled = !item.isDuplicate,
                                                onCheckedChange = { onTogglePreviewItem(item.info.videoId) },
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .width(64.dp)
                                                    .height(46.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(colors.navyBackground),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (item.info.thumbnailUrl.isNotBlank()) {
                                                    AsyncImage(
                                                        model = item.info.thumbnailUrl,
                                                        contentDescription = item.info.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.matchParentSize(),
                                                    )
                                                } else {
                                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = colors.textSecondary)
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Text(
                                                    text = item.info.title,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (item.isDuplicate) colors.textSecondary else colors.textPrimary,
                                                    softWrap = true,
                                                )
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    if (item.info.authorName.isNotBlank()) {
                                                        Text(
                                                            text = item.info.authorName,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colors.turquoise,
                                                        )
                                                    }
                                                    if (item.isDuplicate) {
                                                        Surface(
                                                            shape = RoundedCornerShape(50),
                                                            color = colors.pink.copy(alpha = 0.25f),
                                                        ) {
                                                            Text(
                                                                text = if (isAr) "مكرر - تم تجاهله" else "Duplicate",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = colors.pink,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        OutlinedTextField(
                            value = playlistUrl,
                            onValueChange = { playlistUrl = it },
                            label = {
                                Text(if (isAr) "رابط قائمة تشغيل يوتيوب أو list=..." else "YouTube Playlist URL or ID")
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = if (isAr) {
                                "يقرأ القائمة العامة عبر خلاصة RSS (بدون مفتاح، حتى ١٥ مقطعاً تقريباً). لجلب كل الفيديوهات استخدم تبويب YouTube API v3."
                            } else {
                                "Reads public playlist feed without API key (latest ~15 videos). Use YouTube API v3 tab for full playlists."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                    }

                    else -> {
                        OutlinedTextField(
                            value = multiLinksText,
                            onValueChange = { multiLinksText = it },
                            label = {
                                Text(if (isAr) "ضع رابطاً في كل سطر" else "One YouTube link or ID per line")
                            },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Text(
                    text = if (isAr) "القسم المستهدف:" else "Target Category:",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = { selectedCategoryId = cat.id },
                            label = { Text(cat.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.yellow,
                                selectedLabelColor = NavyDeep,
                                containerColor = colors.cardElevated,
                                labelColor = colors.textSecondary,
                            ),
                            border = null,
                        )
                    }
                }
            }
        },
        confirmButton = {
            val enabled = when (mode) {
                0 -> !isBusy && selectedPreviewCount > 0
                1 -> !isBusy && playlistUrl.isNotBlank()
                else -> !isBusy && multiLinksText.isNotBlank()
            }
            Button(
                onClick = {
                    when (mode) {
                        0 -> onImportSelectedPreview(selectedCategoryId)
                        1 -> onImportRssPlaylist(playlistUrl, selectedCategoryId)
                        else -> onImportBatchLinks(multiLinksText, selectedCategoryId)
                    }
                },
                enabled = enabled,
                colors = ButtonDefaults.buttonColors(containerColor = colors.yellow, contentColor = NavyDeep),
                modifier = Modifier.testTag("admin_confirm_import_drafts_btn"),
            ) {
                if (adminState.isImportingBatch) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NavyDeep)
                } else {
                    val label = if (mode == 0 && selectedPreviewCount > 0) {
                        if (isAr) {
                            "إضافة (${formatLocalizedDigits(selectedPreviewCount.toString(), strings.language)}) كمسودات"
                        } else {
                            "Add ($selectedPreviewCount) Drafts"
                        }
                    } else {
                        if (isAr) "استيراد كمسودات" else "Import Drafts"
                    }
                    Text(label, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (!isBusy) {
                    onClearPreview()
                    onDismiss()
                }
            }) {
                Text(strings.cancel, color = colors.textSecondary)
            }
        },
    )
}

@Composable
private fun BulkProgressBanner(
    bulkOp: BulkOperationState,
) {
    if (!bulkOp.active && !bulkOp.finished) return
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR
    val progress = if (bulkOp.totalItems > 0) {
        (bulkOp.processedItems.toFloat() / bulkOp.totalItems.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.cardElevated,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bulk_operation_progress_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (bulkOp.totalBatches > 0) {
                Text(
                    text = if (isAr) {
                        val b = formatLocalizedDigits(bulkOp.currentBatch.toString(), strings.language)
                        val tb = formatLocalizedDigits(bulkOp.totalBatches.toString(), strings.language)
                        val p = formatLocalizedDigits(bulkOp.processedItems.toString(), strings.language)
                        val t = formatLocalizedDigits(bulkOp.totalItems.toString(), strings.language)
                        if (bulkOp.active) {
                            "جاري التنفيذ — دفعة $b من $tb ($p / $t)"
                        } else {
                            "اكتمل التنفيذ ($p / $t)"
                        }
                    } else {
                        if (bulkOp.active) {
                            "Processing batch ${bulkOp.currentBatch}/${bulkOp.totalBatches} (${bulkOp.processedItems}/${bulkOp.totalItems})"
                        } else {
                            "Finished (${bulkOp.processedItems}/${bulkOp.totalItems})"
                        }
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (bulkOp.failedItems > 0) colors.pink else colors.turquoise,
                trackColor = colors.cardBackground,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isAr) {
                        "ناجح: ${formatLocalizedDigits(bulkOp.succeededItems.toString(), strings.language)}"
                    } else {
                        "Succeeded: ${bulkOp.succeededItems}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.turquoise,
                    modifier = Modifier.testTag("bulk_op_succeeded_text"),
                )
                Text(
                    text = if (isAr) {
                        "فاشل: ${formatLocalizedDigits(bulkOp.failedItems.toString(), strings.language)}"
                    } else {
                        "Failed: ${bulkOp.failedItems}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (bulkOp.failedItems > 0) colors.pink else colors.textSecondary,
                    modifier = Modifier.testTag("bulk_op_failed_text"),
                )
            }
            if (!bulkOp.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.pink.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SelectionContainer {
                        Text(
                            text = bulkOp.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.pink,
                            modifier = Modifier
                                .padding(10.dp)
                                .testTag("bulk_op_error_text"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun BulkPublishConfirmDialog(
    selectedCount: Int,
    bulkOp: BulkOperationState,
    onDismiss: () -> Unit,
    onConfirm: (confirmedNoMusic: Boolean) -> Unit,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR
    var confirmedNoMusic by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!bulkOp.active) onDismiss() },
        containerColor = colors.cardBackground,
        title = {
            Text(
                text = if (isAr) "نشر جماعي بعد التأكيد" else "Bulk Publish Confirmation",
                color = colors.yellow,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (isAr) {
                        "سيتم نشر ${formatLocalizedDigits(selectedCount.toString(), strings.language)} نشيد على دفعات من ٥٠ مع تحديث no_music=true و published=true."
                    } else {
                        "This will publish $selectedCount selected nasheeds in batches of 50."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.cardElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !bulkOp.active) { confirmedNoMusic = !confirmedNoMusic },
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = confirmedNoMusic,
                            onCheckedChange = { if (!bulkOp.active) confirmedNoMusic = it },
                            enabled = !bulkOp.active,
                            modifier = Modifier.testTag("bulk_publish_no_music_checkbox"),
                        )
                        Text(
                            text = if (isAr) {
                                "أؤكد أن جميع الأناشيد المحددة بدون موسيقى (no_music)"
                            } else {
                                "I confirm all selected nasheeds are music-free (no_music)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                    }
                }
                BulkProgressBanner(bulkOp = bulkOp)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(confirmedNoMusic) },
                enabled = confirmedNoMusic && !bulkOp.active,
                colors = ButtonDefaults.buttonColors(containerColor = colors.turquoise, contentColor = NavyDeep),
                modifier = Modifier.testTag("bulk_publish_confirm_btn"),
            ) {
                if (bulkOp.active) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = NavyDeep,
                    )
                } else {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (isAr) {
                        if (bulkOp.active) "جاري النشر..." else "تأكيد ونشر"
                    } else {
                        if (bulkOp.active) "Publishing..." else "Confirm & Publish"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !bulkOp.active) {
                Text(
                    text = if (bulkOp.finished) (if (isAr) "إغلاق" else "Close") else strings.cancel,
                    color = colors.textSecondary,
                )
            }
        },
    )
}

@Composable
internal fun BulkMoveCategoryDialog(
    selectedCount: Int,
    categories: List<Category>,
    bulkOp: BulkOperationState,
    onDismiss: () -> Unit,
    onMove: (String?) -> Unit,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR
    var selectedCategoryId by remember { mutableStateOf(categories.firstOrNull()?.id) }

    AlertDialog(
        onDismissRequest = { if (!bulkOp.active) onDismiss() },
        containerColor = colors.cardBackground,
        title = {
            Text(
                text = if (isAr) {
                    "نقل (${formatLocalizedDigits(selectedCount.toString(), strings.language)}) نشيد إلى قسم"
                } else {
                    "Move $selectedCount Nasheeds"
                },
                color = colors.yellow,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                categories.forEach { cat ->
                    val active = selectedCategoryId == cat.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) colors.yellow else colors.cardElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(enabled = !bulkOp.active) { selectedCategoryId = cat.id },
                    ) {
                        Text(
                            text = cat.name,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) NavyDeep else colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
                BulkProgressBanner(bulkOp = bulkOp)
            }
        },
        confirmButton = {
            Button(
                onClick = { onMove(selectedCategoryId) },
                enabled = selectedCategoryId != null && !bulkOp.active,
                colors = ButtonDefaults.buttonColors(containerColor = colors.yellow, contentColor = NavyDeep),
            ) {
                if (bulkOp.active) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = NavyDeep,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    if (isAr) {
                        if (bulkOp.active) "جاري النقل..." else "نقل الآن"
                    } else {
                        if (bulkOp.active) "Moving..." else "Move"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !bulkOp.active) {
                Text(
                    text = if (bulkOp.finished) (if (isAr) "إغلاق" else "Close") else strings.cancel,
                    color = colors.textSecondary,
                )
            }
        },
    )
}

@Composable
internal fun BulkEditSongsDialog(
    selectedCount: Int,
    categories: List<Category>,
    bulkOp: BulkOperationState,
    onDismiss: () -> Unit,
    onApply: (
        categoryId: String?,
        keywords: String?,
        sourcePermission: String?,
        setNoMusicTrue: Boolean,
        setDraftOnly: Boolean,
    ) -> Unit,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR

    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var keywords by remember { mutableStateOf("") }
    var sourcePermission by remember { mutableStateOf("") }
    var setNoMusicTrue by remember { mutableStateOf(false) }
    var setDraftOnly by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!bulkOp.active) onDismiss() },
        containerColor = colors.cardBackground,
        title = {
            Text(
                text = if (isAr) {
                    "تعديل جماعي (${formatLocalizedDigits(selectedCount.toString(), strings.language)})"
                } else {
                    "Bulk Edit ($selectedCount)"
                },
                color = colors.yellow,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (isAr) "اترك أي حقل فارغاً لعدم تغييره:" else "Leave any field blank to keep unchanged:",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                Text(
                    text = if (isAr) "تغيير القسم (اختياري):" else "Change Category (optional):",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = selectedCategoryId == null,
                        onClick = { selectedCategoryId = null },
                        label = { Text(if (isAr) "بدون تغيير" else "Keep") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.cardElevated,
                            selectedLabelColor = colors.textPrimary,
                            containerColor = colors.navyBackground,
                            labelColor = colors.textSecondary,
                        ),
                        border = null,
                    )
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = { selectedCategoryId = cat.id },
                            label = { Text(cat.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.yellow,
                                selectedLabelColor = NavyDeep,
                                containerColor = colors.cardElevated,
                                labelColor = colors.textSecondary,
                            ),
                            border = null,
                        )
                    }
                }
                OutlinedTextField(
                    value = keywords,
                    onValueChange = { keywords = it },
                    label = { Text(if (isAr) "كلمات مفتاحية موحدة (اختياري)" else "Shared keywords (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = sourcePermission,
                    onValueChange = { sourcePermission = it },
                    label = { Text(if (isAr) "المصدر والإذن (اختياري)" else "Source permission (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isAr) "تأكيد «بدون موسيقى» للجميع" else "Mark all no_music",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = setNoMusicTrue, onCheckedChange = { setNoMusicTrue = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isAr) "تحويل المحدد إلى مسودة" else "Set all as Draft",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = setDraftOnly, onCheckedChange = { setDraftOnly = it }, enabled = !bulkOp.active)
                }
                BulkProgressBanner(bulkOp = bulkOp)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(
                        selectedCategoryId,
                        keywords.takeIf { it.isNotBlank() },
                        sourcePermission.takeIf { it.isNotBlank() },
                        setNoMusicTrue,
                        setDraftOnly,
                    )
                },
                enabled = !bulkOp.active,
                colors = ButtonDefaults.buttonColors(containerColor = colors.yellow, contentColor = NavyDeep),
            ) {
                if (bulkOp.active) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = NavyDeep,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    if (isAr) {
                        if (bulkOp.active) "جاري التطبيق..." else "تطبيق التعديل"
                    } else {
                        if (bulkOp.active) "Applying..." else "Apply Changes"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !bulkOp.active) {
                Text(
                    text = if (bulkOp.finished) (if (isAr) "إغلاق" else "Close") else strings.cancel,
                    color = colors.textSecondary,
                )
            }
        },
    )
}

@Composable
internal fun BulkDeleteConfirmDialog(
    selectedCount: Int,
    bulkOp: BulkOperationState,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR

    AlertDialog(
        onDismissRequest = { if (!bulkOp.active) onDismiss() },
        containerColor = colors.cardBackground,
        title = {
            Text(
                text = if (isAr) "تأكيد الحذف الجماعي" else "Confirm Bulk Delete",
                color = colors.pink,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (isAr) {
                        "هل أنت متأكد من حذف ${formatLocalizedDigits(selectedCount.toString(), strings.language)} نشيد نهائياً؟"
                    } else {
                        "Delete $selectedCount selected nasheeds permanently?"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary,
                )
                BulkProgressBanner(bulkOp = bulkOp)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !bulkOp.active,
                colors = ButtonDefaults.buttonColors(containerColor = colors.pink, contentColor = Color.White),
            ) {
                if (bulkOp.active) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    if (isAr) {
                        if (bulkOp.active) "جاري الحذف..." else "حذف نهائي"
                    } else {
                        if (bulkOp.active) "Deleting..." else "Delete"
                    },
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !bulkOp.active) {
                Text(
                    text = if (bulkOp.finished) (if (isAr) "إغلاق" else "Close") else strings.cancel,
                    color = colors.textSecondary,
                )
            }
        },
    )
}
