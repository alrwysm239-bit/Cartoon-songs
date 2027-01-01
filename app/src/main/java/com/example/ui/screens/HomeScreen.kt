package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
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
import com.example.data.model.Category
import com.example.data.model.Song
import com.example.data.model.UserPlaylist
import com.example.ui.CatalogUiState
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.DailyLimitReachedBanner
import com.example.ui.components.OfflineAndErrorBanner
import com.example.ui.components.SongListCard
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.NavyDeep

@Composable
fun HomeScreen(
    catalog: CatalogUiState,
    recentIds: List<String>,
    playCounts: Map<String, Int>,
    favoriteIds: List<String>,
    playlists: List<UserPlaylist>,
    isDailyLimitReached: Boolean,
    dailyLimitMinutes: Int,
    onRetry: () -> Unit,
    onCategoryClick: (Category) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddSongToPlaylist: (String, String) -> Unit,
    onCreatePlaylistWithSong: (String, String) -> Unit,
    onUnlockDailyLimit: () -> Unit,
    bottomContentPadding: PaddingValues,
) {
    val colors = LocalAppColors.current
    var playlistTargetSong by remember { mutableStateOf<Song?>(null) }

    val badgePalette = remember(colors) {
        listOf(colors.turquoise, colors.purple, colors.pink, colors.yellow)
    }

    val categoryById = remember(catalog.categories) {
        catalog.categories.associateBy { it.id }
    }

    val recentSongs = remember(recentIds, catalog.publishedSongs) {
        val map = catalog.publishedSongs.associateBy { it.id }
        recentIds.mapNotNull { map[it] }.take(5)
    }

    val mostPlayedSongs = remember(catalog.publishedSongs, playCounts) {
        catalog.publishedSongs.sortedByDescending { playCounts[it.id] ?: 0 }.take(5)
    }

    val newestSongs = remember(catalog.publishedSongs) {
        catalog.publishedSongs.reversed().take(5)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.navyBackground),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = bottomContentPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "أناشيد الكرتون",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (colors.isDark) colors.yellow else NavyDeep,
                    )
                    Text(
                        text = "بدون موسيقى • محتوى آمن للأطفال",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.turquoise,
                        fontWeight = FontWeight.Bold,
                    )
                }
                IconButton(
                    onClick = onRetry,
                    modifier = Modifier.testTag("home_refresh_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "تحديث القائمة",
                        tint = colors.textSecondary,
                    )
                }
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

        // Daily limit alert if reached
        if (isDailyLimitReached) {
            item {
                DailyLimitReachedBanner(
                    limitMinutes = dailyLimitMinutes,
                    onUnlockExtraTime = onUnlockDailyLimit,
                )
            }
        }

        // Loading State
        if (catalog.isLoading && catalog.publishedSongs.isEmpty()) {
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
                            text = "جاري تحميل الأناشيد...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        }

        // Hero Card: نشيد اليوم
        catalog.songOfDay?.let { hero ->
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .clickable { onPlaySong(hero, catalog.publishedSongs) }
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
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.22f),
                            ) {
                                Text(
                                    text = "نشيد اليوم",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = hero.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${categoryById[hero.categoryId]?.name ?: "أناشيد"} • بدون موسيقى",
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
                                contentDescription = "تشغيل نشيد اليوم",
                                tint = NavyDeep,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    }
                }
            }
        }

        // Categories 2x2 Grid matching mockup
        if (catalog.categories.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val rows = catalog.categories.chunked(2)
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
                                        .height(92.dp)
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable { onCategoryClick(category) }
                                        .testTag("category_card_${category.id}"),
                                    shape = RoundedCornerShape(22.dp),
                                    color = cardColor,
                                    shadowElevation = 4.dp,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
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
                            if (rowCats.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // استمع مؤخراً
        if (recentSongs.isNotEmpty()) {
            item {
                Text(
                    text = "استمع مؤخراً",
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
                    onPlay = { onPlaySong(song, recentSongs) },
                    onToggleFavorite = { onToggleFavorite(song.id) },
                    onAddToPlaylist = { playlistTargetSong = song },
                )
            }
        }

        // الأكثر تشغيلاً
        if (mostPlayedSongs.isNotEmpty()) {
            item {
                Text(
                    text = "الأكثر تشغيلاً",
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
                    onPlay = { onPlaySong(song, mostPlayedSongs) },
                    onToggleFavorite = { onToggleFavorite(song.id) },
                    onAddToPlaylist = { playlistTargetSong = song },
                )
            }
        }

        // الجديد
        if (newestSongs.isNotEmpty()) {
            item {
                Text(
                    text = "الجديد",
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
                    onPlay = { onPlaySong(song, newestSongs) },
                    onToggleFavorite = { onToggleFavorite(song.id) },
                    onAddToPlaylist = { playlistTargetSong = song },
                )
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
}
