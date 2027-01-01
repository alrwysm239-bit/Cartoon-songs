package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppAnnouncement
import com.example.data.model.AppLanguage
import com.example.data.model.KidAvatar
import com.example.data.model.KidProfile
import com.example.data.model.Song
import com.example.data.model.formatDuration
import com.example.data.model.toArabicDigits
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.formatLocalizedDigits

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
    val icon: ImageVector,
    val tag: String,
) {
    HOME("home", Icons.Rounded.Home, "nav_home"),
    SEARCH("search", Icons.Rounded.Search, "nav_search"),
    FAVORITES("favorites", Icons.Rounded.Favorite, "nav_favorites"),
    SETTINGS("settings", Icons.Rounded.Settings, "nav_settings");

    @Composable
    fun localizedLabel(): String {
        val strings = LocalAppStrings.current
        return when (this) {
            HOME -> strings.navHome
            SEARCH -> strings.navSearch
            FAVORITES -> strings.navFavorites
            SETTINGS -> strings.navSettings
        }
    }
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
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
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
                val label = tab.localizedLabel()
                val tint = if (selected) {
                    if (colors.isDark) colors.yellow else NavyDeep
                } else {
                    colors.textSecondary
                }
                val bgColor = when {
                    selected && !colors.isDark -> colors.yellow.copy(alpha = 0.25f)
                    selected -> colors.cardElevated.copy(alpha = 0.55f)
                    else -> Color.Transparent
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = bgColor,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Tab) { onNavigate(tab) }
                        .testTag(tab.tag),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = label,
                            tint = tint,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = tint,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AnasheedNavigationRail(
    currentRoute: String,
    onNavigate: (BottomNavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    NavigationRail(
        modifier = modifier.fillMaxHeight(),
        containerColor = colors.navPillBackground,
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            BottomNavTab.entries.forEach { tab ->
                val selected = currentRoute == tab.route
                val label = tab.localizedLabel()
                NavigationRailItem(
                    selected = selected,
                    onClick = { onNavigate(tab) },
                    icon = {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = label,
                        )
                    },
                    label = {
                        Text(
                            text = label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = NavyDeep,
                        selectedTextColor = if (colors.isDark) colors.yellow else NavyDeep,
                        indicatorColor = colors.yellow,
                        unselectedIconColor = colors.textSecondary,
                        unselectedTextColor = colors.textSecondary,
                    ),
                    modifier = Modifier.testTag("rail_${tab.tag}"),
                )
            }
        }
    }
}

@Composable
fun KidAvatarImage(
    avatarId: String,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val avatar = KidAvatar.fromId(avatarId)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(avatar.drawableRes)
    } else {
        null
    }
    AsyncImage(
        model = avatar.drawableRes,
        contentDescription = avatar.labelAr,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape),
    )
}

