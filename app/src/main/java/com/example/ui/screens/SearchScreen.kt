package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.ui.components.SongListCard
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyDeep

@Composable
fun SearchScreen(
    categories: List<Category>,
    songs: List<Song>,
    favoriteIds: List<String>,
    listenLaterIds: List<String> = emptyList(),
    playlists: List<UserPlaylist>,
    playbackPositions: Map<String, Float>,
    playCounts: Map<String, Int> = emptyMap(),
    downloadedAudioIds: Set<String> = emptySet(),
    audioDownloadProgress: Map<String, Float> = emptyMap(),
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleListenLater: (String) -> Unit = {},
    onAddSongToPlaylist: (String, String) -> Unit,
    onCreatePlaylistWithSong: (String, String) -> Unit,
    onToggleDownloadAudio: (Song) -> Unit = {},
    bottomContentPadding: PaddingValues,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var sortOption by remember { mutableStateOf(SongSortOption.NEWEST) }
    var playlistTargetSong by remember { mutableStateOf<Song?>(null) }

    val categoryById = remember(categories) { categories.associateBy { it.id } }

    val filteredSongs = remember(query, selectedCategoryId, sortOption, songs, categoryById, playCounts) {
        val q = query.trim().lowercase()
        val matching = songs.filter { song ->
            val matchesCat = selectedCategoryId == null || song.categoryId == selectedCategoryId
            if (!matchesCat) return@filter false
            if (q.isEmpty()) return@filter true

            val catName = categoryById[song.categoryId]?.name.orEmpty().lowercase()
            song.title.lowercase().contains(q) ||
                catName.contains(q) ||
                song.keywordsList.any { it.lowercase().contains(q) }
        }
        when (sortOption) {
            SongSortOption.DEFAULT -> matching.sortedBy { it.sortOrder }
            SongSortOption.MOST_PLAYED -> matching.sortedByDescending { it.playCount + (playCounts[it.id] ?: 0) }
            SongSortOption.NEWEST -> matching.sortedByDescending { parseIsoTimestampMillis(it.createdAt) ?: 0L }
            SongSortOption.ALPHABETICAL -> matching.sortedBy { it.title }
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
                top = 12.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = strings.searchTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (colors.isDark) colors.yellow else NavyDeep,
                )
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            text = strings.searchPlaceholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.yellow)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.cardBackground,
                    unfocusedContainerColor = colors.cardBackground,
                    focusedBorderColor = colors.yellow,
                    unfocusedBorderColor = colors.divider,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input"),
            )
        }

        // Category Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedCategoryId == null,
                    onClick = { selectedCategoryId = null },
                    label = { Text(strings.allFilter, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.yellow,
                        selectedLabelColor = NavyDeep,
                        containerColor = colors.cardBackground,
                        labelColor = colors.textSecondary,
                    ),
                    border = null,
                )
                categories.forEach { cat ->
                    val selected = selectedCategoryId == cat.id
                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedCategoryId = if (selected) null else cat.id
                        },
                        label = {
                            Text(
                                text = cat.name,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.turquoise,
                            selectedLabelColor = NavyDeep,
                            containerColor = colors.cardBackground,
                            labelColor = colors.textSecondary,
                        ),
                        border = null,
                    )
                }
            }
        }

        // Sort Chips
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
                            selectedContainerColor = colors.purple,
                            selectedLabelColor = androidx.compose.ui.graphics.Color.White,
                            containerColor = colors.cardBackground,
                            labelColor = colors.textSecondary,
                        ),
                        border = null,
                        modifier = Modifier.testTag("search_sort_${option.name}"),
                    )
                }
            }
        }

        if (filteredSongs.isEmpty()) {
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
                            imageVector = Icons.Rounded.SearchOff,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = strings.noSearchResults,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textSecondary,
                        )
                    }
                }
            }
        } else {
            val palette = listOf(colors.turquoise, colors.purple, colors.pink, colors.yellow)
            itemsIndexed(filteredSongs, key = { _, item -> item.id }) { index, song ->
                SongListCard(
                    song = song,
                    badgeColor = palette[index % palette.size],
                    categoryName = categoryById[song.categoryId]?.name,
                    isFavorite = song.id in favoriteIds,
                    isInListenLater = song.id in listenLaterIds,
                    savedPositionSeconds = playbackPositions[song.id] ?: 0f,
                    isDownloaded = song.id in downloadedAudioIds,
                    downloadProgress = audioDownloadProgress[song.id],
                    onPlay = { onPlaySong(song, filteredSongs) },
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
