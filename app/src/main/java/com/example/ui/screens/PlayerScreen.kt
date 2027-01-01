package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.RepeatMode
import com.example.data.model.Song
import com.example.data.model.formatDuration
import com.example.data.model.toArabicDigits
import com.example.ui.PlayerUiState
import com.example.ui.components.DailyLimitReachedBanner
import com.example.ui.components.YouTubePlayerWebView
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.NavyDeep

@Composable
fun PlayerScreen(
    playerState: PlayerUiState,
    categoryName: String?,
    isFavorite: Boolean,
    isDailyLimitReached: Boolean,
    dailyLimitMinutes: Int,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Float) -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onSetFullscreen: (Boolean) -> Unit,
    onToggleFavorite: () -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    onSubmitReport: (Song, String, String) -> Unit,
    onYouTubeStateChanged: (Boolean, Float, Float) -> Unit,
    onYouTubeEnded: () -> Unit,
    onYouTubeError: (Int) -> Unit,
    onLifecyclePause: () -> Unit,
    onUnlockDailyLimit: () -> Unit,
    onPlayNextCard: (Song) -> Unit,
    onShareSong: (Song) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    bottomContentPadding: PaddingValues,
) {
    val colors = LocalAppColors.current
    val song = playerState.currentSong

    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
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
                text = "اختر أنشودة لبدء التشغيل",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textSecondary,
            )
        }
        return
    }

    val duration = playerState.durationSeconds.coerceAtLeast(1f)
    val displayedProgress = if (isDraggingSlider) sliderDragValue else playerState.currentSeconds.coerceIn(0f, duration)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.navyBackground)
            .verticalScroll(rememberScrollState())
            .padding(
                start = 18.dp,
                end = 18.dp,
                top = 10.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 18.dp,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header matching mockup ("المشغل")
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
                    contentDescription = "رجوع",
                    tint = colors.textPrimary,
                )
            }
            Text(
                text = "المشغل",
                style = MaterialTheme.typography.headlineMedium,
                color = if (colors.isDark) colors.yellow else NavyDeep,
            )
            IconButton(
                onClick = { onSetFullscreen(true) },
                modifier = Modifier.testTag("player_fullscreen_top_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fullscreen,
                    contentDescription = "ملء الشاشة",
                    tint = colors.textSecondary,
                )
            }
        }

        if (isDailyLimitReached) {
            DailyLimitReachedBanner(
                limitMinutes = dailyLimitMinutes,
                onUnlockExtraTime = onUnlockDailyLimit,
            )
        }

        // Official YouTube IFrame Player Container (16:9, visible & interactive, never hidden)
        if (!playerState.isFullscreen) {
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
                        shouldAutoPlay = playerState.isPlaying && !isDailyLimitReached,
                        playPauseCommandId = playerState.playPauseCommandId,
                        targetPlayingState = playerState.targetPlayingState,
                        seekCommandId = playerState.seekCommandId,
                        pendingSeekSeconds = playerState.pendingSeekSeconds,
                        onStateChanged = onYouTubeStateChanged,
                        onEnded = onYouTubeEnded,
                        onError = onYouTubeError,
                        onLifecyclePause = onLifecyclePause,
                        onExternalLinkRequested = onOpenExternalUrl,
                    )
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

        // Song Title & Music-Free Badge
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    append("بدون موسيقى")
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
                )
            }
        }

        // Progress Bar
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
                    text = toArabicDigits(formatDuration(displayedProgress.toInt())),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                Text(
                    text = toArabicDigits(formatDuration(duration.toInt())),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }

        // Primary Transport Controls (السابق - Play/Pause - التالي) matching mockup
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onPrevious)
                    .testTag("player_prev_btn"),
                shape = RoundedCornerShape(18.dp),
                color = colors.cardBackground,
            ) {
                Text(
                    text = "السابق",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                )
            }

            Spacer(modifier = Modifier.width(18.dp))

            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(CircleShape)
                    .background(colors.yellow)
                    .clickable(onClick = onTogglePlayPause)
                    .testTag("player_play_pause_btn"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (playerState.isPlaying) "إيقاف" else "تشغيل",
                    tint = NavyDeep,
                    modifier = Modifier.size(38.dp),
                )
            }

            Spacer(modifier = Modifier.width(18.dp))

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onNext)
                    .testTag("player_next_btn"),
                shape = RoundedCornerShape(18.dp),
                color = colors.cardBackground,
            ) {
                Text(
                    text = "التالي",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                )
            }
        }

        // Row 1 Action Pills: تكرار - المفضلة - مؤقت النوم
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val repeatLabel = when (playerState.repeatMode) {
                RepeatMode.OFF -> "تكرار"
                RepeatMode.ALL -> "تكرار الكل"
                RepeatMode.ONE -> "تكرار ١"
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
                label = if (isFavorite) "بالمفضلة" else "المفضلة",
                icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                isActive = isFavorite,
                activeColor = colors.pink,
                onClick = onToggleFavorite,
                modifier = Modifier
                    .weight(1f)
                    .testTag("player_fav_btn"),
            )
            val sleepLabel = playerState.sleepTimerRemainingSeconds?.let { rem ->
                toArabicDigits(formatDuration(rem))
            } ?: "مؤقت النوم"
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
        }

        // Row 2 Action Pills: عشوائي - ملء الشاشة - مشاركة - إبلاغ
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PlayerActionTile(
                label = "عشوائي",
                icon = Icons.Rounded.Shuffle,
                isActive = playerState.isShuffle,
                activeColor = colors.yellow,
                onClick = onToggleShuffle,
                modifier = Modifier
                    .weight(1f)
                    .testTag("player_shuffle_btn"),
            )
            PlayerActionTile(
                label = "ملء الشاشة",
                icon = Icons.Rounded.Fullscreen,
                isActive = false,
                activeColor = colors.turquoise,
                onClick = { onSetFullscreen(true) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("player_fullscreen_btn"),
            )
            PlayerActionTile(
                label = "مشاركة",
                icon = Icons.Rounded.Share,
                isActive = false,
                activeColor = colors.purple,
                onClick = { onShareSong(song) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("player_share_btn"),
            )
            PlayerActionTile(
                label = "إبلاغ",
                icon = Icons.Rounded.Flag,
                isActive = false,
                activeColor = colors.pink,
                onClick = { showReportDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("player_report_btn"),
            )
        }

        // Up Next Card matching mockup ("التالي: أصدقاء الفضاء")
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
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.pink),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "تشغيل التالي",
                                    tint = NavyDeep,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "التالي: ${upcoming.title}",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = toArabicDigits(upcoming.durationFormatted),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }

    // Fullscreen Overlay Dialog
    if (playerState.isFullscreen) {
        Dialog(
            onDismissRequest = { onSetFullscreen(false) },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .safeDrawingPadding(),
            ) {
                YouTubePlayerWebView(
                    videoId = song.youtubeId,
                    shouldAutoPlay = playerState.isPlaying && !isDailyLimitReached,
                    playPauseCommandId = playerState.playPauseCommandId,
                    targetPlayingState = playerState.targetPlayingState,
                    seekCommandId = playerState.seekCommandId,
                    pendingSeekSeconds = playerState.pendingSeekSeconds,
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
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                        .testTag("exit_fullscreen_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FullscreenExit,
                        contentDescription = "إغلاق ملء الشاشة",
                        tint = Color.White,
                    )
                }
            }
        }
    }

    // Sleep Timer Dialog
    if (showSleepTimerDialog) {
        val options = listOf(10, 20, 30, 45, 60)
        AlertDialog(
            onDismissRequest = { showSleepTimerDialog = false },
            containerColor = colors.cardBackground,
            title = { Text("مؤقت النوم", color = colors.yellow) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "يتوقف التشغيل تلقائياً بعد انتهاء المدة:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                    options.forEach { mins ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSetSleepTimer(mins)
                                    showSleepTimerDialog = false
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = colors.cardElevated,
                        ) {
                            Text(
                                text = "${toArabicDigits(mins.toString())} دقيقة",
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
                            Text("إلغاء المؤقت الحالي", color = colors.pink, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepTimerDialog = false }) {
                    Text("إغلاق", color = colors.textSecondary)
                }
            },
        )
    }

    // Report Song Dialog
    if (showReportDialog) {
        val reasons = listOf(
            "يحتوي على موسيقى أو إيقاع",
            "الرابط لا يعمل",
            "غير مناسب للأطفال",
            "خطأ في القسم أو الاسم",
        )
        var selectedReason by remember { mutableStateOf(reasons.first()) }
        var details by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = colors.cardBackground,
            title = { Text("الإبلاغ عن نشيد", color = colors.pink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    reasons.forEach { reason ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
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
                        label = { Text("ملاحظات إضافية (اختياري)") },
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
                    Text("إرسال البلاغ", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text("إلغاء", color = colors.textSecondary)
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
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) activeColor.copy(alpha = 0.22f) else colors.cardBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 6.dp),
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
