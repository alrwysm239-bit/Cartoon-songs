package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Song
import com.example.data.model.toArabicDigits
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.NavyDeep
import kotlin.random.Random

fun normalizeDigitsToAscii(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
        when (ch) {
            in '\u0660'..'\u0669' -> sb.append('0' + (ch - '\u0660'))
            in '\u06F0'..'\u06F9' -> sb.append('0' + (ch - '\u06F0'))
            in '0'..'9' -> sb.append(ch)
        }
    }
    return sb.toString()
}

fun parseHexColor(hex: String, fallback: Color): Color {
    return runCatching {
        val clean = hex.trim().removePrefix("#")
        val parsed = clean.toLong(16)
        when (clean.length) {
            6 -> Color(0xFF000000L or parsed)
            8 -> Color(parsed)
            else -> fallback
        }
    }.getOrDefault(fallback)
}

enum class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val tag: String,
) {
    HOME("home", "الرئيسية", Icons.Rounded.Home, "nav_home"),
    SEARCH("search", "بحث", Icons.Rounded.Search, "nav_search"),
    FAVORITES("favorites", "المفضلة", Icons.Rounded.Favorite, "nav_favorites"),
    SETTINGS("settings", "الإعدادات", Icons.Rounded.Settings, "nav_settings"),
}

