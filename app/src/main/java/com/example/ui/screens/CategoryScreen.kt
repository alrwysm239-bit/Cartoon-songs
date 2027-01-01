package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.Category
import com.example.data.model.Song
import com.example.data.model.SongSortOption
import com.example.data.model.UserPlaylist
import com.example.data.model.parseIsoTimestampMillis
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.OfflineAudioControlCard
import com.example.ui.components.SongListCard
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.formatLocalizedDigits

@Composable
fun CategoryScreen(
    category: Category,
    songs: List<Song>,
    playCounts: Map<String, Int>,
    playbackPositions: Map<String, Float>,
    favoriteIds: List<String>,
    listenLaterIds: List<String> = emptyList(),
    playlists: List<UserPlaylist>,
    downloadedAudioIds: Set<String> = emptySet(),
    audioDownloadProgress: Map<String, Float> = emptyMap(),
    offlineStorageBytes: Long = 0L,
    isDownloadingAll: Boolean = false,
    downloadAllCompleted: Int = 0,
    downloadAllTotal: Int = 0,
    onBack: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onPlayAll: (List<Song>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleListenLater: (String) -> Unit = {},
    onAddSongToPlaylist: (String, String) -> Unit,
    onCreatePlaylistWithSong: (String, String) -> Unit,
    onToggleDownloadAudio: (Song) -> Unit = {},
    onDownloadAllAudio: (List<Song>) -> Unit = {},
    onDeleteAllDownloads: () -> Unit = {},
    bottomContentPadding: PaddingValues,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    val categoryColor = parseHexColor(category.resolvedColorHex, colors.turquoise)
    var sortOption by remember { mutableStateOf(SongSortOption.DEFAULT) }
    var playlistTargetSong by remember { mutableStateOf<Song?>(null) }

    val sortedSongs = remember(songs, sortOption, playCounts) {
        when (sortOption) {
            SongSortOption.DEFAULT -> songs.sortedBy { it.sortOrder }
            SongSortOption.MOST_PLAYED -> songs.sortedByDescending { it.playCount + (playCounts[it.id] ?: 0) }
            SongSortOption.NEWEST -> songs.sortedByDescending { parseIsoTimestampMillis(it.createdAt) ?: 0L }
            SongSortOption.ALPHABETICAL -> songs.sortedBy { it.title }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.navyBackground),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 10.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("category_back_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.back,
                            tint = colors.textPrimary,
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (colors.isDark) colors.yellow else NavyDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Category Banner with Play All
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = categoryColor,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                        ) {
                            Text(
                                text = category.name,
                                style = MaterialTheme.typography.headlineSmall,
                                color = NavyDeep,
                            )
                            Text(
                                text = if (strings.language == AppLanguage.AR) {
                                    "${formatLocalizedDigits(sortedSongs.size.toString(), strings.language)} أنشودة بدون موسيقى"
                                } else {
                                    "${sortedSongs.size} music-free nasheeds"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = NavyDeep.copy(alpha = 0.85f),
                            )
                        }

                        Button(
                            onClick = { if (sortedSongs.isNotEmpty()) onPlayAll(sortedSongs) },
                            enabled = sortedSongs.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NavyDeep,
                                contentColor = colors.yellow,
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("category_play_all_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.playAll,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Sort Options
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SongSortOption.entries.forEach { option ->
                        val selected = sortOption == option
                        FilterChip(
                            selected = selected,
                            onClick = { sortOption = option },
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
                            modifier = Modifier.testTag("sort_chip_${option.name}"),
                        )
                    }
                }
            }

            val downloadableAudio = songs.filter { it.isAudioFile }
            if (downloadableAudio.isNotEmpty() || category.name.contains("بدون إنترنت")) {
                item(key = "category_offline_control_card") {
                    OfflineAudioControlCard(
                        audioSongs = downloadableAudio,
                        downloadedAudioIds = downloadedAudioIds,
                        offlineStorageBytes = offlineStorageBytes,
                        isDownloadingAll = isDownloadingAll,
                        downloadAllCompleted = downloadAllCompleted,
                        downloadAllTotal = downloadAllTotal,
                        onDownloadAll = onDownloadAllAudio,
                        onDeleteAllDownloads = onDeleteAllDownloads,
                    )
                }
            }

            if (sortedSongs.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicOff,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(48.dp),
                            )
                            Text(
                                text = if (strings.language == AppLanguage.AR) {
                                    "لا توجد أناشيد منشورة في هذا القسم حالياً"
                                } else {
                                    "No published nasheeds in this category yet"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(sortedSongs, key = { _, item -> item.id }) { index, song ->
                    val palette = listOf(colors.turquoise, colors.purple, colors.pink, colors.yellow)
                    SongListCard(
                        song = song,
                        badgeColor = palette[index % palette.size],
                        categoryName = category.name,
                        isFavorite = song.id in favoriteIds,
                        isInListenLater = song.id in listenLaterIds,
                        savedPositionSeconds = playbackPositions[song.id] ?: 0f,
                        isDownloaded = song.id in downloadedAudioIds,
                        downloadProgress = audioDownloadProgress[song.id],
                        onPlay = { onPlaySong(song, sortedSongs) },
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
}
