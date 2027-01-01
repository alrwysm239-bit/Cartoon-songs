package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppAnnouncement
import com.example.data.model.AppLanguage
import com.example.data.model.Category
import com.example.data.model.KidProfile
import com.example.data.model.QuizProgress
import com.example.data.model.Song
import com.example.data.model.SongSortOption
import com.example.data.model.UserPlaylist
import com.example.data.model.formatDuration
import com.example.data.model.parseIsoTimestampMillis
import com.example.ui.CatalogUiState
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.AnnouncementBanner
import com.example.ui.components.BedtimeReachedBanner
import com.example.ui.components.DailyLimitReachedBanner
import com.example.ui.components.KidAvatarImage
import com.example.ui.components.KidProfileDialog
import com.example.ui.components.OfflineAndErrorBanner
import com.example.ui.components.OfflineAudioControlCard
import com.example.ui.components.SongListCard
import com.example.ui.components.SuggestNasheedDialog
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.formatLocalizedDigits

@Composable
fun HomeScreen(
    catalog: CatalogUiState,
    visibleCategories: List<Category>,
    visibleSongs: List<Song>,
    recentIds: List<String>,
    playCounts: Map<String, Int>,
    playbackPositions: Map<String, Float>,
    lastPlayedSongId: String?,
    favoriteIds: List<String>,
    listenLaterIds: List<String> = emptyList(),
    playlists: List<UserPlaylist>,
    kidProfile: KidProfile,
    quizProgress: QuizProgress,
    activeAnnouncement: AppAnnouncement?,
    isDailyLimitReached: Boolean,
    dailyLimitMinutes: Int,
    isBedtimeActive: Boolean,
    downloadedAudioIds: Set<String> = emptySet(),
    audioDownloadProgress: Map<String, Float> = emptyMap(),
    offlineStorageBytes: Long = 0L,
    isDownloadingAll: Boolean = false,
    downloadAllCompleted: Int = 0,
    downloadAllTotal: Int = 0,
    onRetry: () -> Unit,
    onCategoryClick: (Category) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleListenLater: (String) -> Unit = {},
    onAddSongToPlaylist: (String, String) -> Unit,
    onCreatePlaylistWithSong: (String, String) -> Unit,
    onToggleDownloadAudio: (Song) -> Unit = {},
    onDownloadAllAudio: (List<Song>) -> Unit = {},
    onDeleteAllDownloads: () -> Unit = {},
    onUnlockDailyLimit: () -> Unit,
    onUnlockBedtime: () -> Unit,
    onSaveKidProfile: (String, String) -> Unit,
    onOpenQuiz: () -> Unit,
    onSubmitSuggestion: (String, String) -> Unit = { _, _ -> },
    onDismissAnnouncement: (String) -> Unit,
    onOpenSettings: () -> Unit = {},
    bottomContentPadding: PaddingValues,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    var playlistTargetSong by remember { mutableStateOf<Song?>(null) }
    var showKidProfileDialog by remember { mutableStateOf(false) }
    var showSuggestDialog by remember { mutableStateOf(false) }
    var homeSortOption by remember { mutableStateOf(SongSortOption.NEWEST) }

    val badgePalette = remember(colors) {
        listOf(colors.turquoise, colors.purple, colors.pink, colors.yellow)
    }

    val categoryById = remember(visibleCategories) {
        visibleCategories.associateBy { it.id }
    }

    val heroSong = remember(visibleSongs) {
        visibleSongs.firstOrNull { it.featured } ?: visibleSongs.firstOrNull()
    }

    val resumeSong = remember(lastPlayedSongId, visibleSongs, playbackPositions) {
        val song = lastPlayedSongId?.let { id -> visibleSongs.firstOrNull { it.id == id } }
        val pos = song?.let { playbackPositions[it.id] } ?: 0f
        if (song != null && pos >= 3f) song to pos else null
    }

    val recentSongs = remember(recentIds, visibleSongs) {
        val map = visibleSongs.associateBy { it.id }
        recentIds.mapNotNull { map[it] }.take(5)
    }

    val mostPlayedSongs = remember(visibleSongs, playCounts) {
        visibleSongs.sortedByDescending { it.playCount + (playCounts[it.id] ?: 0) }.take(5)
    }

    val newestSongs = remember(visibleSongs) {
        visibleSongs.sortedByDescending { parseIsoTimestampMillis(it.createdAt) ?: 0L }.take(5)
    }

    val audioWithLyricsSongs = remember(visibleSongs) {
        visibleSongs
            .filter { it.isAudioFile }
            .sortedByDescending {
                !it.lyrics.isNullOrBlank() || !it.syncedLyrics.isNullOrBlank()
            }
    }

    val browseSortedSongs = remember(visibleSongs, homeSortOption, playCounts) {
        when (homeSortOption) {
            SongSortOption.DEFAULT -> visibleSongs.sortedBy { it.sortOrder }
            SongSortOption.NEWEST -> visibleSongs.sortedByDescending { parseIsoTimestampMillis(it.createdAt) ?: 0L }
            SongSortOption.MOST_PLAYED -> visibleSongs.sortedByDescending { it.playCount + (playCounts[it.id] ?: 0) }
            SongSortOption.ALPHABETICAL -> visibleSongs.sortedBy { it.title }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.navyBackground),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isTablet = maxWidth >= 600.dp
        val categoryColumns = if (isTablet && visibleCategories.size >= 4) 4 else 2

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 960.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 12.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header + Kid Profile Pill
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                    ) {
                        Text(
                            text = strings.appTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (colors.isDark) colors.yellow else NavyDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = strings.appSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.turquoise,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.cardBackground,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .widthIn(max = 152.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { showKidProfileDialog = true }
                                .testTag("kid_profile_chip"),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                KidAvatarImage(avatarId = kidProfile.avatarId, size = 34.dp)
                                Column {
                                    Text(
                                        text = kidProfile.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${formatLocalizedDigits(quizProgress.totalPoints.toString(), strings.language)} ★",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.yellow,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onRetry,
                            modifier = Modifier.testTag("home_refresh_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = colors.textSecondary,
                            )
                        }

                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_settings_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = strings.navSettings,
                                tint = if (colors.isDark) colors.yellow else NavyDeep,
                            )
                        }
                    }
                }
            }

            // In-App Expiring Announcement Banner
            if (activeAnnouncement != null) {
                item {
                    AnnouncementBanner(
                        announcement = activeAnnouncement,
                        onDismiss = { onDismissAnnouncement(activeAnnouncement.id) },
                    )
                }
            }

            // Offline / Error Banner
            item {
                OfflineAndErrorBanner(
                    isOffline = catalog.isOffline,
                    errorMessage = catalog.errorMessage,
                    onRetry = onRetry,
                )
            }

            // Daily limit or Bedtime alerts
            if (isDailyLimitReached) {
                item {
                    DailyLimitReachedBanner(
                        limitMinutes = dailyLimitMinutes,
                        onUnlockExtraTime = onUnlockDailyLimit,
                    )
                }
            }
            if (isBedtimeActive) {
                item {
                    BedtimeReachedBanner(onUnlockBedtime = onUnlockBedtime)
                }
            }

            // Loading State
            if (catalog.isLoading && visibleSongs.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(color = colors.yellow)
                            Text(
                                text = "...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }

            // Hero Card: نشيد اليوم
            heroSong?.let { hero ->
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .clickable { onPlaySong(hero, visibleSongs) }
                            .testTag("hero_song_of_day_card"),
                        shape = RoundedCornerShape(26.dp),
                        color = colors.pink,
                        shadowElevation = 6.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White.copy(alpha = 0.22f),
                                    ) {
                                        Text(
                                            text = strings.songOfDay,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                    if (hero.isNewWithinDays(7)) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = colors.yellow,
                                        ) {
                                            Text(
                                                text = strings.newBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NavyDeep,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = hero.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${categoryById[hero.categoryId]?.name ?: strings.appTitle} • ${strings.noMusic}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .background(colors.yellow),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = strings.songOfDay,
                                    tint = NavyDeep,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Resume From Last Position Card
            resumeSong?.let { (lastSong, posSec) ->
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onPlaySong(lastSong, visibleSongs) }
                            .testTag("home_resume_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.cardElevated,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = colors.yellow,
                                modifier = Modifier.size(26.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${strings.resumeLabel} ${formatLocalizedDigits(formatDuration(posSec.toInt()), strings.language)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.yellow,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = lastSong.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = colors.turquoise,
                            )
                        }
                    }
                }
            }

            // Categories Grid (2 columns on phones, up to 4 on tablets)
            if (visibleCategories.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val rows = visibleCategories.chunked(categoryColumns)
                        rows.forEach { rowCats ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                rowCats.forEach { category ->
                                    val cardColor = parseHexColor(category.resolvedColorHex, colors.turquoise)
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 92.dp)
                                            .clip(RoundedCornerShape(22.dp))
                                            .clickable { onCategoryClick(category) }
                                            .testTag("category_card_${category.id}"),
                                        shape = RoundedCornerShape(22.dp),
                                        color = cardColor,
                                        shadowElevation = 4.dp,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 92.dp)
                                                .padding(12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = category.name,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = NavyDeep,
                                                textAlign = TextAlign.Center,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                repeat(categoryColumns - rowCats.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            } else if (!catalog.isLoading) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.cardBackground,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = if (strings.language == AppLanguage.AR) {
                                    "لا توجد أقسام حالياً"
                                } else {
                                    "No categories yet"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = if (strings.language == AppLanguage.AR) {
                                    "تُقرأ الأقسام مباشرة من جدول categories في Supabase. يمكنك تحديث الصفحة أو إضافتها من لوحة التحكم."
                                } else {
                                    "Categories load directly from Supabase. Refresh or add them in the Admin dashboard."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = onRetry,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.turquoise,
                                    contentColor = NavyDeep,
                                ),
                                modifier = Modifier.testTag("home_retry_categories_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (strings.language == AppLanguage.AR) "تحديث" else "Refresh",
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            // Guess the Nasheed Quiz CTA
            if (visibleSongs.size >= 2) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenQuiz)
                            .testTag("home_quiz_card"),
                        shape = RoundedCornerShape(22.dp),
                        color = colors.purple,
                        shadowElevation = 4.dp,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(colors.yellow),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = NavyDeep,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                            ) {
                                Text(
                                    text = strings.quizCardTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                                Text(
                                    text = strings.quizCardSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.yellow,
                            ) {
                                Text(
                                    text = strings.quizPlayNow,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyDeep,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Suggest a Nasheed Action Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showSuggestDialog = true }
                        .testTag("home_suggest_nasheed_btn"),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.cardBackground,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(colors.yellow.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = colors.yellow,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.suggestNasheedTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = strings.suggestNasheedSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }

            // قسم: أناشيد صوتية مع الكلمات (تعمل بالخلفية وعند قفل الشاشة عبر Media3)
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.purple.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_audio_lyrics_section_header"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.purple),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = if (strings.language == AppLanguage.AR) {
                                    "أناشيد صوتية مع الكلمات"
                                } else {
                                    "Audio Nasheeds with Lyrics"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = if (strings.language == AppLanguage.AR) {
                                    "تعمل بالخلفية وعند قفل الشاشة مع كلمات كبيرة متزامنة"
                                } else {
                                    "Background & lock-screen playback with large synced lyrics"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.turquoise,
                            )
                        }
                        if (audioWithLyricsSongs.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.purple,
                            ) {
                                Text(
                                    text = formatLocalizedDigits(audioWithLyricsSongs.size.toString(), strings.language),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
            if (audioWithLyricsSongs.isNotEmpty()) {
                item(key = "home_offline_control_card") {
                    OfflineAudioControlCard(
                        audioSongs = audioWithLyricsSongs,
                        downloadedAudioIds = downloadedAudioIds,
                        offlineStorageBytes = offlineStorageBytes,
                        isDownloadingAll = isDownloadingAll,
                        downloadAllCompleted = downloadAllCompleted,
                        downloadAllTotal = downloadAllTotal,
                        onDownloadAll = onDownloadAllAudio,
                        onDeleteAllDownloads = onDeleteAllDownloads,
                    )
                }
                itemsIndexed(
                    audioWithLyricsSongs,
                    key = { _, item -> "audio_lyrics_${item.id}" },
                ) { index, song ->
                    SongListCard(
                        song = song,
                        badgeColor = if (index % 2 == 0) colors.purple else colors.turquoise,
                        categoryName = buildString {
                            val hasLyrics = !song.lyrics.isNullOrBlank() || !song.syncedLyrics.isNullOrBlank()
                            if (hasLyrics) {
                                append(if (strings.language == AppLanguage.AR) "مع كلمات" else "Lyrics")
                            }
                            val catName = categoryById[song.categoryId]?.name
                            if (!catName.isNullOrBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append(catName)
                            }
                        }.ifBlank { null },
                        isFavorite = song.id in favoriteIds,
                        isInListenLater = song.id in listenLaterIds,
                        savedPositionSeconds = playbackPositions[song.id] ?: 0f,
                        isDownloaded = song.id in downloadedAudioIds,
                        downloadProgress = audioDownloadProgress[song.id],
                        onPlay = { onPlaySong(song, audioWithLyricsSongs) },
                        onToggleFavorite = { onToggleFavorite(song.id) },
                        onToggleListenLater = { onToggleListenLater(song.id) },
                        onAddToPlaylist = { playlistTargetSong = song },
                        onToggleDownload = { onToggleDownloadAudio(song) },
                    )
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.cardBackground,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = colors.purple,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = if (strings.language == AppLanguage.AR) {
                                    "لا توجد أناشيد صوتية منشورة بعد — يمكنك رفع ملف MP3 أو عدة ملفات مع الغلاف والكلمات من لوحة التحكم."
                                } else {
                                    "No published audio nasheeds yet. Upload MP3 files with cover art and lyrics from the Admin panel."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // استمع مؤخراً
            if (recentSongs.isNotEmpty()) {
                item {
                    Text(
                        text = strings.recentlyPlayed,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                }
                itemsIndexed(recentSongs, key = { _, item -> "recent_${item.id}" }) { index, song ->
                    SongListCard(
                        song = song,
                        badgeColor = badgePalette[index % badgePalette.size],
                        categoryName = categoryById[song.categoryId]?.name,
                        isFavorite = song.id in favoriteIds,
                        isInListenLater = song.id in listenLaterIds,
                        savedPositionSeconds = playbackPositions[song.id] ?: 0f,
                        isDownloaded = song.id in downloadedAudioIds,
                        downloadProgress = audioDownloadProgress[song.id],
                        onPlay = { onPlaySong(song, recentSongs) },
                        onToggleFavorite = { onToggleFavorite(song.id) },
                        onToggleListenLater = { onToggleListenLater(song.id) },
                        onAddToPlaylist = { playlistTargetSong = song },
                        onToggleDownload = if (song.isAudioFile) {
                            { onToggleDownloadAudio(song) }
                        } else {
                            null
                        },
                    )
                }
            }

            // الأكثر تشغيلاً
            if (mostPlayedSongs.isNotEmpty()) {
                item {
                    Text(
                        text = strings.mostPlayed,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                itemsIndexed(mostPlayedSongs, key = { _, item -> "popular_${item.id}" }) { index, song ->
                    SongListCard(
                        song = song,
                        badgeColor = badgePalette[(index + 2) % badgePalette.size],
                        categoryName = categoryById[song.categoryId]?.name,
                        isFavorite = song.id in favoriteIds,
                        isInListenLater = song.id in listenLaterIds,
                        savedPositionSeconds = playbackPositions[song.id] ?: 0f,
                        isDownloaded = song.id in downloadedAudioIds,
                        downloadProgress = audioDownloadProgress[song.id],
                        onPlay = { onPlaySong(song, mostPlayedSongs) },
                        onToggleFavorite = { onToggleFavorite(song.id) },
                        onToggleListenLater = { onToggleListenLater(song.id) },
                        onAddToPlaylist = { playlistTargetSong = song },
                        onToggleDownload = if (song.isAudioFile) {
                            { onToggleDownloadAudio(song) }
                        } else {
                            null
                        },
                    )
                }
            }

            // الجديد
            if (newestSongs.isNotEmpty()) {
                item {
                    Text(
                        text = strings.newest,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                itemsIndexed(newestSongs, key = { _, item -> "new_${item.id}" }) { index, song ->
                    SongListCard(
                        song = song,
                        badgeColor = badgePalette[(index + 1) % badgePalette.size],
                        categoryName = categoryById[song.categoryId]?.name,
                        isFavorite = song.id in favoriteIds,
                        isInListenLater = song.id in listenLaterIds,
                        savedPositionSeconds = playbackPositions[song.id] ?: 0f,
                        isDownloaded = song.id in downloadedAudioIds,
                        downloadProgress = audioDownloadProgress[song.id],
                        onPlay = { onPlaySong(song, newestSongs) },
                        onToggleFavorite = { onToggleFavorite(song.id) },
                        onToggleListenLater = { onToggleListenLater(song.id) },
                        onAddToPlaylist = { playlistTargetSong = song },
                        onToggleDownload = if (song.isAudioFile) {
                            { onToggleDownloadAudio(song) }
                        } else {
                            null
                        },
                    )
                }
            }

            // كل الأناشيد مع الترتيب (الأحدث / الأكثر تشغيلاً / الاسم)
            if (browseSortedSongs.isNotEmpty()) {
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        Text(
                            text = if (strings.language == AppLanguage.AR) "جميع الأناشيد" else "All Nasheeds",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                SongSortOption.NEWEST,
                                SongSortOption.MOST_PLAYED,
                                SongSortOption.ALPHABETICAL,
                                SongSortOption.DEFAULT,
                            ).forEach { option ->
                                val selected = homeSortOption == option
                                FilterChip(
                                    selected = selected,
                                    onClick = { homeSortOption = option },
                                    label = {
                                        Text(
                                            text = if (strings.language == AppLanguage.AR) option.labelAr else option.labelEn,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.yellow,
                                        selectedLabelColor = NavyDeep,
                                        containerColor = colors.cardBackground,
                                        labelColor = colors.textSecondary,
                                    ),
                                    border = null,
                                    modifier = Modifier.testTag("home_sort_${option.name}"),
                                )
                            }
                        }
                    }
                }
                itemsIndexed(browseSortedSongs, key = { _, item -> "all_${item.id}" }) { index, song ->
                    SongListCard(
                        song = song,
                        badgeColor = badgePalette[(index + 3) % badgePalette.size],
                        categoryName = categoryById[song.categoryId]?.name,
                        isFavorite = song.id in favoriteIds,
                        isInListenLater = song.id in listenLaterIds,
                        savedPositionSeconds = playbackPositions[song.id] ?: 0f,
                        isDownloaded = song.id in downloadedAudioIds,
                        downloadProgress = audioDownloadProgress[song.id],
                        onPlay = { onPlaySong(song, browseSortedSongs) },
                        onToggleFavorite = { onToggleFavorite(song.id) },
                        onToggleListenLater = { onToggleListenLater(song.id) },
                        onAddToPlaylist = { playlistTargetSong = song },
                        onToggleDownload = if (song.isAudioFile) {
                            { onToggleDownloadAudio(song) }
                        } else {
                            null
                        },
                    )
                }
            }
        }
    }

    playlistTargetSong?.let { target ->
        AddToPlaylistDialog(
            song = target,
            playlists = playlists,
            onDismiss = { playlistTargetSong = null },
            onSelectPlaylist = { plId -> onAddSongToPlaylist(plId, target.id) },
            onCreateAndAdd = { name -> onCreatePlaylistWithSong(name, target.id) },
        )
    }

    if (showKidProfileDialog) {
        KidProfileDialog(
            initialProfile = kidProfile,
            onDismiss = { showKidProfileDialog = false },
            onSave = { name, avatarId ->
                onSaveKidProfile(name, avatarId)
                showKidProfileDialog = false
            },
        )
    }

    if (showSuggestDialog) {
        SuggestNasheedDialog(
            onDismiss = { showSuggestDialog = false },
            onSubmit = onSubmitSuggestion,
        )
    }
}