@Composable
fun AnasheedBottomBar(
    currentRoute: String,
    onNavigate: (BottomNavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(26.dp),
        color = colors.navPillBackground,
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomNavTab.entries.forEach { tab ->
                val selected = currentRoute == tab.route
                val tint = if (selected) {
                    if (colors.isDark) colors.yellow else NavyDeep
                } else {
                    colors.textSecondary
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (selected && !colors.isDark) {
                                colors.yellow.copy(alpha = 0.25f)
                            } else if (selected) {
                                colors.cardElevated.copy(alpha = 0.55f)
                            } else {
                                Color.Transparent
                            }
                        )
                        .clickable { onNavigate(tab) }
                        .padding(vertical = 6.dp)
                        .testTag(tab.tag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun SongListCard(
    song: Song,
    badgeColor: Color,
    categoryName: String?,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onPlay)
            .testTag("song_card_${song.id}"),
        shape = RoundedCornerShape(20.dp),
        color = colors.cardBackground,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Play icon square badge matching the mockup
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(badgeColor),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "تشغيل ${song.title}",
                        tint = NavyDeep,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = toArabicDigits(song.durationFormatted),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    if (!categoryName.isNullOrBlank()) {
                        Text(
                            text = "• $categoryName",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.turquoise,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (onAddToPlaylist != null) {
                IconButton(
                    onClick = onAddToPlaylist,
                    modifier = Modifier.testTag("add_playlist_${song.id}"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = "إضافة لقائمة تشغيل",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            if (onToggleFavorite != null) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.testTag("fav_btn_${song.id}"),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة للمفضلة",
                        tint = if (isFavorite) colors.pink else colors.textSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    song: Song,
    isPlaying: Boolean,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenPlayer)
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(20.dp),
        color = colors.cardElevated,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.pink),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "المشغل",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "بدون موسيقى • ${toArabicDigits(song.durationFormatted)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.turquoise,
                    maxLines = 1,
                )
            }
            IconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.testTag("mini_play_pause_btn"),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.yellow),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                        tint = NavyDeep,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag("mini_next_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "التالي",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
fun OfflineAndErrorBanner(
    isOffline: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    if (!isOffline && errorMessage.isNullOrBlank()) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (isOffline) colors.pink.copy(alpha = 0.22f) else colors.yellow.copy(alpha = 0.18f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = "حالة الاتصال",
                tint = if (isOffline) colors.pink else colors.yellow,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (isOffline) {
                    "لا يوجد اتصال بالإنترنت — تشغيل يوتيوب يحتاج اتصالاً بالشبكة"
                } else {
                    errorMessage.orEmpty()
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onRetry, modifier = Modifier.testTag("retry_catalog_btn")) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "إعادة المحاولة",
                    tint = colors.yellow,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
fun ParentalGateDialog(
    title: String = "قفل الوالدين",
    subtitle: String = "هذا القسم مخصص للوالدين فقط لحماية الأطفال",
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit,
) {
    val colors = LocalAppColors.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var a by remember { mutableIntStateOf(Random.nextInt(3, 10)) }
    var b by remember { mutableIntStateOf(Random.nextInt(3, 10)) }
    var answerInput by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    fun verify() {
        if (isSubmitting) return
        val parsed = normalizeDigitsToAscii(answerInput).toIntOrNull()
        if (parsed != null && parsed == (a * b)) {
            isSubmitting = true
            errorText = null
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            onUnlocked()
        } else {
            errorText = "الإجابة غير صحيحة، حاول مرة أخرى"
            a = Random.nextInt(3, 10)
            b = Random.nextInt(3, 10)
            answerInput = ""
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (!isSubmitting) {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
                onDismiss()
            }
        },
        containerColor = colors.cardBackground,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textPrimary,
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(colors.yellow),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = NavyDeep,
                    modifier = Modifier.size(28.dp),
                )
            }
        },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.yellow,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardElevated,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "للمتابعة، ما حاصل ضرب:  ${toArabicDigits(a.toString())} × ${toArabicDigits(b.toString())} ؟",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(14.dp),
                    )
                }
                OutlinedTextField(
                    value = answerInput,
                    onValueChange = { raw ->
                        // Accept both Arabic (٠-٩ / ۰-۹) and English (0-9) digits
                        val filtered = raw.filter { ch ->
                            ch in '0'..'9' || ch in '\u0660'..'\u0669' || ch in '\u06F0'..'\u06F9'
                        }
                        if (filtered.length <= 4) {
                            answerInput = filtered
                            errorText = null
                        }
                    },
                    singleLine = true,
                    label = { Text("اكتب الناتج (أرقام عربية أو إنجليزية)") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { verify() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("parental_gate_input"),
                )
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.pink,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { verify() },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.yellow,
                    contentColor = NavyDeep,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("parental_gate_submit"),
            ) {
                Text("تحقق ودخول", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (!isSubmitting) {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        onDismiss()
                    }
                },
            ) {
                Text("إلغاء", color = colors.textSecondary)
            }
        },
    )
}

@Composable
fun DailyLimitReachedBanner(
    limitMinutes: Int,
    onUnlockExtraTime: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.pink.copy(alpha = 0.2f),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "انتهى الوقت",
                tint = colors.pink,
                modifier = Modifier.size(32.dp),
            )
            Text(
                text = "انتهى وقت المشاهدة اليومي (${toArabicDigits(limitMinutes.toString())} دقيقة)",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = "يمكن للوالدين تمديد الوقت أو تصفير العداد من الإعدادات",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Button(
                onClick = onUnlockExtraTime,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.yellow,
                    contentColor = NavyDeep,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("unlock_daily_limit_btn"),
            ) {
                Text("فتح قفل الوالدين", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AddToPlaylistDialog(
    song: Song,
    playlists: List<com.example.data.model.UserPlaylist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onCreateAndAdd: (String) -> Unit,
) {
    val colors = LocalAppColors.current
    var newPlaylistName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "إضافة لقائمة تشغيل",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.yellow,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = colors.textSecondary)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                )
                if (playlists.isNotEmpty()) {
                    playlists.forEach { pl ->
                        val alreadyAdded = song.id in pl.songIds
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !alreadyAdded) {
                                    onSelectPlaylist(pl.id)
                                    onDismiss()
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = colors.cardElevated,
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(pl.name, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (alreadyAdded) "مضاف" else "${toArabicDigits(pl.songIds.size.toString())} أنشودة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (alreadyAdded) colors.turquoise else colors.textSecondary,
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("أو أنشئ قائمة جديدة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newPlaylistName.isNotBlank()) {
                        onCreateAndAdd(newPlaylistName)
                        onDismiss()
                    }
                },
                enabled = newPlaylistName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.yellow, contentColor = NavyDeep),
            ) {
                Text("إنشاء وإضافة", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إغلاق", color = colors.textSecondary)
            }
        },
    )
}
