package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LyricLine
import com.example.data.model.LyricsLanguage
import com.example.data.model.SongMediaType
import com.example.data.model.SyncedLyricsHelper
import com.example.data.network.GeminiLyricsHelper
import com.example.ui.AdminUiState
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.NavyDeep
import java.util.UUID

/**
 * Reusable lyrics editor embedded inside SongEditorDialog.
 * - For AUDIO nasheeds: shows encrypted local Gemini API key field and "استخراج الكلمات" button.
 * - For BOTH audio & YouTube: offers plain/LRC text editing and editable line-by-line timestamp sync.
 */
@Composable
fun LyricsEditorSection(
    mediaType: SongMediaType,
    audioUrl: String,
    hasLocalAudioBytes: Boolean,
    lyricsText: String,
    onLyricsTextChange: (String) -> Unit,
    lyricLines: List<LyricLine>,
    onLyricLinesChange: (List<LyricLine>) -> Unit,
    durationSecondsHint: Int,
    adminState: AdminUiState,
    initialSavedGeminiApiKey: String,
    initialSavedGeminiModelId: String = GeminiLyricsHelper.DEFAULT_MODEL_ID,
    onSaveGeminiApiKey: (String) -> Unit,
    onClearGeminiApiKey: () -> Unit,
    onSaveGeminiModelId: (String) -> Unit = {},
    onResetGeminiModelId: () -> Unit = {},
    onExtractLyrics: (apiKey: String, audioUrl: String, modelId: String, language: LyricsLanguage) -> Unit,
) {
    val colors = LocalAppColors.current
    var editorMode by remember { mutableIntStateOf(if (SyncedLyricsHelper.hasSyncedTimestamps(lyricLines)) 1 else 0) }
    var geminiKeyInput by remember { mutableStateOf(initialSavedGeminiApiKey) }
    var geminiModelInput by remember(initialSavedGeminiModelId) { mutableStateOf(initialSavedGeminiModelId) }
    var selectedLanguage by remember { mutableStateOf(LyricsLanguage.BOTH) }
    var showGeminiKey by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.cardElevated.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, colors.yellow.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "كلمات النشيد والتزامن سطراً بسطر",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colors.yellow,
            )

            // Gemini AI Lyrics Extraction (Audio files ONLY)
            if (mediaType == SongMediaType.AUDIO) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.purple.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors.purple.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colors.purple,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "استخراج الكلمات بالذكاء الاصطناعي (Gemini)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )
                        }
                        Text(
                            text = "يُحفظ مفتاح Gemini مشفّراً على جهازك فقط ولا يوجد داخل الكود. راجع الكلمات وعدّلها قبل النشر.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                        OutlinedTextField(
                            value = geminiKeyInput,
                            onValueChange = { geminiKeyInput = it },
                            label = { Text("مفتاح Gemini API (محلي مشفّر)") },
                            singleLine = true,
                            visualTransformation = if (showGeminiKey) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = colors.yellow)
                            },
                            trailingIcon = {
                                IconButton(onClick = { showGeminiKey = !showGeminiKey }) {
                                    Icon(
                                        imageVector = if (showGeminiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_gemini_key_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { onSaveGeminiApiKey(geminiKeyInput) },
                                enabled = geminiKeyInput.isNotBlank(),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(
                                    text = if (adminState.hasSavedGeminiApiKey) "تحديث المفتاح" else "حفظ المفتاح",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (adminState.hasSavedGeminiApiKey || geminiKeyInput.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        geminiKeyInput = ""
                                        onClearGeminiApiKey()
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("مسح المفتاح", color = colors.pink)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = geminiModelInput,
                            onValueChange = { geminiModelInput = it },
                            label = { Text("اسم موديل Gemini لكتابة الكلمات") },
                            placeholder = { Text(GeminiLyricsHelper.DEFAULT_MODEL_ID) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_gemini_model_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { onSaveGeminiModelId(geminiModelInput) },
                                enabled = geminiModelInput.isNotBlank(),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_save_gemini_model_btn"),
                            ) {
                                Text("حفظ الموديل", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            TextButton(
                                onClick = {
                                    geminiModelInput = GeminiLyricsHelper.DEFAULT_MODEL_ID
                                    onResetGeminiModelId()
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("الافتراضي", color = colors.turquoise)
                            }
                        }

                        Text(
                            text = "لغة النشيد للاستخراج:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LyricsLanguage.entries.forEach { lang ->
                                val selected = selectedLanguage == lang
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedLanguage = lang },
                                    label = {
                                        Text(
                                            text = lang.labelAr,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            maxLines = 1,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.yellow,
                                        selectedLabelColor = NavyDeep,
                                        containerColor = colors.cardBackground,
                                        labelColor = colors.textSecondary,
                                    ),
                                    border = null,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("lyrics_lang_${lang.name}"),
                                )
                            }
                        }

                        Button(
                            onClick = {
                                onExtractLyrics(geminiKeyInput, audioUrl, geminiModelInput, selectedLanguage)
                            },
                            enabled = !adminState.isExtractingLyrics &&
                                (hasLocalAudioBytes || audioUrl.isNotBlank()) &&
                                geminiKeyInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.purple,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("admin_extract_lyrics_btn"),
                        ) {
                            if (adminState.isExtractingLyrics) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("جاري استخراج الكلمات والتوقيت...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("كتابة الكلمات", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (!adminState.lyricsExtractionError.isNullOrBlank()) {
                            Text(
                                text = adminState.lyricsExtractionError,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.pink,
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = "لأناشيد يوتيوب: اكتب الكلمات يدوياً ويمكنك إضافة توقيت اختياري لكل سطر.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }

            // Mode Tabs: Raw Text / LRC vs Line-by-Line Synced Editor
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = editorMode == 0,
                    onClick = {
                        if (editorMode == 1) {
                            onLyricsTextChange(SyncedLyricsHelper.serializeToLyricsText(lyricLines))
                        }
                        editorMode = 0
                    },
                    label = {
                        Text(
                            text = "نص / LRC",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.yellow,
                        selectedLabelColor = NavyDeep,
                        containerColor = colors.cardBackground,
                        labelColor = colors.textSecondary,
                    ),
                    border = null,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("lyrics_mode_text"),
                )
                FilterChip(
                    selected = editorMode == 1,
                    onClick = {
                        if (editorMode == 0) {
                            val parsed = SyncedLyricsHelper.parseFromText(lyricsText)
                            onLyricLinesChange(parsed)
                        }
                        editorMode = 1
                    },
                    label = {
                        Text(
                            text = "تزامن سطر بسطر (${lyricLines.size})",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.turquoise,
                        selectedLabelColor = NavyDeep,
                        containerColor = colors.cardBackground,
                        labelColor = colors.textSecondary,
                    ),
                    border = null,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("lyrics_mode_sync"),
                )
            }

            if (editorMode == 0) {
                OutlinedTextField(
                    value = lyricsText,
                    onValueChange = { next ->
                        onLyricsTextChange(next)
                        onLyricLinesChange(SyncedLyricsHelper.parseFromText(next))
                    },
                    label = { Text("كلمات النشيد (يدعم صيغة [00:05] السطر)") },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        textDirection = TextDirection.Content,
                    ),
                    minLines = 4,
                    maxLines = Int.MAX_VALUE,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_lyrics_input"),
                )
            } else {
                // Helper buttons for line-by-line sync editing
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val lastMs = lyricLines.lastOrNull()?.timestampMs
                            val nextMs = if (lastMs != null) lastMs + 5_000L else 0L
                            val updated = lyricLines + LyricLine(
                                id = UUID.randomUUID().toString(),
                                timestampMs = nextMs,
                                text = "",
                            )
                            onLyricLinesChange(updated)
                            onLyricsTextChange(SyncedLyricsHelper.serializeToLyricsText(updated))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("lyrics_add_line_btn"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("إضافة سطر", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val updated = SyncedLyricsHelper.distributeTimestampsEvenly(
                                lines = lyricLines,
                                totalDurationSeconds = durationSecondsHint.coerceAtLeast(30),
                            )
                            onLyricLinesChange(updated)
                            onLyricsTextChange(SyncedLyricsHelper.serializeToLyricsText(updated))
                        },
                        enabled = lyricLines.any { it.text.isNotBlank() },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("lyrics_auto_time_btn"),
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("توزيع التوقيت", maxLines = 1)
                    }
                }

                if (lyricLines.isEmpty()) {
                    Text(
                        text = "لا توجد أسطر بعد. اضغط «إضافة سطر» أو اكتب الكلمات في تبويب «نص / LRC».",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        lyricLines.forEachIndexed { index, line ->
                            LyricLineSyncRow(
                                index = index,
                                totalCount = lyricLines.size,
                                line = line,
                                onUpdate = { updatedLine ->
                                    val updated = lyricLines.toMutableList().apply {
                                        set(index, updatedLine)
                                    }
                                    onLyricLinesChange(updated)
                                    onLyricsTextChange(SyncedLyricsHelper.serializeToLyricsText(updated))
                                },
                                onMove = { delta ->
                                    val target = index + delta
                                    if (target in lyricLines.indices) {
                                        val updated = lyricLines.toMutableList()
                                        val item = updated.removeAt(index)
                                        updated.add(target, item)
                                        onLyricLinesChange(updated)
                                        onLyricsTextChange(SyncedLyricsHelper.serializeToLyricsText(updated))
                                    }
                                },
                                onDelete = {
                                    val updated = lyricLines.toMutableList().apply {
                                        removeAt(index)
                                    }
                                    onLyricLinesChange(updated)
                                    onLyricsTextChange(SyncedLyricsHelper.serializeToLyricsText(updated))
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricLineSyncRow(
    index: Int,
    totalCount: Int,
    line: LyricLine,
    onUpdate: (LyricLine) -> Unit,
    onMove: (Int) -> Unit,
    onDelete: () -> Unit,
) {
    val colors = LocalAppColors.current
    var timeDraft by remember(line.id, line.timestampMs) {
        mutableStateOf(line.timestampMs?.let { SyncedLyricsHelper.formatTimestampMmSs(it) }.orEmpty())
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.cardBackground,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "#${index + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.yellow,
                )
                IconButton(
                    onClick = {
                        val base = line.timestampMs ?: 0L
                        val next = (base - 1_000L).coerceAtLeast(0L)
                        onUpdate(line.copy(timestampMs = next))
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "-1s",
                        tint = colors.pink,
                        modifier = Modifier.size(18.dp),
                    )
                }
                OutlinedTextField(
                    value = timeDraft,
                    onValueChange = { raw ->
                        timeDraft = raw
                        val parsed = SyncedLyricsHelper.parseTimestampMmSs(raw)
                        if (parsed != null || raw.isBlank()) {
                            onUpdate(line.copy(timestampMs = parsed))
                        }
                    },
                    placeholder = { Text("00:00", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.width(86.dp),
                )
                IconButton(
                    onClick = {
                        val base = line.timestampMs ?: 0L
                        val next = base + 1_000L
                        onUpdate(line.copy(timestampMs = next))
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "+1s",
                        tint = colors.turquoise,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    onClick = { onMove(-1) },
                    enabled = index > 0,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = "Up",
                        tint = if (index > 0) colors.textSecondary else colors.textSecondary.copy(alpha = 0.3f),
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = { onMove(1) },
                    enabled = index < totalCount - 1,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = "Down",
                        tint = if (index < totalCount - 1) colors.textSecondary else colors.textSecondary.copy(alpha = 0.3f),
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete line",
                        tint = colors.pink,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            val isRtlLine = SyncedLyricsHelper.detectLineIsRtl(line.text)
            OutlinedTextField(
                value = line.text,
                onValueChange = { onUpdate(line.copy(text = it)) },
                placeholder = { Text("اكتب سطر النشيد...") },
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    textDirection = if (isRtlLine) TextDirection.Rtl else TextDirection.Ltr,
                    textAlign = if (isRtlLine) TextAlign.Right else TextAlign.Left,
                ),
                singleLine = false,
                minLines = 1,
                maxLines = Int.MAX_VALUE,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lyric_line_text_$index"),
            )
        }
    }
}
