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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.Category
import com.example.data.model.Song
import com.example.data.model.UserPlaylist
import com.example.data.model.toArabicDigits
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.SongListCard
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.NavyDeep

@Composable
fun FavoritesScreen(
    categories: List<Category>,
    allSongs: List<Song>,
    favoriteIds: List<String>,
    playlists: List<UserPlaylist>,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onAddSongToPlaylist: (String, String) -> Unit,
    onRemoveSongFromPlaylist: (String, String) -> Unit,
    onCreatePlaylistWithSong: (String, String) -> Unit,
    bottomContentPadding: PaddingValues,
) {
    val colors = LocalAppColors.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Favorites, 1 = Playlists
    var showNewPlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var expandedPlaylistId by remember { mutableStateOf<String?>(null) }
    var playlistTargetSong by remember { mutableStateOf<Song?>(null) }

    val songMap = remember(allSongs) { allSongs.associateBy { it.id } }
    val categoryById = remember(categories) { categories.associateBy { it.id } }
    val favoriteSongs = remember(favoriteIds, songMap) {
        favoriteIds.mapNotNull { songMap[it] }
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
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "المفضلة والقوائم",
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
                    listOf("المفضلة (${toArabicDigits(favoriteSongs.size.toString())})", "قوائم التشغيل (${toArabicDigits(playlists.size.toString())})").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedTab = idx }
                                .testTag("fav_tab_$idx"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) colors.yellow else Color.Transparent,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (active) NavyDeep else colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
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
                                text = "لم تضف أي أناشيد للمفضلة بعد",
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
                        onPlay = { onPlaySong(song, favoriteSongs) },
                        onToggleFavorite = { onToggleFavorite(song.id) },
                        onAddToPlaylist = { playlistTargetSong = song },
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
                    Text("إنشاء قائمة تشغيل جديدة", fontWeight = FontWeight.Bold)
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
                                text = "أنشئ قوائم تشغيل خاصة بأطفالك وتحفظ في الجهاز",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                playlists.forEach { playlist ->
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
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playlist.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                        )
                                        Text(
                                            text = "${toArabicDigits(plSongs.size.toString())} أنشودة",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                        )
                                    }
                                    if (plSongs.isNotEmpty()) {
                                        IconButton(
                                            onClick = { onPlaySong(plSongs.first(), plSongs) },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "تشغيل القائمة",
                                                tint = colors.yellow,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onDeletePlaylist(playlist.id) },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "حذف القائمة",
                                            tint = colors.pink,
                                        )
                                    }
                                }

                                if (isExpanded) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    if (plSongs.isEmpty()) {
                                        Text(
                                            text = "القائمة فارغة، اضغط على أيقونة الإضافة بجانب أي نشيد لإضافته هنا",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                        )
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            plSongs.forEach { song ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(colors.cardElevated)
                                                        .clickable { onPlaySong(song, plSongs) }
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                ) {
                                                    Text(
                                                        text = song.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = colors.textPrimary,
                                                        modifier = Modifier.weight(1f),
                                                    )
                                                    IconButton(
                                                        onClick = {
                                                            onRemoveSongFromPlaylist(playlist.id, song.id)
                                                        },
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Delete,
                                                            contentDescription = "إزالة من القائمة",
                                                            tint = colors.textSecondary,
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

    if (showNewPlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showNewPlaylistDialog = false },
            containerColor = colors.cardBackground,
            title = { Text("قائمة تشغيل جديدة", color = colors.yellow) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    label = { Text("اسم القائمة (مثلاً: أناشيد النوم)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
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
                    Text("إنشاء", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewPlaylistDialog = false }) {
                    Text("إلغاء", color = colors.textSecondary)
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