@Composable
fun KidProfileDialog(
    initialProfile: KidProfile,
    onDismiss: () -> Unit,
    onSave: (name: String, avatarId: String) -> Unit,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(initialProfile.name) }
    var selectedAvatarId by remember { mutableStateOf(initialProfile.avatarId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        title = {
            Text(strings.kidProfileTitle, color = colors.yellow)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 28) name = it },
                    label = { Text(strings.kidNameLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kid_profile_name_input"),
                )
                Text(
                    text = strings.chooseAvatar,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KidAvatar.entries.forEach { avatar ->
                        val selected = selectedAvatarId == avatar.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { selectedAvatarId = avatar.id }
                                .padding(6.dp)
                                .testTag("avatar_option_${avatar.id}"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (selected) 3.dp else 0.dp,
                                        color = if (selected) colors.yellow else Color.Transparent,
                                        shape = CircleShape,
                                    ),
                            ) {
                                KidAvatarImage(avatarId = avatar.id, size = 58.dp)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (strings.language == AppLanguage.AR) avatar.labelAr else avatar.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) colors.yellow else colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, selectedAvatarId) },
                colors = ButtonDefaults.buttonColors(containerColor = colors.yellow, contentColor = NavyDeep),
                modifier = Modifier.testTag("kid_profile_save_btn"),
            ) {
                Text(strings.save, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = colors.textSecondary)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SongListCard(
    song: Song,
    badgeColor: Color,
    categoryName: String?,
    isFavorite: Boolean,
    isInListenLater: Boolean = false,
    savedPositionSeconds: Float = 0f,
    isDownloaded: Boolean = false,
    downloadProgress: Float? = null,
    onPlay: () -> Unit,
    onToggleFavorite: (() -> Unit)? = null,
    onToggleListenLater: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onToggleDownload: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    val isNewSong = remember(song.createdAt) { song.isNewWithinDays(7) }
    val hasActions = (song.isAudioFile && onToggleDownload != null) ||
        onToggleListenLater != null ||
        onAddToPlaylist != null ||
        onToggleFavorite != null
    val thumbUrl = song.effectiveThumbnailUrl

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onPlay)
            .testTag("song_card_${song.id}"),
        shape = RoundedCornerShape(20.dp),
        color = colors.cardBackground,
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = if (hasActions) 4.dp else 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                // Thumbnail with fallback colored icon box
                Box(
                    modifier = Modifier
                        .width(84.dp)
                        .height(60.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(badgeColor.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (thumbUrl.isNotBlank()) {
                        AsyncImage(
                            model = thumbUrl,
                            contentDescription = song.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color.Black.copy(alpha = 0.2f)),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(badgeColor),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = when {
                                song.isAudioFile -> Icons.Rounded.GraphicEq
                                song.isSoundCloud -> Icons.Rounded.Cloud
                                else -> Icons.Rounded.PlayArrow
                            },
                            contentDescription = null,
                            tint = if (song.isSoundCloud) Color(0xFFFF7A00) else NavyDeep,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    // Full multi-line title with NO truncation
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        softWrap = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (isNewSong) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.pink,
                            ) {
                                Text(
                                    text = strings.newBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        if (song.isAudioFile) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.purple.copy(alpha = 0.25f),
                            ) {
                                Text(
                                    text = strings.audioBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.purple,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        } else if (song.isSoundCloud) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFFF7A00).copy(alpha = 0.22f),
                            ) {
                                Text(
                                    text = "SoundCloud",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFF7A00),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = formatLocalizedDigits(song.durationFormatted, strings.language),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                        )
                        if (!categoryName.isNullOrBlank()) {
                            Text(
                                text = "• $categoryName",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.turquoise,
                            )
                        }
                    }
                    if (savedPositionSeconds >= 3f) {
                        Text(
                            text = "${strings.resumeLabel} ${formatLocalizedDigits(formatDuration(savedPositionSeconds.toInt()), strings.language)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.yellow,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            if (hasActions) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (song.isAudioFile && onToggleDownload != null) {
                        if (downloadProgress != null) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    progress = { downloadProgress },
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = colors.turquoise,
                                )
                            }
                        } else {
                            IconButton(
                                onClick = onToggleDownload,
                                modifier = Modifier.testTag("download_audio_${song.id}"),
                            ) {
                                Icon(
                                    imageVector = if (isDownloaded) Icons.Rounded.CloudDone else Icons.Rounded.CloudDownload,
                                    contentDescription = if (isDownloaded) strings.downloadedOffline else strings.downloadOffline,
                                    tint = if (isDownloaded) colors.turquoise else colors.textSecondary,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                    }

                    if (onToggleListenLater != null) {
                        IconButton(
                            onClick = onToggleListenLater,
                            modifier = Modifier.testTag("listen_later_btn_${song.id}"),
                        ) {
                            Icon(
                                imageVector = if (isInListenLater) Icons.Rounded.WatchLater else Icons.Outlined.WatchLater,
                                contentDescription = if (isInListenLater) strings.inListenLater else strings.listenLaterAction,
                                tint = if (isInListenLater) colors.yellow else colors.textSecondary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }

                    if (onAddToPlaylist != null) {
                        IconButton(
                            onClick = onAddToPlaylist,
                            modifier = Modifier.testTag("add_playlist_${song.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                contentDescription = strings.playlistsTab,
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
                                contentDescription = strings.favorite,
                                tint = if (isFavorite) colors.pink else colors.textSecondary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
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
    val strings = LocalAppStrings.current
    val thumbUrl = song.effectiveThumbnailUrl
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
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            song.isAudioFile -> colors.purple
                            song.isSoundCloud -> Color(0xFFFF7A00)
                            else -> colors.pink
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (thumbUrl.isNotBlank()) {
                    AsyncImage(
                        model = thumbUrl,
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize(),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Color.Black.copy(alpha = 0.25f)),
                    )
                }
                Icon(
                    imageVector = when {
                        song.isAudioFile -> Icons.Rounded.GraphicEq
                        song.isSoundCloud -> Icons.Rounded.Cloud
                        else -> Icons.Rounded.PlayArrow
                    },
                    contentDescription = strings.playerTitle,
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
                val subtitleSuffix = when {
                    song.isAudioFile -> "${strings.audioBadge} • ${strings.backgroundPlaybackBadge}"
                    song.isSoundCloud -> "SoundCloud • ${formatLocalizedDigits(song.durationFormatted, strings.language)}"
                    else -> "${strings.noMusic} • ${formatLocalizedDigits(song.durationFormatted, strings.language)}"
                }
                Text(
                    text = subtitleSuffix,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.turquoise,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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
                        contentDescription = null,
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
                    contentDescription = strings.next,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
fun AnnouncementBanner(
    announcement: AppAnnouncement,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.purple.copy(alpha = 0.25f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.purple),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = announcement.title,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = announcement.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.yellow,
                )
                Text(
                    text = announcement.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textPrimary,
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = colors.textSecondary,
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
    val strings = LocalAppStrings.current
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
                contentDescription = null,
                tint = if (isOffline) colors.pink else colors.yellow,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (isOffline) {
                    if (strings.language == AppLanguage.AR) {
                        "لا يوجد اتصال بالإنترنت — تم عرض القائمة المحفوظة مؤقتاً"
                    } else {
                        "Offline mode — showing cached nasheed list"
                    }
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
                    contentDescription = null,
                    tint = colors.yellow,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
fun DailyLimitReachedBanner(
    limitMinutes: Int,
    onUnlockExtraTime: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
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
                contentDescription = null,
                tint = colors.pink,
                modifier = Modifier.size(32.dp),
            )
            Text(
                text = if (strings.language == AppLanguage.AR) {
                    "انتهى وقت المشاهدة اليومي (${toArabicDigits(limitMinutes.toString())} دقيقة)"
                } else {
                    "Daily watch limit reached ($limitMinutes min)"
                },
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = if (strings.language == AppLanguage.AR) {
                    "يمكن للوالدين تمديد الوقت أو تصفير العداد"
                } else {
                    "Parents can extend watch time"
                },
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
                Text(strings.extendTime, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun BedtimeReachedBanner(
    onUnlockBedtime: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.purple.copy(alpha = 0.24f),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Bedtime,
                contentDescription = null,
                tint = colors.yellow,
                modifier = Modifier.size(32.dp),
            )
            Text(
                text = strings.bedtimeBannerTitle,
                style = MaterialTheme.typography.titleMedium,
                color = colors.yellow,
            )
            Text(
                text = strings.bedtimeBannerSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Button(
                onClick = onUnlockBedtime,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.yellow,
                    contentColor = NavyDeep,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("unlock_bedtime_btn"),
            ) {
                Text(strings.extendTime, fontWeight = FontWeight.Bold)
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
    val strings = LocalAppStrings.current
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
                    text = strings.playlistsTab,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.yellow,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = colors.textSecondary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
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
                                    text = if (alreadyAdded) {
                                        if (strings.language == AppLanguage.AR) "مضاف" else "Added"
                                    } else {
                                        formatLocalizedDigits(pl.songIds.size.toString(), strings.language)
                                    },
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
                    label = { Text(strings.createPlaylist) },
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
                Text(strings.save, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close, color = colors.textSecondary)
            }
        },
    )
}

@Composable
fun SuggestNasheedDialog(
    onDismiss: () -> Unit,
    onSubmit: (title: String, notes: String) -> Unit,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = colors.yellow)
                Text(strings.suggestNasheedTitle, color = colors.yellow)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = strings.suggestNasheedSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 160) title = it },
                    label = { Text(strings.suggestTitleLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("suggest_title_input"),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 400) notes = it },
                    label = { Text(strings.suggestNotesLabel) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("suggest_notes_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSubmit(title, notes)
                        onDismiss()
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.yellow, contentColor = NavyDeep),
                modifier = Modifier.testTag("suggest_submit_btn"),
            ) {
                Text(strings.sendSuggestion, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel, color = colors.textSecondary)
            }
        },
    )
}
