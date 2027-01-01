package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import com.example.data.model.AppLanguage
import com.example.data.model.LyricLine
import com.example.data.model.RepeatMode
import com.example.data.model.Song
import com.example.data.model.SyncedLyricsHelper
import com.example.data.model.formatDuration
import com.example.ui.PlayerUiState
import com.example.ui.components.BedtimeReachedBanner
import com.example.ui.components.DailyLimitReachedBanner
import com.example.ui.components.SoundCloudPlayerWebView
import com.example.ui.components.YouTubePlayerWebView
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.formatLocalizedDigits

@Composable
fun PlayerScreen(
    playerState: PlayerUiState,
    categoryName: String?,
    isFavorite: Boolean,
    isDailyLimitReached: Boolean,
    dailyLimitMinutes: Int,
    isBedtimeActive: Boolean,
    autoPlayNext: Boolean,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Float) -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleAutoPlayNext: () -> Unit,
    onSetFullscreen: (Boolean) -> Unit,
    onToggleFavorite: () -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onSubmitReport: (Song, String, String) -> Unit,
    onYouTubeStateChanged: (Boolean, Float, Float) -> Unit,
    onYouTubeEnded: () -> Unit,
    onYouTubeError: (Int) -> Unit,
    onLifecyclePause: () -> Unit,
    onUnlockDailyLimit: () -> Unit,
    onUnlockBedtime: () -> Unit,
    onPlayNextCard: (Song) -> Unit,
    onShareSong: (Song) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    bottomContentPadding: PaddingValues,
    isDownloaded: Boolean = false,
    downloadProgress: Float? = null,
    onSetPlaybackSpeed: (Float) -> Unit = {},
    onToggleDownloadAudio: (Song) -> Unit = {},
    isInListenLater: Boolean = false,
    onToggleListenLater: () -> Unit = {},
    onSoundCloudError: (String) -> Unit = {},
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    val song = playerState.currentSong

    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showLyricsDialog by remember { mutableStateOf(false) }
    var listenLyricsMode by remember(song?.id) { mutableStateOf(song?.isAudioFile == true) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderDragValue by remember { mutableFloatStateOf(0f) }

    if (playerState.isFullscreen) {
        BackHandler { onSetFullscreen(false) }
    }

    if (song == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.navyBackground),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (strings.language == AppLanguage.AR) {
                    "اختر أنشودة لبدء التشغيل"
                } else {
                    "Pick a nasheed to start playing"
                },
                style = MaterialTheme.typography.titleMedium,
                color = colors.textSecondary,
            )
        }
        return
    }

    val duration = playerState.durationSeconds.coerceAtLeast(1f)
    val displayedProgress = if (isDraggingSlider) {
        sliderDragValue
    } else {
        playerState.currentSeconds.coerceIn(0f, duration)
    }
    val lyricLines = remember(song.id, song.lyrics, song.syncedLyrics) {
        song.parsedLyricLines
    }
    val hasSyncedTimestamps = remember(lyricLines) {
        SyncedLyricsHelper.hasSyncedTimestamps(lyricLines)
    }
    val currentPosMs = (displayedProgress * 1000f).toLong()
    val activeLyricIndex = remember(lyricLines, currentPosMs, hasSyncedTimestamps) {
        if (hasSyncedTimestamps) {
            SyncedLyricsHelper.findActiveLineIndex(lyricLines, currentPosMs)
        } else {
            -1
        }
    }

    @Composable
    fun PlayerHeader() {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("player_back_btn"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.back,
                    tint = colors.textPrimary,
                )
            }
            Text(
                text = strings.playerTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = if (colors.isDark) colors.yellow else NavyDeep,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
            )
            if (song.isYouTube) {
                IconButton(
                    onClick = { onSetFullscreen(true) },
                    modifier = Modifier.testTag("player_fullscreen_top_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = strings.fullscreen,
                        tint = colors.textSecondary,
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(48.dp))
            }
        }
    }

    @Composable
    fun PlayerVideoAndMeta() {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (song.isAudioFile) {
                // Mode switch exclusively for uploaded audio files
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = listenLyricsMode,
                        onClick = { listenLyricsMode = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                text = strings.listenAndLyricsMode,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.yellow,
                            selectedLabelColor = NavyDeep,
                            selectedLeadingIconColor = NavyDeep,
                            containerColor = colors.cardBackground,
                            labelColor = colors.textSecondary,
                        ),
                        border = null,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("player_mode_listen_lyrics"),
                    )
                    FilterChip(
                        selected = !listenLyricsMode,
                        onClick = { listenLyricsMode = false },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                text = strings.audioCoverMode,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.purple,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White,
                            containerColor = colors.cardBackground,
                            labelColor = colors.textSecondary,
                        ),
                        border = null,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("player_mode_cover_only"),
                    )
                }

                if (listenLyricsMode) {
                    // Static cover art header (no video) + large inline synced lyrics
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = colors.cardBackground,
                        border = BorderStroke(1.5.dp, colors.purple.copy(alpha = 0.5f)),
                        shadowElevation = 6.dp,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(colors.purple, colors.turquoise),
                                            ),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (song.effectiveThumbnailUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = song.effectiveThumbnailUrl,
                                            contentDescription = song.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.2f)),
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = strings.audioBadge,
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = colors.purple,
                                    ) {
                                        Text(
                                            text = "${strings.listenAndLyricsMode} • ${strings.backgroundPlaybackBadge}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                        )
                                    }
                                    if (hasSyncedTimestamps) {
                                        Text(
                                            text = strings.tapLineToSeek,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.turquoise,
                                        )
                                    }
                                    if (isDownloaded) {
                                        Text(
                                            text = strings.downloadedOffline,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.yellow,
                                        )
                                    }
                                }
                            }

                            InlineLyricsPanel(
                                lyricLines = lyricLines,
                                activeIndex = activeLyricIndex,
                                largeMode = true,
                                emptyMessage = strings.noLyricsYet,
                                onSeekToMs = { ms -> onSeekTo(ms / 1000f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("audio_listen_lyrics_panel"),
                            )
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                        shape = RoundedCornerShape(22.dp),
                        color = colors.cardBackground,
                        border = BorderStroke(1.5.dp, colors.purple.copy(alpha = 0.55f)),
                        shadowElevation = 8.dp,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            colors.purple.copy(alpha = 0.35f),
                                            colors.cardElevated,
                                            colors.turquoise.copy(alpha = 0.22f),
                                        ),
                                    ),
                                ),
                        ) {
                            if (song.effectiveThumbnailUrl.isNotBlank()) {
                                AsyncImage(
                                    model = song.effectiveThumbnailUrl,
                                    contentDescription = song.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .alpha(0.24f),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = colors.purple,
                                ) {
                                    Text(
                                        text = "${strings.audioBadge} • ${strings.backgroundPlaybackBadge}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                if (isDownloaded) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = colors.turquoise,
                                    ) {
                                        Text(
                                            text = strings.downloadedOffline,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NavyDeep,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(86.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (playerState.isPlaying) colors.yellow else colors.turquoise,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = strings.audioBadge,
                                    tint = NavyDeep,
                                    modifier = Modifier.size(46.dp),
                                )
                            }
                        }
                    }
                }
            } else if (song.isSoundCloud) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .testTag("soundcloud_widget_container"),
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF14141B),
                    border = BorderStroke(1.5.dp, Color(0xFFFF7A00).copy(alpha = 0.5f)),
                    shadowElevation = 8.dp,
                ) {
                    SoundCloudPlayerWebView(
                        trackUrl = song.trackUrl.orEmpty(),
                        shouldAutoPlay = playerState.isPlaying && !isDailyLimitReached && !isBedtimeActive,
                        playPauseCommandId = playerState.playPauseCommandId,
                        targetPlayingState = playerState.targetPlayingState,
                        seekCommandId = playerState.seekCommandId,
                        pendingSeekSeconds = playerState.pendingSeekSeconds,
                        volumeFraction = playerState.volumeFraction,
                        onStateChanged = onYouTubeStateChanged,
                        onEnded = onYouTubeEnded,
                        onError = onSoundCloudError,
                        onLifecyclePause = onLifecyclePause,
                        onExternalLinkRequested = onOpenExternalUrl,
                    )
                }

                // Inline lyrics underneath the SoundCloud widget (when added manually by Admin)
                if (lyricLines.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("soundcloud_inline_lyrics_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.cardBackground,
                        border = BorderStroke(1.dp, Color(0xFFFF7A00).copy(alpha = 0.35f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.lyricsTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.yellow,
                            )
                            InlineLyricsPanel(
                                lyricLines = lyricLines,
                                activeIndex = activeLyricIndex,
                                largeMode = false,
                                emptyMessage = strings.noLyricsYet,
                                onSeekToMs = { ms -> onSeekTo(ms / 1000f) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            } else if (!playerState.isFullscreen) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF05050A),
                    shadowElevation = 8.dp,
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        YouTubePlayerWebView(
                            videoId = song.youtubeId,
                            shouldAutoPlay = playerState.isPlaying && !isDailyLimitReached && !isBedtimeActive,
                            initialSeekSeconds = playerState.initialSeekSeconds,
                            playPauseCommandId = playerState.playPauseCommandId,
                            targetPlayingState = playerState.targetPlayingState,
                            seekCommandId = playerState.seekCommandId,
                            pendingSeekSeconds = playerState.pendingSeekSeconds,
                            volumeFraction = playerState.volumeFraction,
                            onStateChanged = onYouTubeStateChanged,
                            onEnded = onYouTubeEnded,
                            onError = onYouTubeError,
                            onLifecyclePause = onLifecyclePause,
                            onExternalLinkRequested = onOpenExternalUrl,
                        )
                    }
                }

                // Inline lyrics directly underneath the YouTube video (when added manually by Admin)
                if (lyricLines.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("youtube_inline_lyrics_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.cardBackground,
                        border = BorderStroke(1.dp, colors.yellow.copy(alpha = 0.35f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MenuBook,
                                        contentDescription = strings.lyricsTitle,
                                        tint = colors.yellow,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = strings.lyricsTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.yellow,
                                    )
                                }
                                if (hasSyncedTimestamps) {
                                    Text(
                                        text = strings.syncedLyricsHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.turquoise,
                                    )
                                }
                            }
                            InlineLyricsPanel(
                                lyricLines = lyricLines,
                                activeIndex = activeLyricIndex,
                                largeMode = false,
                                emptyMessage = strings.noLyricsYet,
                                onSeekToMs = { ms -> onSeekTo(ms / 1000f) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            if (playerState.playerError != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.pink.copy(alpha = 0.22f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = playerState.playerError,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.pink,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                    softWrap = true,
                )
                Text(
                    text = buildString {
                        append(strings.noMusic)
                        if (song.isAudioFile) {
                            append(" • ${strings.audioBadge}")
                        } else if (song.isSoundCloud) {
                            append(" • SoundCloud")
                        }
                        if (!categoryName.isNullOrBlank()) append(" • $categoryName")
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.turquoise,
                    fontWeight = FontWeight.Bold,
                )
                if (!song.sourcePermission.isNullOrBlank()) {
                    Text(
                        text = song.sourcePermission,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = displayedProgress,
                    onValueChange = {
                        isDraggingSlider = true
                        sliderDragValue = it
                    },
                    onValueChangeFinished = {
                        onSeekTo(sliderDragValue)
                        isDraggingSlider = false
                    },
                    valueRange = 0f..duration,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = colors.yellow,
                        inactiveTrackColor = colors.cardElevated,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_progress_slider"),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatLocalizedDigits(formatDuration(displayedProgress.toInt()), strings.language),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Text(
                        text = formatLocalizedDigits(formatDuration(duration.toInt()), strings.language),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }
    }

    @Composable
    fun PlayerControlsAndQueue() {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isDailyLimitReached) {
                DailyLimitReachedBanner(
                    limitMinutes = dailyLimitMinutes,
                    onUnlockExtraTime = onUnlockDailyLimit,
                )
            }
            if (isBedtimeActive) {
                BedtimeReachedBanner(onUnlockBedtime = onUnlockBedtime)
            }

            // Primary Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onPrevious)
                        .testTag("player_prev_btn"),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.cardBackground,
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strings.previous,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(colors.yellow)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("player_play_pause_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                        tint = NavyDeep,
                        modifier = Modifier.size(36.dp),
                    )
                }

                Surface(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onNext)
                        .testTag("player_next_btn"),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.cardBackground,
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strings.next,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Playback Speed Selector (Audio Nasheeds Only)
            if (song.isAudioFile) {
                val speedOptions = listOf(0.75f, 1.0f, 1.25f, 1.5f)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardBackground,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${strings.playbackSpeed}:",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary,
                            fontWeight = FontWeight.Bold,
                        )
                        speedOptions.forEach { spd ->
                            val selected = kotlin.math.abs(playerState.playbackSpeed - spd) < 0.01f
                            FilterChip(
                                selected = selected,
                                onClick = { onSetPlaybackSpeed(spd) },
                                label = {
                                    Text(
                                        text = "${spd}x",
                                        fontWeight = FontWeight.Bold,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.yellow,
                                    selectedLabelColor = NavyDeep,
                                    containerColor = colors.cardElevated,
                                    labelColor = colors.textPrimary,
                                ),
                                border = null,
                                modifier = Modifier.testTag("player_speed_$spd"),
                            )
                        }
                    }
                }
            }

            // Row 1 Action Pills: Repeat, Favorite, Sleep Timer, Auto-Next
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val repeatLabel = when (playerState.repeatMode) {
                    RepeatMode.OFF -> strings.repeat
                    RepeatMode.ALL -> strings.repeatAll
                    RepeatMode.ONE -> strings.repeatOne
                }
                PlayerActionTile(
                    label = repeatLabel,
                    icon = if (playerState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    isActive = playerState.repeatMode != RepeatMode.OFF,
                    activeColor = colors.turquoise,
                    onClick = onCycleRepeat,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("player_repeat_btn"),
                )
                PlayerActionTile(
                    label = if (isFavorite) strings.inFavorites else strings.favorite,
                    icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    isActive = isFavorite,
                    activeColor = colors.pink,
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("player_fav_btn"),
                )
                val sleepLabel = playerState.sleepTimerRemainingSeconds?.let { rem ->
                    formatLocalizedDigits(formatDuration(rem), strings.language)
                } ?: strings.sleepTimer
                PlayerActionTile(
                    label = sleepLabel,
                    icon = Icons.Rounded.Bedtime,
                    isActive = playerState.sleepTimerRemainingSeconds != null,
                    activeColor = colors.purple,
                    onClick = { showSleepTimerDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("player_sleep_btn"),
                )
                PlayerActionTile(
                    label = strings.autoPlayNext,
                    icon = Icons.Rounded.AutoAwesomeMotion,
                    isActive = autoPlayNext,
                    activeColor = colors.yellow,
                    onClick = onToggleAutoPlayNext,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("player_autonext_btn"),
                )
            }

            // Row 2 Action Pills: Shuffle, Fullscreen / Offline Download, Share, Report
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlayerActionTile(
                    label = strings.shuffle,
                    icon = Icons.Rounded.Shuffle,
                    isActive = playerState.isShuffle,
                    activeColor = colors.yellow,
                    onClick = onToggleShuffle,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("player_shuffle_btn"),
                )
                if (song.isAudioFile) {
                    val dlLabel = when {
                        downloadProgress != null -> "${(downloadProgress * 100).toInt()}%"
                        isDownloaded -> strings.downloadedOffline
                        else -> strings.downloadOffline
                    }
                    PlayerActionTile(
                        label = dlLabel,
                        icon = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                        isActive = isDownloaded || downloadProgress != null,
                        activeColor = colors.turquoise,
                        onClick = {
                            if (downloadProgress == null) {
                                onToggleDownloadAudio(song)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("player_download_audio_btn"),
                    )
                } else {
                    PlayerActionTile(
                        label = strings.fullscreen,
                        icon = Icons.Rounded.Fullscreen,
                        isActive = false,
                        activeColor = colors.turquoise,
                        onClick = { onSetFullscreen(true) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("player_fullscreen_btn"),
                    )
                }
                PlayerActionTile(
                    label = strings.share,
                    icon = Icons.Rounded.Share,
                    isActive = false,
                    activeColor = colors.purple,
                    onClick = { onShareSong(song) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("player_share_btn"),
                )
                PlayerActionTile(
                    label = strings.report,
                    icon = Icons.Rounded.Flag,
                    isActive = false,
                    activeColor = colors.pink,
                    onClick = { showReportDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("player_report_btn"),
                )
            }

            // Listen Later Quick Toggle Button
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onToggleListenLater)
                    .testTag("player_listen_later_btn"),
                shape = RoundedCornerShape(16.dp),
                color = if (isInListenLater) colors.yellow.copy(alpha = 0.2f) else colors.cardBackground,
                border = if (isInListenLater) BorderStroke(1.dp, colors.yellow.copy(alpha = 0.6f)) else null,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (isInListenLater) Icons.Rounded.WatchLater else Icons.Outlined.WatchLater,
                        contentDescription = if (isInListenLater) strings.inListenLater else strings.listenLaterAction,
                        tint = if (isInListenLater) colors.yellow else colors.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isInListenLater) strings.inListenLater else strings.listenLaterAction,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isInListenLater) colors.yellow else colors.textPrimary,
                    )
                }
            }

            // Lyrics Button (when lyrics are present)
            if (!song.lyrics.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showLyricsDialog = true }
                        .testTag("player_lyrics_btn"),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.yellow.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = strings.lyricsTitle,
                            tint = colors.yellow,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.lyricsTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.yellow,
                        )
                    }
                }
            }

            // Up Next Card
            playerState.nextSong?.let { upcoming ->
                if (upcoming.id != song.id) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onPlayNextCard(upcoming) }
                            .testTag("player_up_next_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.cardBackground,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val nextThumb = upcoming.effectiveThumbnailUrl
                            Box(
                                modifier = Modifier
                                    .width(64.dp)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.pink),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (nextThumb.isNotBlank()) {
                                    AsyncImage(
                                        model = nextThumb,
                                        contentDescription = upcoming.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.matchParentSize(),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.92f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = strings.next,
                                        tint = NavyDeep,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${strings.upNextPrefix} ${upcoming.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    softWrap = true,
                                )
                                Text(
                                    text = formatLocalizedDigits(upcoming.durationFormatted, strings.language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.navyBackground),
    ) {
        val useTwoPaneLayout = maxWidth >= 700.dp || (maxWidth > maxHeight && maxWidth >= 520.dp)
        if (useTwoPaneLayout) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1140.dp)
                    .align(Alignment.TopCenter)
                    .padding(
                        start = 18.dp,
                        end = 18.dp,
                        top = 6.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PlayerHeader()
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = bottomContentPadding.calculateBottomPadding() + 20.dp),
                    ) {
                        PlayerVideoAndMeta()
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = bottomContentPadding.calculateBottomPadding() + 20.dp),
                    ) {
                        PlayerControlsAndQueue()
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 18.dp,
                        end = 18.dp,
                        top = 8.dp,
                        bottom = bottomContentPadding.calculateBottomPadding() + 24.dp,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                PlayerHeader()
                PlayerVideoAndMeta()
                PlayerControlsAndQueue()
            }
        }
    }

    // Fullscreen Overlay Dialog (YouTube Video Only)
    if (playerState.isFullscreen && song.isYouTube) {
        Dialog(
            onDismissRequest = { onSetFullscreen(false) },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            val dialogView = LocalView.current
            val context = LocalContext.current
            val isDark = colors.isDark
            val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
            val activityWindow = (context as? Activity)?.window

            DisposableEffect(dialogWindow, activityWindow, isDark) {
                val windows = listOfNotNull(activityWindow, dialogWindow).distinct()
                windows.forEach { w ->
                    WindowCompat.setDecorFitsSystemWindows(w, false)
                    val controller = WindowCompat.getInsetsController(w, dialogView)
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                }
                onDispose {
                    activityWindow?.let { w ->
                        val controller = WindowCompat.getInsetsController(w, w.decorView)
                        controller.show(WindowInsetsCompat.Type.systemBars())
                        controller.isAppearanceLightStatusBars = !isDark
                        controller.isAppearanceLightNavigationBars = !isDark
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
            ) {
                YouTubePlayerWebView(
                    videoId = song.youtubeId,
                    shouldAutoPlay = playerState.isPlaying && !isDailyLimitReached && !isBedtimeActive,
                    initialSeekSeconds = playerState.currentSeconds,
                    playPauseCommandId = playerState.playPauseCommandId,
                    targetPlayingState = playerState.targetPlayingState,
                    seekCommandId = playerState.seekCommandId,
                    pendingSeekSeconds = playerState.pendingSeekSeconds,
                    volumeFraction = playerState.volumeFraction,
                    onStateChanged = onYouTubeStateChanged,
                    onEnded = onYouTubeEnded,
                    onError = onYouTubeError,
                    onLifecyclePause = onLifecyclePause,
                    onExternalLinkRequested = onOpenExternalUrl,
                    modifier = Modifier.fillMaxSize(),
                )
                IconButton(
                    onClick = { onSetFullscreen(false) },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .safeDrawingPadding()
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                        .testTag("exit_fullscreen_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FullscreenExit,
                        contentDescription = strings.close,
                        tint = Color.White,
                    )
                }
            }
        }
    }

    // Lyrics Dialog (Full expanded view with active line highlighting)
    if (showLyricsDialog && lyricLines.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showLyricsDialog = false },
            containerColor = colors.cardBackground,
            title = {
                Text(
                    text = "${strings.lyricsTitle} • ${song.title}",
                    color = colors.yellow,
                )
            },
            text = {
                InlineLyricsPanel(
                    lyricLines = lyricLines,
                    activeIndex = activeLyricIndex,
                    largeMode = true,
                    emptyMessage = strings.noLyricsYet,
                    onSeekToMs = { ms ->
                        onSeekTo(ms / 1000f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                )
            },
            confirmButton = {
                TextButton(onClick = { showLyricsDialog = false }) {
                    Text(strings.close, color = colors.yellow, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    // Sleep Timer Dialog
    if (showSleepTimerDialog) {
        val options = listOf(10, 20, 30, 45, 60)
        AlertDialog(
            onDismissRequest = { showSleepTimerDialog = false },
            containerColor = colors.cardBackground,
            title = { Text(strings.sleepTimer, color = colors.yellow) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (strings.language == AppLanguage.AR) {
                            "يتوقف التشغيل تلقائياً بعد انتهاء المدة:"
                        } else {
                            "Playback stops automatically after:"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.purple.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = strings.sleepFadeNote,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.purple,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                    options.forEach { mins ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSetSleepTimer(mins)
                                    showSleepTimerDialog = false
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = colors.cardElevated,
                        ) {
                            Text(
                                text = if (strings.language == AppLanguage.AR) {
                                    "${formatLocalizedDigits(mins.toString(), strings.language)} دقيقة"
                                } else {
                                    "$mins minutes"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                    if (playerState.sleepTimerRemainingSeconds != null) {
                        TextButton(
                            onClick = {
                                onSetSleepTimer(null)
                                showSleepTimerDialog = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (strings.language == AppLanguage.AR) "إلغاء المؤقت الحالي" else "Cancel timer",
                                color = colors.pink,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepTimerDialog = false }) {
                    Text(strings.close, color = colors.textSecondary)
                }
            },
        )
    }

    // Report Song Dialog
    if (showReportDialog) {
        val reasons = if (strings.language == AppLanguage.AR) {
            listOf(
                "يحتوي على موسيقى أو إيقاع",
                "الرابط لا يعمل",
                "غير مناسب للأطفال",
                "خطأ في القسم أو الاسم",
            )
        } else {
            listOf(
                "Contains music or rhythm",
                "Video link is broken",
                "Not suitable for kids",
                "Wrong category or title",
            )
        }
        var selectedReason by remember { mutableStateOf(reasons.first()) }
        var details by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = colors.cardBackground,
            title = { Text(strings.report, color = colors.pink) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    reasons.forEach { reason ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedReason = reason }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selectedReason == reason,
                                onClick = { selectedReason = reason },
                            )
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                            )
                        }
                    }
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = {
                            Text(
                                if (strings.language == AppLanguage.AR) {
                                    "ملاحظات إضافية (اختياري)"
                                } else {
                                    "Additional notes (optional)"
                                },
                            )
                        },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitReport(song, selectedReason, details)
                        showReportDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.pink,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(strings.report, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text(strings.cancel, color = colors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun PlayerActionTile(
    label: String,
    icon: ImageVector,
    isActive: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    Surface(
        modifier = modifier
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) activeColor.copy(alpha = 0.22f) else colors.cardBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive) activeColor else colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isActive) activeColor else colors.textPrimary,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InlineLyricsPanel(
    lyricLines: List<LyricLine>,
    activeIndex: Int,
    largeMode: Boolean,
    emptyMessage: String,
    onSeekToMs: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    if (lyricLines.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.cardElevated.copy(alpha = 0.55f),
            modifier = modifier,
        ) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 22.dp),
            )
        }
        return
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.cardElevated.copy(alpha = if (largeMode) 0.72f else 0.45f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (largeMode) 180.dp else 90.dp, max = if (largeMode) 360.dp else 260.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (largeMode) 10.dp else 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            lyricLines.forEachIndexed { idx, line ->
                val isActive = idx == activeIndex
                val timeMs = line.timestampMs
                val isRtl = SyncedLyricsHelper.detectLineIsRtl(line.text)
                val baseFontSize = if (largeMode) {
                    if (isActive) 23.sp else 20.sp
                } else {
                    if (isActive) 18.sp else 16.sp
                }
                val baseLineHeight = if (largeMode) 34.sp else 26.sp

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isActive) colors.yellow.copy(alpha = 0.22f) else Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = timeMs != null) {
                            if (timeMs != null) onSeekToMs(timeMs)
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = if (largeMode) 6.dp else 4.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (timeMs != null) {
                            Text(
                                text = SyncedLyricsHelper.formatTimestampMmSs(timeMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) colors.yellow else colors.textSecondary.copy(alpha = 0.7f),
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = baseFontSize,
                                lineHeight = baseLineHeight,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                textDirection = if (isRtl) {
                                    androidx.compose.ui.text.style.TextDirection.Rtl
                                } else {
                                    androidx.compose.ui.text.style.TextDirection.Ltr
                                },
                            ),
                            color = if (isActive) colors.yellow else colors.textPrimary,
                            textAlign = when {
                                timeMs == null -> TextAlign.Center
                                isRtl -> TextAlign.Right
                                else -> TextAlign.Left
                            },
                            maxLines = Int.MAX_VALUE,
                            softWrap = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
