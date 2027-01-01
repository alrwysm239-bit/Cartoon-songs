package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WatchLater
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppLanguage
import com.example.data.model.Category
import com.example.data.model.Song
import com.example.data.model.UserPlaylist
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.SongListCard
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.formatLocalizedDigits

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FavoritesScreen(
    categories: List<Category>,
    allSongs: List<Song>,
    favoriteIds: List<String>,
    listenLaterIds: List<String> = emptyList(),
    playlists: List<UserPlaylist>,
    playbackPositions: Map<String, Float>,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleListenLater: (String) -> Unit = {},
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onMovePlaylist: (String, Int) -> Unit,
    onMoveSongInPlaylist: (String, String, Int) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onAddSongToPlaylist: (String, String) -> Unit,
    onRemoveSongFromPlaylist: (String, String) -> Unit,
    onCreatePlaylistWithSong: (String, String) -> Unit,
    bottomContentPadding: PaddingValues,
    downloadedAudioIds: Set<String> = emptySet(),
    audioDownloadProgress: Map<String, Float> = emptyMap(),
    onToggleDownloadAudio: (Song) -> Unit = {},
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Favorites, 1 = Listen Later, 2 = Playlists
    var showNewPlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var renamingPlaylist by remember { mutableStateOf<UserPlaylist?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var expandedPlaylistId by remember { mutableStateOf<String?>(null) }
    var playlistTargetSong by remember { mutableStateOf<Song?>(null) }

    val songMap = remember(allSongs) { allSongs.associateBy { it.id } }
    val categoryById = remember(categories) { categories.associateBy { it.id } }
    val favoriteSongs = remember(favoriteIds, songMap) {
        favoriteIds.mapNotNull { songMap[it] }
    }
    val listenLaterSongs = remember(listenLaterIds, songMap) {
        listenLaterIds.mapNotNull { songMap[it] }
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
                    text = strings.favoritesAndPlaylists,
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (colors.isDark) colors.yellow else NavyDeep,
                )
            }

            // Segmented Tabs
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.cardBackground,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val favLabel = "${strings.favoritesTab} (${formatLocalizedDigits(favoriteSongs.size.toString(), strings.language)})"
                        val laterLabel = "${strings.listenLaterTab} (${formatLocalizedDigits(listenLaterSongs.size.toString(), strings.language)})"
                        val plLabel = "${strings.playlistsTab} (${formatLocalizedDigits(playlists.size.toString(), strings.language)})"
                        listOf(favLabel, laterLabel, plLabel).forEachIndexed { idx, label ->
                            val active = selectedTab == idx
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedTab = idx }
                                    .testTag("fav_tab_$idx"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) colors.yellow else Color.Transparent,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) NavyDeep else colors.textSecondary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

        if (selectedTab == 0) {
            if (favoriteSongs.isEmpty()) {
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
                                imageVector = Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = colors.pink,
                                modifier = Modifier.size(48.dp),
                            )
                            Text(
                                text = if (strings.language == AppLanguage.AR) "لم تضف أي أناشيد للمفضلة بعد" else "No favorites added yet",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            } else {
                val palette = listOf(colors.pink, colors.turquoise, colors.purple, colors.yellow)
                itemsIndexed(favoriteSongs, key = { _, item -> "fav_${item.id}" }) { index, song ->
                    SongListCard(
                        song = song,
                        badgeColor = palette[index % palette.size],
                        categoryName = categoryById[song.categoryId]?.name,
                        isFavorite = true,
                        isInListenLater = song.id in listenLaterIds,
                        savedPositionSeconds = playbackPositions[song.id] ?: 0f,
                        isDownloaded = song.id in downloadedAudioIds,
                        downloadProgress = audioDownloadProgress[song.id],
                        onPlay = { onPlaySong(song, favoriteSongs) },
                        onToggleFavorite = { onToggleFavorite(song.id) },
                        onToggleListenLater = { onToggleListenLater(song.id) },
                        onAddToPlaylist = { playlistTargetSong = song },
                        onToggleDownload = { onToggleDownloadAudio(song) },
                    )
                }
            }
        } else if (selectedTab == 1) {
            if (listenLaterSongs.isEmpty()) {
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
                                imageVector = Icons.Rounded.WatchLater,
                                contentDescription = null,
                                tint = colors.yellow,
                                modifier = Modifier.size(48.dp),
                            )
                            Text(
                                text = strings.listenLaterEmpty,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                item {
                    Button(
                        onClick = { onPlaySong(listenLaterSongs.first(), listenLaterSongs) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.yellow,
                            contentColor = NavyDeep,
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("listen_later_play_all_btn"),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.playAll, fontWeight = FontWeight.Bold)
                    }
                }
                val palette = listOf(colors.yellow, colors.turquoise, colors.purple, colors.pink)
                itemsIndexed(listenLaterSongs, key = { _, item -> "later_${item.id}" }) { index, song ->
                    SongListCard(
                        song = song,
                        badgeColor = palette[index % palette.size],
                        categoryName = categoryById[song.categoryId]?.name,
                        isFavorite = song.id in favoriteIds,
                        isInListenLater = true,
                        savedPositionSeconds = playbackPositions[song.id] ?: 0f,
                        isDownloaded = song.id in downloadedAudioIds,
                        downloadProgress = audioDownloadProgress[song.id],
                        onPlay = { onPlaySong(song, listenLaterSongs) },
                        onToggleFavorite = { onToggleFavorite(song.id) },
                        onToggleListenLater = { onToggleListenLater(song.id) },
                        onAddToPlaylist = { playlistTargetSong = song },
                        onToggleDownload = { onToggleDownloadAudio(song) },
                    )
                }
            }
        } else {
            item {
                Button(
                    onClick = { showNewPlaylistDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.yellow,
                        contentColor = NavyDeep,
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("create_playlist_btn"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.createPlaylist, fontWeight = FontWeight.Bold)
                }
            }

            if (playlists.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                contentDescription = null,
                                tint = colors.purple,
                                modifier = Modifier.size(48.dp),
                            )
                            Text(
                                text = if (strings.language == AppLanguage.AR) {
                                    "أنشئ قوائم تشغيل خاصة بأطفالك وتحفظ في الجهاز"
                                } else {
                                    "Create kid playlists saved locally on device"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                playlists.forEachIndexed { plIdx, playlist ->
                    val plSongs = playlist.songIds.mapNotNull { songMap[it] }
                    val isExpanded = expandedPlaylistId == playlist.id

                    item(key = "pl_${playlist.id}") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.cardBackground,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            expandedPlaylistId = if (isExpanded) null else playlist.id
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.purple),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                                            contentDescription = null,
                                            tint = Color.White,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playlist.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = formatLocalizedDigits(plSongs.size.toString(), strings.language),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                        )
                                    }
                                }

                                FlowRow(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.End,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    if (plIdx > 0) {
                                        IconButton(onClick = { onMovePlaylist(playlist.id, -1) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowUpward,
                                                contentDescription = null,
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    if (plIdx < playlists.lastIndex) {
                                        IconButton(onClick = { onMovePlaylist(playlist.id, 1) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDownward,
                                                contentDescription = null,
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            renamingPlaylist = playlist
                                            renameInput = playlist.name
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = strings.renamePlaylist,
                                            tint = colors.turquoise,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    if (plSongs.isNotEmpty()) {
                                        IconButton(
                                            onClick = { onPlaySong(plSongs.first(), plSongs) },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = strings.playAll,
                                                tint = colors.yellow,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onDeletePlaylist(playlist.id) },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = null,
                                            tint = colors.pink,
                                        )
                                    }
                                }

                                if (isExpanded) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    if (plSongs.isEmpty()) {
                                        Text(
                                            text = if (strings.language == AppLanguage.AR) {
                                                "القائمة فارغة، اضغط على أيقونة الإضافة بجانب أي نشيد لإضافته هنا"
                                            } else {
                                                "Playlist is empty. Tap the + button next to any nasheed to add it."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                        )
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            plSongs.forEachIndexed { sIdx, song ->
                                                val plThumb = song.effectiveThumbnailUrl
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 56.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(colors.cardElevated)
                                                        .clickable { onPlaySong(song, plSongs) }
                                                        .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 2.dp),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        verticalAlignment = Alignment.Top,
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .width(56.dp)
                                                                .height(42.dp)
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .background(colors.purple.copy(alpha = 0.25f)),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            if (plThumb.isNotBlank()) {
                                                                AsyncImage(
                                                                    model = plThumb,
                                                                    contentDescription = song.title,
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier.matchParentSize(),
                                                                )
                                                            } else {
                                                                Icon(
                                                                    imageVector = if (song.isAudioFile) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                                                                    contentDescription = null,
                                                                    tint = colors.purple,
                                                                )
                                                            }
                                                        }
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Text(
                                                            text = song.title,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = colors.textPrimary,
                                                            softWrap = true,
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                    }
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.End,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        if (sIdx > 0) {
                                                            IconButton(
                                                                onClick = { onMoveSongInPlaylist(playlist.id, song.id, -1) },
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.ArrowUpward,
                                                                    contentDescription = null,
                                                                    tint = colors.textSecondary,
                                                                    modifier = Modifier.size(18.dp),
                                                                )
                                                            }
                                                        }
                                                        if (sIdx < plSongs.lastIndex) {
                                                            IconButton(
                                                                onClick = { onMoveSongInPlaylist(playlist.id, song.id, 1) },
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.ArrowDownward,
                                                                    contentDescription = null,
                                                                    tint = colors.textSecondary,
                                                                    modifier = Modifier.size(18.dp),
                                                                )
                                                            }
                                                        }
                                                        IconButton(
                                                            onClick = {
                                                                onRemoveSongFromPlaylist(playlist.id, song.id)
                                                            },
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Delete,
                                                                contentDescription = null,
                                                                tint = colors.pink,
                                                                modifier = Modifier.size(18.dp),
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
                }
            }
        }
    }
    }

    if (showNewPlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showNewPlaylistDialog = false },
            containerColor = colors.cardBackground,
            title = { Text(strings.createPlaylist, color = colors.yellow) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        label = { Text(if (strings.language == AppLanguage.AR) "اسم القائمة" else "Playlist name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            onCreatePlaylist(newPlaylistName)
                            newPlaylistName = ""
                            showNewPlaylistDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.yellow, contentColor = NavyDeep),
                ) {
                    Text(strings.save, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewPlaylistDialog = false }) {
                    Text(strings.cancel, color = colors.textSecondary)
                }
            },
        )
    }

    renamingPlaylist?.let { targetPl ->
        AlertDialog(
            onDismissRequest = { renamingPlaylist = null },
            containerColor = colors.cardBackground,
            title = { Text(strings.renamePlaylist, color = colors.yellow) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    OutlinedTextField(
                        value = renameInput,
                        onValueChange = { renameInput = it },
                        label = { Text(if (strings.language == AppLanguage.AR) "الاسم الجديد" else "New name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameInput.isNotBlank()) {
                            onRenamePlaylist(targetPl.id, renameInput)
                            renamingPlaylist = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.yellow, contentColor = NavyDeep),
                ) {
                    Text(strings.save, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingPlaylist = null }) {
                    Text(strings.cancel, color = colors.textSecondary)
                }
            },
        )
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
