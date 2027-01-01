package com.example.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.data.model.AppAnnouncement
import com.example.data.model.AppLanguage
import com.example.data.model.BulkMp3Item
import com.example.data.model.Category
import com.example.data.model.Song
import com.example.data.model.SongMediaType
import com.example.data.model.SoundCloudTrackPreview
import com.example.data.network.YouTubeHelper
import com.example.ui.AdminUiState
import com.example.ui.CatalogUiState
import com.example.ui.components.isValidSoundCloudUrl
import com.example.ui.components.normalizeSoundCloudUrl
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.formatLocalizedDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(
    catalog: CatalogUiState,
    adminState: AdminUiState,
    isSupabaseConfigured: Boolean,
    onBack: () -> Unit,
    onSignIn: (String, String) -> Unit,
    onSignOut: () -> Unit,
    onFetchYouTubeMeta: (String) -> Unit,
    onClearYouTubeMeta: () -> Unit,
    onSaveSong: (Song, Boolean, () -> Unit) -> Unit,
    onDeleteSong: (String) -> Unit,
    onSaveCategory: (Category, Boolean, () -> Unit) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onDeleteReport: (String) -> Unit,
    onImportPlaylist: (String, String?, () -> Unit) -> Unit,
    onImportBatchLinks: (String, String?, () -> Unit) -> Unit,
    onSaveAnnouncement: (AppAnnouncement, Boolean, () -> Unit) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onBuildBackupJson: () -> String,
    onImportBackupJson: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    bottomContentPadding: PaddingValues,
    onUploadAudio: (String, ByteArray, String) -> Unit = { _, _, _ -> },
    onDeleteSuggestion: (String) -> Unit = {},
    getSavedYouTubeApiKey: () -> String = { "" },
    onSaveYouTubeApiKey: (String) -> Unit = {},
    onClearYouTubeApiKey: () -> Unit = {},
    onFetchPlaylistPreview: (String, String) -> Unit = { _, _ -> },
    onTogglePreviewItem: (String) -> Unit = {},
    onSetAllPreviewSelected: (Boolean) -> Unit = {},
    onImportSelectedPreview: (String?, () -> Unit) -> Unit = { _, _ -> },
    onClearPreview: () -> Unit = {},
    onBulkPublishSongs: (Set<String>, Boolean, () -> Unit) -> Unit = { _, _, _ -> },
    onBulkMoveSongs: (Set<String>, String?, () -> Unit) -> Unit = { _, _, _ -> },
    onBulkEditSongs: (Set<String>, String?, String?, String?, Boolean, Boolean, () -> Unit) -> Unit = { _, _, _, _, _, _, _ -> },
    onBulkDeleteSongs: (Set<String>, () -> Unit) -> Unit = { _, _ -> },
    onReorderSongs: (List<Song>) -> Unit = {},
    getSavedGeminiApiKey: () -> String = { "" },
    onSaveGeminiApiKey: (String) -> Unit = {},
    onClearGeminiApiKey: () -> Unit = {},
    getSavedGeminiModelId: () -> String = { com.example.data.network.GeminiLyricsHelper.DEFAULT_MODEL_ID },
    onSaveGeminiModelId: (String) -> Unit = {},
    onResetGeminiModelId: () -> Unit = {},
    onExtractLyricsWithGemini: (String, ByteArray?, String?, String?, String, com.example.data.model.LyricsLanguage) -> Unit = { _, _, _, _, _, _ -> },
    onClearExtractedLyrics: () -> Unit = {},
    onRefreshAdmin: () -> Unit = {},
    onMoveCategory: (String, Int) -> Unit = { _, _ -> },
    onClearStatusMessage: () -> Unit = {},
    onImportSoundCloudDrafts: (List<SoundCloudTrackPreview>, String?, () -> Unit) -> Unit = { _, _, _ -> },
    onUploadBulkMp3Files: (List<BulkMp3Item>, String?, String, Boolean, Boolean, () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onResetBulkOperation: () -> Unit = {},
    onUploadCover: (String, ByteArray, String) -> Unit = { _, _, _ -> },
    onGenerateCover: (String) -> Unit = {},
    onGenerateCoverForBulkItem: suspend (String) -> Result<String> = {
        Result.failure(IllegalStateException("غير مهيأ"))
    },
    onExtractLyricsForBulkItem: suspend (BulkMp3Item, com.example.data.model.LyricsLanguage) -> Result<String> = { _, _ ->
        Result.failure(IllegalStateException("غير مهيأ"))
    },
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val isAuthorized = adminState.session != null
    val sortedCategories = remember(catalog.categories) {
        catalog.categories.sortedWith(compareBy<Category>({ it.sortOrder }, { it.name }))
    }

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Songs, 1=Categories, 2=Reports, 3=Announcements
    var editingSong by remember { mutableStateOf<Song?>(null) }
    var isNewSong by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var isNewCategory by remember { mutableStateOf(false) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }
    var showBatchImportDialog by remember { mutableStateOf(false) }
    var showSoundCloudImportDialog by remember { mutableStateOf(false) }
    var showBulkMp3Dialog by remember { mutableStateOf(false) }
    var editingAnnouncement by remember { mutableStateOf<AppAnnouncement?>(null) }
    var isNewAnnouncement by remember { mutableStateOf(false) }

    // Search & filter state for Songs tab
    var adminSearchQuery by remember { mutableStateOf("") }
    var filterCategoryId by remember { mutableStateOf<String?>(null) }
    var filterStatus by remember { mutableIntStateOf(0) } // 0=All, 1=Published, 2=Draft, 3=Featured
    var filterMediaType by remember { mutableIntStateOf(0) } // 0=All, 1=YouTube, 2=Audio

    // Multi-select bulk actions state
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedSongIds by remember { mutableStateOf(setOf<String>()) }
    var showBulkPublishDialog by remember { mutableStateOf(false) }
    var showBulkMoveDialog by remember { mutableStateOf(false) }
    var showBulkEditDialog by remember { mutableStateOf(false) }
    var showBulkDeleteDialog by remember { mutableStateOf(false) }

    // Drag-and-drop reorder state (active when no search/filter narrows the list)
    var localOrderedSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var draggingSongId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                val jsonText = onBuildBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonText.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                onShowMessage(
                    if (strings.language == AppLanguage.AR) "تم تصدير النسخة الاحتياطية JSON" else "Backup exported",
                )
            }.onFailure { err ->
                onShowMessage(err.message ?: "Export failed")
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                }.orEmpty()
            }.onSuccess { raw ->
                if (raw.isNotBlank()) {
                    onImportBackupJson(raw)
                }
            }.onFailure { err ->
                onShowMessage(err.message ?: "Import failed")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.navyBackground),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 960.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("admin_back_btn"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.back,
                    tint = colors.textPrimary,
                )
            }
            Text(
                text = if (strings.language == AppLanguage.AR) "لوحة التحكم" else "Admin Dashboard",
                style = MaterialTheme.typography.headlineMedium,
                color = if (colors.isDark) colors.yellow else NavyDeep,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
            )
            if (isAuthorized) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRefreshAdmin,
                        modifier = Modifier.testTag("admin_refresh_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = if (strings.language == AppLanguage.AR) "تحديث" else "Refresh",
                            tint = colors.turquoise,
                        )
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("admin_logout_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = if (strings.language == AppLanguage.AR) "تسجيل الخروج" else "Sign Out",
                            tint = colors.pink,
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(48.dp))
            }
        }

        if (!isAuthorized) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp),
            ) {
                AdminLoginContent(
                    adminState = adminState,
                    isSupabaseConfigured = isSupabaseConfigured,
                    onSignIn = onSignIn,
                    bottomContentPadding = bottomContentPadding,
                )
            }
            return
        }

        val sourceSongsList = catalog.allAdminSongs.ifEmpty { catalog.publishedSongs }
        LaunchedEffect(sourceSongsList) {
            if (draggingSongId == null) {
                localOrderedSongs = sourceSongsList.sortedBy { it.sortOrder }
            }
        }
        val songsList = if (localOrderedSongs.isNotEmpty() && localOrderedSongs.size == sourceSongsList.size) {
            localOrderedSongs
        } else {
            sourceSongsList
        }
        val categoryById = remember(sortedCategories) { sortedCategories.associateBy { it.id } }

        val publishedCount = songsList.count { it.published }
        val draftsCount = songsList.count { !it.published }
        val audioCount = songsList.count { it.isAudioFile }
        val youtubeCount = songsList.size - audioCount
        val totalPlaysCount = songsList.sumOf { it.playCount }
        val topPlayedSongs = remember(songsList) {
            songsList.sortedByDescending { it.playCount }.take(5)
        }

        val isFiltered = adminSearchQuery.isNotBlank() ||
            filterCategoryId != null ||
            filterStatus != 0 ||
            filterMediaType != 0
        val filteredSongsList = remember(songsList, adminSearchQuery, filterCategoryId, filterStatus, filterMediaType, categoryById) {
            val q = adminSearchQuery.trim().lowercase()
            songsList.filter { song ->
                if (filterCategoryId != null && song.categoryId != filterCategoryId) return@filter false
                when (filterStatus) {
                    1 -> if (!song.published) return@filter false
                    2 -> if (song.published) return@filter false
                    3 -> if (!song.featured) return@filter false
                }
                when (filterMediaType) {
                    1 -> if (!song.isYouTube) return@filter false
                    2 -> if (!song.isAudioFile) return@filter false
                    3 -> if (!song.isSoundCloud) return@filter false
                }
                if (q.isNotEmpty()) {
                    val catName = categoryById[song.categoryId]?.name.orEmpty().lowercase()
                    val matchesTitle = song.title.lowercase().contains(q)
                    val matchesKeywords = song.keywords.orEmpty().lowercase().contains(q)
                    val matchesCat = catName.contains(q)
                    if (!matchesTitle && !matchesKeywords && !matchesCat) return@filter false
                }
                true
            }
        }

        val canDragReorder = !isFiltered && !multiSelectMode
        val dragStepPx = with(density) { 124.dp.toPx() }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 6.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 20.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (adminState.statusMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.turquoise.copy(alpha = 0.18f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = adminState.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            // Expanded Statistics Rows
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AdminStatCard(
                            value = formatLocalizedDigits(songsList.size.toString(), strings.language),
                            label = if (strings.language == AppLanguage.AR) "الإجمالي" else "Total",
                            valueColor = colors.turquoise,
                            modifier = Modifier.weight(1f),
                        )
                        AdminStatCard(
                            value = formatLocalizedDigits(publishedCount.toString(), strings.language),
                            label = if (strings.language == AppLanguage.AR) "منشور" else "Live",
                            valueColor = colors.yellow,
                            modifier = Modifier.weight(1f),
                        )
                        AdminStatCard(
                            value = formatLocalizedDigits(draftsCount.toString(), strings.language),
                            label = if (strings.language == AppLanguage.AR) "مسودة" else "Drafts",
                            valueColor = colors.pink,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AdminStatCard(
                            value = formatLocalizedDigits(youtubeCount.toString(), strings.language),
                            label = if (strings.language == AppLanguage.AR) "يوتيوب" else "YouTube",
                            valueColor = colors.pink,
                            modifier = Modifier.weight(1f),
                        )
                        AdminStatCard(
                            value = formatLocalizedDigits(audioCount.toString(), strings.language),
                            label = if (strings.language == AppLanguage.AR) "صوتي" else "Audio",
                            valueColor = colors.purple,
                            modifier = Modifier.weight(1f),
                        )
                        AdminStatCard(
                            value = formatLocalizedDigits(totalPlaysCount.toString(), strings.language),
                            label = if (strings.language == AppLanguage.AR) "التشغيلات" else "Plays",
                            valueColor = colors.turquoise,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Anonymous Most Played Stats Card
            if (topPlayedSongs.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.cardBackground,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_most_played_stats_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = colors.turquoise,
                                )
                                Text(
                                    text = if (strings.language == AppLanguage.AR) {
                                        "الأكثر تشغيلاً (عدّاد إجمالي بدون بيانات شخصية)"
                                    } else {
                                        "Most Played (Anonymous Aggregate Counter)"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                )
                            }
                            topPlayedSongs.forEachIndexed { idx, s ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Text(
                                        text = "${formatLocalizedDigits((idx + 1).toString(), strings.language)}. ${s.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary,
                                        softWrap = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp),
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = colors.cardElevated,
                                    ) {
                                        Text(
                                            text = formatLocalizedDigits(s.playCount.toString(), strings.language),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.yellow,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Primary Yellow CTA Button ("+ إضافة نشيد جديد")
            item {
                Button(
                    onClick = {
                        onClearYouTubeMeta()
                        isNewSong = true
                        editingSong = Song(
                            id = "",
                            categoryId = sortedCategories.firstOrNull()?.id,
                            title = "",
                            youtubeId = "",
                            thumbnailUrl = null,
                            keywords = "",
                            sourcePermission = "قناة النشر الرسمية على يوتيوب - تضمين رسمي بدون موسيقى",
                            noMusic = false,
                            published = false,
                            featured = false,
                            sortOrder = songsList.size + 1,
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.yellow,
                        contentColor = NavyDeep,
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("admin_add_song_btn"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (strings.language == AppLanguage.AR) "إضافة نشيد جديد" else "Add New Nasheed",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Batch Import & JSON Backup Actions
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { showBatchImportDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_batch_import_btn"),
                    ) {
                        Icon(Icons.Rounded.PlaylistAdd, contentDescription = null, tint = colors.turquoise, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (strings.language == AppLanguage.AR) "استيراد يوتيوب" else "YouTube Import",
                            color = colors.turquoise,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    OutlinedButton(
                        onClick = { showSoundCloudImportDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_soundcloud_import_btn"),
                    ) {
                        Icon(Icons.Rounded.Cloud, contentDescription = null, tint = Color(0xFFFF7A00), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (strings.language == AppLanguage.AR) "استيراد SoundCloud" else "SoundCloud",
                            color = Color(0xFFFF7A00),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    OutlinedButton(
                        onClick = { showBulkMp3Dialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_bulk_mp3_btn"),
                    ) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = colors.purple, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (strings.language == AppLanguage.AR) "رفع MP3 متعدد" else "Bulk MP3",
                            color = colors.purple,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    OutlinedButton(
                        onClick = { exportBackupLauncher.launch("anasheed-backup.json") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_export_json_btn"),
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, tint = colors.yellow, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (strings.language == AppLanguage.AR) "تصدير JSON" else "Export",
                            color = colors.yellow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    OutlinedButton(
                        onClick = { importBackupLauncher.launch(arrayOf("application/json", "text/*")) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_import_json_btn"),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = colors.purple, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (strings.language == AppLanguage.AR) "استيراد JSON" else "Import",
                            color = colors.purple,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            // Admin Tabs: Songs - Categories - Reports - Announcements
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val reportsAndIdeasCount = catalog.reports.size + catalog.suggestions.size
                    val tabs = if (strings.language == AppLanguage.AR) {
                        listOf(
                            "الأناشيد",
                            "الأقسام",
                            "البلاغات والاقتراحات (${formatLocalizedDigits(reportsAndIdeasCount.toString(), strings.language)})",
                            "الإعلانات (${formatLocalizedDigits(catalog.announcements.size.toString(), strings.language)})",
                        )
                    } else {
                        listOf(
                            "Songs",
                            "Categories",
                            "Reports & Ideas ($reportsAndIdeasCount)",
                            "Notices (${catalog.announcements.size})",
                        )
                    }
                    tabs.forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        FilterChip(
                            selected = active,
                            onClick = { selectedTab = idx },
                            label = { Text(label, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.turquoise,
                                selectedLabelColor = NavyDeep,
                                containerColor = colors.cardBackground,
                                labelColor = colors.textSecondary,
                            ),
                            border = null,
                            modifier = Modifier.testTag("admin_tab_$idx"),
                        )
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    // Admin Search & Filters + Multi-Select Toggle
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = adminSearchQuery,
                                onValueChange = { adminSearchQuery = it },
                                placeholder = {
                                    Text(
                                        if (strings.language == AppLanguage.AR) "ابحث في الأناشيد أو الكلمات المفتاحية..." else "Search nasheeds or keywords...",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.yellow)
                                },
                                trailingIcon = {
                                    if (adminSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { adminSearchQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = null)
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_search_input"),
                            )

                            // Status filter chips
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                val statuses = if (strings.language == AppLanguage.AR) {
                                    listOf("الكل", "منشور", "مسودة", "نشيد اليوم")
                                } else {
                                    listOf("All", "Live", "Draft", "Featured")
                                }
                                statuses.forEachIndexed { idx, label ->
                                    FilterChip(
                                        selected = filterStatus == idx,
                                        onClick = { filterStatus = idx },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = colors.yellow,
                                            selectedLabelColor = NavyDeep,
                                            containerColor = colors.cardBackground,
                                            labelColor = colors.textSecondary,
                                        ),
                                        border = null,
                                        modifier = Modifier.testTag("admin_filter_status_$idx"),
                                    )
                                }
                                val mediaLabels = if (strings.language == AppLanguage.AR) {
                                    listOf("كل الأنواع", "يوتيوب", "صوتي", "SoundCloud")
                                } else {
                                    listOf("All Types", "YouTube", "Audio", "SoundCloud")
                                }
                                mediaLabels.forEachIndexed { idx, label ->
                                    FilterChip(
                                        selected = filterMediaType == idx,
                                        onClick = { filterMediaType = idx },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = colors.purple,
                                            selectedLabelColor = Color.White,
                                            containerColor = colors.cardBackground,
                                            labelColor = colors.textSecondary,
                                        ),
                                        border = null,
                                        modifier = Modifier.testTag("admin_filter_type_$idx"),
                                    )
                                }
                            }

                            // Category filter chips
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FilterChip(
                                    selected = filterCategoryId == null,
                                    onClick = { filterCategoryId = null },
                                    label = { Text(if (strings.language == AppLanguage.AR) "كل الأقسام" else "All Categories") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = colors.turquoise,
                                        selectedLabelColor = NavyDeep,
                                        containerColor = colors.cardBackground,
                                        labelColor = colors.textSecondary,
                                    ),
                                    border = null,
                                )
                                sortedCategories.forEach { cat ->
                                    FilterChip(
                                        selected = filterCategoryId == cat.id,
                                        onClick = { filterCategoryId = if (filterCategoryId == cat.id) null else cat.id },
                                        label = { Text(cat.name) },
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

                            // Multi-select & Reorder Hint Toolbar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        multiSelectMode = !multiSelectMode
                                        if (!multiSelectMode) selectedSongIds = emptySet()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("admin_multi_select_toggle_btn"),
                                ) {
                                    Icon(
                                        imageVector = if (multiSelectMode) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                                        contentDescription = null,
                                        tint = colors.yellow,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (multiSelectMode) {
                                            if (strings.language == AppLanguage.AR) "إلغاء التحديد" else "Exit Select"
                                        } else {
                                            if (strings.language == AppLanguage.AR) "تحديد متعدد" else "Multi-Select"
                                        },
                                        color = colors.yellow,
                                    )
                                }
                                if (canDragReorder) {
                                    Text(
                                        text = if (strings.language == AppLanguage.AR) "اسحب ⠿ لإعادة الترتيب" else "Drag handle to reorder",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }

                    // Bulk Action Bar (visible in multi-select mode)
                    if (multiSelectMode) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.cardElevated,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (strings.language == AppLanguage.AR) {
                                                "المحدد: ${formatLocalizedDigits(selectedSongIds.size.toString(), strings.language)}"
                                            } else {
                                                "Selected: ${selectedSongIds.size}"
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.yellow,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TextButton(
                                                onClick = {
                                                    selectedSongIds = filteredSongsList.map { it.id }.toSet()
                                                },
                                            ) {
                                                Text(if (strings.language == AppLanguage.AR) "تحديد الكل" else "All", color = colors.turquoise)
                                            }
                                            TextButton(onClick = { selectedSongIds = emptySet() }) {
                                                Text(if (strings.language == AppLanguage.AR) "مسح" else "Clear", color = colors.textSecondary)
                                            }
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Button(
                                            onClick = { showBulkPublishDialog = true },
                                            enabled = selectedSongIds.isNotEmpty(),
                                            colors = ButtonDefaults.buttonColors(containerColor = colors.turquoise, contentColor = NavyDeep),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("admin_bulk_publish_btn"),
                                        ) {
                                            Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (strings.language == AppLanguage.AR) "نشر" else "Publish", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = { showBulkMoveDialog = true },
                                            enabled = selectedSongIds.isNotEmpty(),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("admin_bulk_move_btn"),
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null, tint = colors.yellow, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (strings.language == AppLanguage.AR) "نقل" else "Move", color = colors.yellow)
                                        }
                                        OutlinedButton(
                                            onClick = { showBulkEditDialog = true },
                                            enabled = selectedSongIds.isNotEmpty(),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("admin_bulk_edit_btn"),
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = colors.purple, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (strings.language == AppLanguage.AR) "تعديل" else "Edit", color = colors.purple)
                                        }
                                        OutlinedButton(
                                            onClick = { showBulkDeleteDialog = true },
                                            enabled = selectedSongIds.isNotEmpty(),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("admin_bulk_delete_btn"),
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = colors.pink, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (strings.language == AppLanguage.AR) "حذف" else "Delete", color = colors.pink)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (filteredSongsList.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (strings.language == AppLanguage.AR) "لا توجد أناشيد مطابقة للبحث أو الفلتر" else "No matching nasheeds",
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    } else {
                        itemsIndexed(filteredSongsList, key = { _, item -> item.id }) { index, song ->
                            val isSelected = song.id in selectedSongIds
                            val isDragging = draggingSongId == song.id
                            val thumbUrl = song.effectiveThumbnailUrl

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) colors.yellow.copy(alpha = 0.14f) else colors.cardBackground,
                                shadowElevation = if (isDragging) 10.dp else 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isDragging) 5f else 0f)
                                    .graphicsLayer {
                                        translationY = if (isDragging) dragOffsetY else 0f
                                        if (isDragging) {
                                            scaleX = 1.02f
                                            scaleY = 1.02f
                                        }
                                    }
                                    .clickable(enabled = multiSelectMode) {
                                        selectedSongIds = if (isSelected) selectedSongIds - song.id else selectedSongIds + song.id
                                    },
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 10.dp, top = 12.dp, bottom = 4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        if (multiSelectMode) {
                                            Checkbox(
                                                checked = isSelected,
                                                onCheckedChange = {
                                                    selectedSongIds = if (it) selectedSongIds + song.id else selectedSongIds - song.id
                                                },
                                            )
                                        } else if (canDragReorder) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp, 52.dp)
                                                    .pointerInput(song.id, localOrderedSongs.size) {
                                                        detectDragGestures(
                                                            onDragStart = {
                                                                draggingSongId = song.id
                                                                dragOffsetY = 0f
                                                            },
                                                            onDragEnd = {
                                                                val finalOrder = localOrderedSongs
                                                                draggingSongId = null
                                                                dragOffsetY = 0f
                                                                if (finalOrder.isNotEmpty()) {
                                                                    onReorderSongs(finalOrder)
                                                                }
                                                            },
                                                            onDragCancel = {
                                                                draggingSongId = null
                                                                dragOffsetY = 0f
                                                            },
                                                            onDrag = { change, dragAmount ->
                                                                change.consume()
                                                                dragOffsetY += dragAmount.y
                                                                val curIdx = localOrderedSongs.indexOfFirst { it.id == song.id }
                                                                if (curIdx != -1) {
                                                                    if (dragOffsetY > dragStepPx && curIdx < localOrderedSongs.lastIndex) {
                                                                        val mutable = localOrderedSongs.toMutableList()
                                                                        val moved = mutable.removeAt(curIdx)
                                                                        mutable.add(curIdx + 1, moved)
                                                                        localOrderedSongs = mutable
                                                                        dragOffsetY -= dragStepPx
                                                                    } else if (dragOffsetY < -dragStepPx && curIdx > 0) {
                                                                        val mutable = localOrderedSongs.toMutableList()
                                                                        val moved = mutable.removeAt(curIdx)
                                                                        mutable.add(curIdx - 1, moved)
                                                                        localOrderedSongs = mutable
                                                                        dragOffsetY += dragStepPx
                                                                    }
                                                                }
                                                            },
                                                        )
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DragHandle,
                                                    contentDescription = if (strings.language == AppLanguage.AR) "اسحب لإعادة الترتيب" else "Drag to reorder",
                                                    tint = colors.textSecondary,
                                                )
                                            }
                                        }

                                        // Thumbnail
                                        Box(
                                            modifier = Modifier
                                                .width(74.dp)
                                                .height(54.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (song.isAudioFile) colors.purple.copy(alpha = 0.25f) else colors.cardElevated),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (thumbUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = thumbUrl,
                                                    contentDescription = song.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.matchParentSize(),
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = when {
                                                        song.isAudioFile -> Icons.Rounded.GraphicEq
                                                        song.isSoundCloud -> Icons.Rounded.Cloud
                                                        else -> Icons.Rounded.PlayArrow
                                                    },
                                                    contentDescription = null,
                                                    tint = when {
                                                        song.isAudioFile -> colors.purple
                                                        song.isSoundCloud -> Color(0xFFFF7A00)
                                                        else -> colors.textSecondary
                                                    },
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            // Full multi-line title with NO truncation
                                            Text(
                                                text = song.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.textPrimary,
                                                softWrap = true,
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = if (song.published) colors.turquoise else colors.pink,
                                                ) {
                                                    Text(
                                                        text = if (song.published) {
                                                            if (strings.language == AppLanguage.AR) "منشور" else "Live"
                                                        } else {
                                                            if (strings.language == AppLanguage.AR) "مسودة" else "Draft"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (song.published) NavyDeep else Color.White,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    )
                                                }
                                                if (song.isAudioFile) {
                                                    Surface(
                                                        shape = RoundedCornerShape(50),
                                                        color = colors.purple.copy(alpha = 0.25f),
                                                    ) {
                                                        Text(
                                                            text = strings.audioBadge,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = colors.purple,
                                                            fontWeight = FontWeight.Bold,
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
                                                            color = Color(0xFFFF7A00),
                                                            fontWeight = FontWeight.Bold,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                        )
                                                    }
                                                }
                                                categoryById[song.categoryId]?.let { cat ->
                                                    Text(
                                                        text = cat.name,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.turquoise,
                                                    )
                                                }
                                            }
                                            val playText = formatLocalizedDigits(song.playCount.toString(), strings.language)
                                            val orderText = formatLocalizedDigits(song.sortOrder.toString(), strings.language)
                                            Text(
                                                text = if (song.featured) {
                                                    if (strings.language == AppLanguage.AR) {
                                                        "★ نشيد اليوم • تشغيل: $playText • ترتيب $orderText"
                                                    } else {
                                                        "★ Featured • Plays: $playText • #$orderText"
                                                    }
                                                } else {
                                                    if (strings.language == AppLanguage.AR) {
                                                        "تشغيل: $playText • ترتيب $orderText"
                                                    } else {
                                                        "Plays: $playText • #$orderText"
                                                    }
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (song.featured) colors.yellow else colors.textSecondary,
                                            )
                                        }
                                    }

                                    // Bottom row of actions so narrow screens never squeeze titles
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (canDragReorder && index > 0) {
                                            IconButton(
                                                onClick = {
                                                    val mutable = localOrderedSongs.toMutableList()
                                                    val moved = mutable.removeAt(index)
                                                    mutable.add(index - 1, moved)
                                                    localOrderedSongs = mutable
                                                    onReorderSongs(mutable)
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ArrowUpward,
                                                    contentDescription = null,
                                                    tint = colors.textSecondary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                        if (canDragReorder && index < filteredSongsList.lastIndex) {
                                            IconButton(
                                                onClick = {
                                                    val mutable = localOrderedSongs.toMutableList()
                                                    val moved = mutable.removeAt(index)
                                                    mutable.add(index + 1, moved)
                                                    localOrderedSongs = mutable
                                                    onReorderSongs(mutable)
                                                },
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
                                                onSaveSong(song.copy(featured = !song.featured), false) {}
                                            },
                                        ) {
                                            Icon(
                                                imageVector = if (song.featured) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                                contentDescription = strings.songOfDay,
                                                tint = if (song.featured) colors.yellow else colors.textSecondary,
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                onClearYouTubeMeta()
                                                isNewSong = false
                                                editingSong = song
                                            },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = "Edit",
                                                tint = colors.turquoise,
                                            )
                                        }
                                        IconButton(onClick = { onDeleteSong(song.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = "Delete",
                                                tint = colors.pink,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Button(
                            onClick = {
                                onClearStatusMessage()
                                isNewCategory = true
                                val nextOrder = (sortedCategories.maxOfOrNull { it.sortOrder } ?: 0) + 1
                                editingCategory = Category(
                                    id = "",
                                    name = "",
                                    color = "#3DD6D0",
                                    sortOrder = nextOrder,
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.turquoise,
                                contentColor = NavyDeep,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("admin_add_category_btn"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (strings.language == AppLanguage.AR) "إضافة قسم جديد" else "Add Category",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    if (sortedCategories.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.cardBackground,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (strings.language == AppLanguage.AR) {
                                        "لا توجد أقسام في جدول categories بعد. اضغط على «إضافة قسم جديد» لإنشاء أول قسم."
                                    } else {
                                        "No categories in Supabase yet. Tap Add Category to create the first one."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(20.dp),
                                )
                            }
                        }
                    } else {
                        itemsIndexed(sortedCategories, key = { _, it -> it.id }) { idx, cat ->
                            val catColor = parseHexColor(cat.resolvedColorHex, colors.turquoise)
                            val songCount = songsList.count { it.categoryId == cat.id }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.cardBackground,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(catColor),
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = cat.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                        )
                                        Text(
                                            text = if (strings.language == AppLanguage.AR) {
                                                "ترتيب: ${formatLocalizedDigits(cat.sortOrder.toString(), strings.language)} • ${formatLocalizedDigits(songCount.toString(), strings.language)} أنشودة"
                                            } else {
                                                "Order: ${cat.sortOrder} • $songCount nasheeds"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveCategory(cat.id, -1) },
                                        enabled = idx > 0,
                                        modifier = Modifier.testTag("admin_cat_up_${cat.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = if (strings.language == AppLanguage.AR) "تقديم القسم" else "Move Up",
                                            tint = if (idx > 0) colors.textSecondary else colors.textSecondary.copy(alpha = 0.25f),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onMoveCategory(cat.id, 1) },
                                        enabled = idx < sortedCategories.lastIndex,
                                        modifier = Modifier.testTag("admin_cat_down_${cat.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDownward,
                                            contentDescription = if (strings.language == AppLanguage.AR) "تأخير القسم" else "Move Down",
                                            tint = if (idx < sortedCategories.lastIndex) colors.textSecondary else colors.textSecondary.copy(alpha = 0.25f),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onClearStatusMessage()
                                            isNewCategory = false
                                            editingCategory = cat
                                        },
                                        modifier = Modifier.testTag("admin_cat_edit_${cat.id}"),
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Category", tint = colors.turquoise)
                                    }
                                    IconButton(
                                        onClick = { categoryToDelete = cat },
                                        modifier = Modifier.testTag("admin_cat_delete_${cat.id}"),
                                    ) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete Category", tint = colors.pink)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Text(
                            text = if (strings.language == AppLanguage.AR) "البلاغات الواردة" else "Reported Issues",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.pink,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (catalog.reports.isEmpty()) {
                        item {
                            Text(
                                text = if (strings.language == AppLanguage.AR) "لا توجد بلاغات حالياً" else "No reports right now",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                    } else {
                        items(catalog.reports, key = { "rep_${it.id}" }) { report ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.cardBackground,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = report.songTitle.ifBlank { report.songId ?: "نشيد" },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                        )
                                        Text(
                                            text = report.reason,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.yellow,
                                        )
                                    }
                                    IconButton(onClick = { onDeleteReport(report.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "Delete Report",
                                            tint = colors.pink,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (strings.language == AppLanguage.AR) "اقتراحات المستخدمين" else "User Suggestions",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.turquoise,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (catalog.suggestions.isEmpty()) {
                        item {
                            Text(
                                text = if (strings.language == AppLanguage.AR) "لا توجد اقتراحات حالياً" else "No suggestions yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                            )
                        }
                    } else {
                        items(catalog.suggestions, key = { "sug_${it.id}" }) { suggestion ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.cardBackground,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = suggestion.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                        )
                                        if (!suggestion.notes.isNullOrBlank()) {
                                            Text(
                                                text = suggestion.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.turquoise,
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteSuggestion(suggestion.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "Delete Suggestion",
                                            tint = colors.pink,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item {
                        OutlinedButton(
                            onClick = {
                                val defaultExpiry = futureIsoDateDays(7)
                                isNewAnnouncement = true
                                editingAnnouncement = AppAnnouncement(
                                    id = "",
                                    title = "",
                                    message = "",
                                    expiresAt = defaultExpiry,
                                    active = true,
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_add_announcement_btn"),
                        ) {
                            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = colors.purple)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (strings.language == AppLanguage.AR) "إضافة إعلان جديد" else "Add Announcement",
                                color = colors.purple,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    if (catalog.announcements.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (strings.language == AppLanguage.AR) "لا توجد إعلانات مسجلة" else "No announcements yet",
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    } else {
                        items(catalog.announcements, key = { it.id }) { ann ->
                            val isActiveNow = ann.isCurrentlyActive()
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.cardBackground,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = ann.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colors.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (isActiveNow) colors.turquoise else colors.cardElevated,
                                            ) {
                                                Text(
                                                    text = if (isActiveNow) {
                                                        if (strings.language == AppLanguage.AR) "ساري" else "Active"
                                                    } else {
                                                        if (strings.language == AppLanguage.AR) "منتهي/معطل" else "Expired"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isActiveNow) NavyDeep else colors.textSecondary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = ann.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${if (strings.language == AppLanguage.AR) "ينتهي:" else "Expires:"} ${ann.expiresAt.take(10)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.yellow,
                                        )
                                    }
                                    IconButton(onClick = {
                                        isNewAnnouncement = false
                                        editingAnnouncement = ann
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Notice", tint = colors.turquoise)
                                    }
                                    IconButton(onClick = { onDeleteAnnouncement(ann.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete Notice", tint = colors.pink)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingSong?.let { initialSong ->
        SongEditorDialog(
            initialSong = initialSong,
            isNew = isNewSong,
            categories = sortedCategories,
            adminState = adminState,
            onFetchYouTubeMeta = onFetchYouTubeMeta,
            onUploadAudio = onUploadAudio,
            onUploadCover = onUploadCover,
            onGenerateCover = onGenerateCover,
            onShowMessage = onShowMessage,
            initialSavedGeminiApiKey = remember { getSavedGeminiApiKey() },
            initialSavedGeminiModelId = remember(adminState.geminiModelId) { getSavedGeminiModelId() },
            onSaveGeminiApiKey = onSaveGeminiApiKey,
            onClearGeminiApiKey = onClearGeminiApiKey,
            onSaveGeminiModelId = onSaveGeminiModelId,
            onResetGeminiModelId = onResetGeminiModelId,
            onExtractLyrics = onExtractLyricsWithGemini,
            onDismiss = {
                onClearExtractedLyrics()
                editingSong = null
            },
            onSave = { updated ->
                onSaveSong(updated, isNewSong) {
                    onClearExtractedLyrics()
                    editingSong = null
                }
            },
        )
    }

    editingCategory?.let { initialCat ->
        CategoryEditorDialog(
            initialCategory = initialCat,
            isNew = isNewCategory,
            isSaving = adminState.isSaving,
            errorMessage = adminState.statusMessage,
            onDismiss = {
                onClearStatusMessage()
                editingCategory = null
            },
            onSave = { updated ->
                onSaveCategory(updated, isNewCategory) {
                    editingCategory = null
                }
            },
        )
    }

    categoryToDelete?.let { cat ->
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            containerColor = colors.cardBackground,
            title = {
                Text(
                    text = if (strings.language == AppLanguage.AR) "حذف القسم" else "Delete Category",
                    color = colors.pink,
                )
            },
            text = {
                Text(
                    text = if (strings.language == AppLanguage.AR) {
                        "هل تريد حذف قسم «${cat.name}»؟ لن تُحذف الأناشيد، بل ستبقى بدون قسم."
                    } else {
                        "Delete category \"${cat.name}\"? Nasheeds inside will remain unassigned."
                    },
                    color = colors.textPrimary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCategory(cat.id)
                        categoryToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.pink, contentColor = NavyDeep),
                ) {
                    Text(if (strings.language == AppLanguage.AR) "حذف" else "Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) {
                    Text(strings.cancel, color = colors.textSecondary)
                }
            },
        )
    }

    if (showBatchImportDialog) {
        YouTubePlaylistImportDialog(
            categories = sortedCategories,
            adminState = adminState,
            initialSavedApiKey = remember { getSavedYouTubeApiKey() },
            onSaveApiKey = onSaveYouTubeApiKey,
            onClearApiKey = onClearYouTubeApiKey,
            onFetchPlaylistPreview = onFetchPlaylistPreview,
            onTogglePreviewItem = onTogglePreviewItem,
            onSetAllPreviewSelected = onSetAllPreviewSelected,
            onImportSelectedPreview = { catId ->
                onImportSelectedPreview(catId) {
                    showBatchImportDialog = false
                }
            },
            onClearPreview = onClearPreview,
            onImportRssPlaylist = { url, catId ->
                onImportPlaylist(url, catId) {
                    showBatchImportDialog = false
                }
            },
            onImportBatchLinks = { lines, catId ->
                onImportBatchLinks(lines, catId) {
                    showBatchImportDialog = false
                }
            },
            onDismiss = { showBatchImportDialog = false },
        )
    }

    if (showBulkPublishDialog) {
        BulkPublishConfirmDialog(
            selectedCount = selectedSongIds.size,
            bulkOp = adminState.bulkOp,
            onDismiss = {
                if (!adminState.bulkOp.active) {
                    showBulkPublishDialog = false
                    onResetBulkOperation()
                }
            },
            onConfirm = { confirmedNoMusic ->
                onBulkPublishSongs(selectedSongIds, confirmedNoMusic) {
                    showBulkPublishDialog = false
                    selectedSongIds = emptySet()
                    multiSelectMode = false
                }
            },
        )
    }

    if (showSoundCloudImportDialog) {
        val existingScUrls = remember(catalog.allAdminSongs) {
            catalog.allAdminSongs
                .filter { it.isSoundCloud && !it.trackUrl.isNullOrBlank() }
                .map { normalizeSoundCloudUrl(it.trackUrl.orEmpty()) }
                .toSet()
        }
        SoundCloudPlaylistImportDialog(
            categories = sortedCategories,
            existingNormalizedTrackUrls = existingScUrls,
            adminState = adminState,
            onImportDrafts = { tracks, catId ->
                onImportSoundCloudDrafts(tracks, catId) {
                    showSoundCloudImportDialog = false
                }
            },
            onDismiss = { showSoundCloudImportDialog = false },
        )
    }

    if (showBulkMp3Dialog) {
        BulkMp3UploadDialog(
            categories = sortedCategories,
            adminState = adminState,
            onSaveGeminiModelId = onSaveGeminiModelId,
            onGenerateCoverForItem = onGenerateCoverForBulkItem,
            onExtractLyricsForItem = onExtractLyricsForBulkItem,
            onUploadAll = { items, catId, perm, publishNow, confirmedNoMusic ->
                onUploadBulkMp3Files(items, catId, perm, publishNow, confirmedNoMusic) {
                    showBulkMp3Dialog = false
                }
            },
            onDismiss = { showBulkMp3Dialog = false },
        )
    }

    if (showBulkMoveDialog) {
        BulkMoveCategoryDialog(
            selectedCount = selectedSongIds.size,
            categories = sortedCategories,
            bulkOp = adminState.bulkOp,
            onDismiss = {
                if (!adminState.bulkOp.active) {
                    showBulkMoveDialog = false
                    onResetBulkOperation()
                }
            },
            onMove = { targetCatId ->
                onBulkMoveSongs(selectedSongIds, targetCatId) {
                    showBulkMoveDialog = false
                    selectedSongIds = emptySet()
                    multiSelectMode = false
                }
            },
        )
    }

    if (showBulkEditDialog) {
        BulkEditSongsDialog(
            selectedCount = selectedSongIds.size,
            categories = sortedCategories,
            bulkOp = adminState.bulkOp,
            onDismiss = {
                if (!adminState.bulkOp.active) {
                    showBulkEditDialog = false
                    onResetBulkOperation()
                }
            },
            onApply = { catId, kw, perm, setNoMusic, setDraft ->
                onBulkEditSongs(selectedSongIds, catId, kw, perm, setNoMusic, setDraft) {
                    showBulkEditDialog = false
                    selectedSongIds = emptySet()
                    multiSelectMode = false
                }
            },
        )
    }

    if (showBulkDeleteDialog) {
        BulkDeleteConfirmDialog(
            selectedCount = selectedSongIds.size,
            bulkOp = adminState.bulkOp,
            onDismiss = {
                if (!adminState.bulkOp.active) {
                    showBulkDeleteDialog = false
                    onResetBulkOperation()
                }
            },
            onConfirm = {
                onBulkDeleteSongs(selectedSongIds) {
                    showBulkDeleteDialog = false
                    selectedSongIds = emptySet()
                    multiSelectMode = false
                }
            },
        )
    }

    editingAnnouncement?.let { initialAnn ->
        AnnouncementEditorDialog(
            initial = initialAnn,
            isNew = isNewAnnouncement,
            onDismiss = { editingAnnouncement = null },
            onSave = { updated ->
                onSaveAnnouncement(updated, isNewAnnouncement) {
                    editingAnnouncement = null
                }
            },
        )
    }
}

private fun futureIsoDateDays(days: Int): String {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    cal.add(Calendar.DAY_OF_YEAR, days)
    val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return fmt.format(cal.time)
}

@Composable
private fun BatchImportDialog(
    categories: List<Category>,
    isImporting: Boolean,
    onDismiss: () -> Unit,
    onImportPlaylist: (String, String?) -> Unit,
    onImportBatchLinks: (String, String?) -> Unit,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    var mode by remember { mutableIntStateOf(0) } // 0 = Playlist RSS, 1 = Multi-line links
    var playlistUrl by remember { mutableStateOf("") }
    var multiLinksText by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf(categories.firstOrNull()?.id) }

    AlertDialog(
        onDismissRequest = { if (!isImporting) onDismiss() },
        containerColor = colors.cardBackground,
        title = {
            Text(
                text = if (strings.language == AppLanguage.AR) {
                    "استيراد كمسودات (بدون مفتاح API)"
                } else {
                    "Import as Drafts (No API Key)"
                },
                color = colors.yellow,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        label = {
                            Text(
                                text = if (strings.language == AppLanguage.AR) "رابط قائمة تشغيل" else "Playlist URL",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.turquoise,
                            selectedLabelColor = NavyDeep,
                            containerColor = colors.cardElevated,
                            labelColor = colors.textSecondary,
                        ),
                        border = null,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    )
                    FilterChip(
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        label = {
                            Text(
                                text = if (strings.language == AppLanguage.AR) "عدة روابط" else "Multiple Links",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.turquoise,
                            selectedLabelColor = NavyDeep,
                            containerColor = colors.cardElevated,
                            labelColor = colors.textSecondary,
                        ),
                        border = null,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    )
                }

                if (mode == 0) {
                    OutlinedTextField(
                        value = playlistUrl,
                        onValueChange = { playlistUrl = it },
                        label = {
                            Text(
                                if (strings.language == AppLanguage.AR) {
                                    "رابط قائمة تشغيل يوتيوب أو list=..."
                                } else {
                                    "YouTube Playlist URL or ID"
                                },
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = if (strings.language == AppLanguage.AR) {
                            "يقرأ القائمة العامة عبر خلاصة يوتيوب الرسمية RSS وتُحفظ كمسودات حتى تؤكد أنها بدون موسيقى."
                        } else {
                            "Reads public playlist feeds without any secret key and saves all entries as drafts."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                } else {
                    OutlinedTextField(
                        value = multiLinksText,
                        onValueChange = { multiLinksText = it },
                        label = {
                            Text(
                                if (strings.language == AppLanguage.AR) {
                                    "ضع رابطاً في كل سطر"
                                } else {
                                    "One YouTube link or ID per line"
                                },
                            )
                        },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Text(
                    text = if (strings.language == AppLanguage.AR) "القسم المستهدف:" else "Target Category:",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = { selectedCategoryId = cat.id },
                            label = { Text(cat.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.yellow,
                                selectedLabelColor = NavyDeep,
                                containerColor = colors.cardElevated,
                                labelColor = colors.textSecondary,
                            ),
                            border = null,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (mode == 0) {
                        onImportPlaylist(playlistUrl, selectedCategoryId)
                    } else {
                        onImportBatchLinks(multiLinksText, selectedCategoryId)
                    }
                },
                enabled = !isImporting && (if (mode == 0) playlistUrl.isNotBlank() else multiLinksText.isNotBlank()),
                colors = ButtonDefaults.buttonColors(containerColor = colors.yellow, contentColor = NavyDeep),
            ) {
                if (isImporting) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NavyDeep)
                } else {
                    Text(
                        text = if (strings.language == AppLanguage.AR) "استيراد كمسودات" else "Import Drafts",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { if (!isImporting) onDismiss() }) {
                Text(strings.cancel, color = colors.textSecondary)
            }
        },
    )
}

@Composable
private fun AnnouncementEditorDialog(
    initial: AppAnnouncement,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (AppAnnouncement) -> Unit,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    var title by remember { mutableStateOf(initial.title) }
    var message by remember { mutableStateOf(initial.message) }
    var expiresAt by remember { mutableStateOf(initial.expiresAt) }
    var active by remember { mutableStateOf(initial.active) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        title = {
            Text(
                text = if (isNew) {
                    if (strings.language == AppLanguage.AR) "إعلان جديد داخل التطبيق" else "New In-App Notice"
                } else {
                    if (strings.language == AppLanguage.AR) "تعديل الإعلان" else "Edit Notice"
                },
                color = colors.yellow,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (strings.language == AppLanguage.AR) "عنوان الإعلان" else "Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text(if (strings.language == AppLanguage.AR) "نص الإعلان" else "Message") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = if (strings.language == AppLanguage.AR) "مدة الانتهاء السريعة:" else "Quick Expiration:",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 3, 7, 30).forEach { days ->
                        FilterChip(
                            selected = false,
                            onClick = { expiresAt = futureIsoDateDays(days) },
                            label = {
                                Text(
                                    if (strings.language == AppLanguage.AR) "+${formatLocalizedDigits(days.toString(), strings.language)}ي" else "+${days}d",
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = colors.cardElevated,
                                labelColor = colors.turquoise,
                            ),
                            border = null,
                        )
                    }
                }
                OutlinedTextField(
                    value = expiresAt,
                    onValueChange = { expiresAt = it },
                    label = { Text(if (strings.language == AppLanguage.AR) "تاريخ الانتهاء (ISO)" else "Expires At (ISO)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (strings.language == AppLanguage.AR) "تفعيل الإعلان" else "Active",
                        color = colors.textPrimary,
                    )
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && message.isNotBlank() && expiresAt.isNotBlank()) {
                        onSave(
                            initial.copy(
                                title = title.trim(),
                                message = message.trim(),
                                expiresAt = expiresAt.trim(),
                                active = active,
                            )
                        )
                    }
                },
                enabled = title.isNotBlank() && message.isNotBlank() && expiresAt.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.yellow, contentColor = NavyDeep),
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

@Composable
private fun AdminStatCard(
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = valueColor,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun AdminLoginContent(
    adminState: AdminUiState,
    isSupabaseConfigured: Boolean,
    onSignIn: (String, String) -> Unit,
    bottomContentPadding: PaddingValues,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + 20.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.cardBackground,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (strings.language == AppLanguage.AR) "تسجيل دخول المشرف" else "Admin Sign In",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.yellow,
                )
                Text(
                    text = if (strings.language == AppLanguage.AR) {
                        "الدخول مسموح فقط للحسابات المسجلة في جدول admins عبر Supabase Auth."
                    } else {
                        "Access is restricted to accounts registered in public.admins via Supabase Auth."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(if (strings.language == AppLanguage.AR) "البريد الإلكتروني" else "Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth().testTag("admin_email_input"),
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(if (strings.language == AppLanguage.AR) "كلمة المرور" else "Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth().testTag("admin_password_input"),
                )

                if (adminState.authError != null) {
                    Text(
                        text = adminState.authError,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.pink,
                    )
                }

                Button(
                    onClick = { onSignIn(email, password) },
                    enabled = !adminState.isAuthenticating && email.isNotBlank() && password.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.yellow, contentColor = NavyDeep),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_login_submit_btn"),
                ) {
                    if (adminState.isAuthenticating) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NavyDeep)
                    } else {
                        Text(
                            text = if (strings.language == AppLanguage.AR) "دخول" else "Sign In",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        if (!isSupabaseConfigured) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.pink.copy(alpha = 0.16f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (strings.language == AppLanguage.AR) {
                            "يلزم إعداد Supabase لتسجيل دخول الأدمن"
                        } else {
                            "Supabase configuration required for admin access"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.pink,
                    )
                    Text(
                        text = if (strings.language == AppLanguage.AR) {
                            "أضف SUPABASE_URL و SUPABASE_ANON_KEY في لوحة Secrets، ثم أنشئ حساب المشرف وأضفه في جدول public.admins."
                        } else {
                            "Configure SUPABASE_URL and SUPABASE_ANON_KEY in Secrets, then add your admin user ID to public.admins."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SongEditorDialog(
    initialSong: Song,
    isNew: Boolean,
    categories: List<Category>,
    adminState: AdminUiState,
    onFetchYouTubeMeta: (String) -> Unit,
    onUploadAudio: (String, ByteArray, String) -> Unit,
    onUploadCover: (String, ByteArray, String) -> Unit,
    onGenerateCover: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    initialSavedGeminiApiKey: String,
    initialSavedGeminiModelId: String,
    onSaveGeminiApiKey: (String) -> Unit,
    onClearGeminiApiKey: () -> Unit,
    onSaveGeminiModelId: (String) -> Unit,
    onResetGeminiModelId: () -> Unit,
    onExtractLyrics: (String, ByteArray?, String?, String?, String, com.example.data.model.LyricsLanguage) -> Unit,
    onDismiss: () -> Unit,
    onSave: (Song) -> Unit,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mediaType by remember { mutableStateOf(initialSong.mediaType) }
    var title by remember { mutableStateOf(initialSong.title) }
    var youtubeInput by remember {
        mutableStateOf(
            if (initialSong.isYouTube && initialSong.youtubeId.isNotBlank()) initialSong.youtubeUrl else ""
        )
    }
    var trackUrl by remember { mutableStateOf(initialSong.trackUrl.orEmpty()) }
    var audioUrl by remember { mutableStateOf(initialSong.audioUrl.orEmpty()) }
    var audioStoragePath by remember { mutableStateOf(initialSong.audioStoragePath.orEmpty()) }
    var pickedAudioBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pickedAudioMime by remember { mutableStateOf<String?>(null) }
    var thumbnailUrl by remember { mutableStateOf(initialSong.thumbnailUrl.orEmpty()) }
    var categoryId by remember { mutableStateOf(initialSong.categoryId ?: categories.firstOrNull()?.id) }
    var keywordsText by remember { mutableStateOf(initialSong.keywords.orEmpty()) }
    var lyricLines by remember {
        mutableStateOf(
            com.example.data.model.SyncedLyricsHelper.parseLyricsLines(
                initialSong.lyrics,
                initialSong.syncedLyrics,
            ),
        )
    }
    var lyricsText by remember {
        mutableStateOf(
            initialSong.lyrics?.takeIf { it.isNotBlank() }
                ?: com.example.data.model.SyncedLyricsHelper.serializeToLyricsText(lyricLines),
        )
    }
    var sourcePermission by remember { mutableStateOf(initialSong.sourcePermission.orEmpty()) }
    var sortOrder by remember { mutableStateOf(initialSong.sortOrder.toString()) }
    var noMusic by remember { mutableStateOf(initialSong.noMusic) }
    var published by remember { mutableStateOf(initialSong.published) }
    var featured by remember { mutableStateOf(initialSong.featured) }
    var localError by remember { mutableStateOf<String?>(null) }

    val defaultYouTubePermission = "قناة النشر الرسمية على يوتيوب - تضمين رسمي بدون موسيقى"

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val fileRead = withContext(Dispatchers.IO) {
                    runCatching {
                        val cr = context.contentResolver
                        var displayName = "nasheed_${System.currentTimeMillis()}.mp3"
                        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                            if (cursor.moveToFirst()) {
                                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                if (idx >= 0) {
                                    displayName = cursor.getString(idx) ?: displayName
                                }
                            }
                        }
                        val mimeType = cr.getType(uri) ?: "audio/mpeg"
                        val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                            ?: error("تعذر قراءة الملف الصوتي")
                        Triple(displayName, bytes, mimeType)
                    }
                }
                fileRead.onSuccess { (fileName, bytes, mimeType) ->
                    if (bytes.size > 48 * 1024 * 1024) {
                        localError = "حجم الملف الصوتي كبير جداً (الحد الأقصى 48 ميجابايت)"
                    } else {
                        if (title.isBlank()) {
                            title = fileName.substringBeforeLast('.').ifBlank { fileName }
                        }
                        pickedAudioBytes = bytes
                        pickedAudioMime = mimeType
                        localError = null
                        onUploadAudio(fileName, bytes, mimeType)
                    }
                }.onFailure { err ->
                    onShowMessage(err.message ?: "تعذر قراءة الملف المختار")
                }
            }
        }
    }

    LaunchedEffect(adminState.fetchedYouTubeMeta) {
        val meta = adminState.fetchedYouTubeMeta ?: return@LaunchedEffect
        if (meta.title.isNotBlank()) title = meta.title
        if (meta.thumbnailUrl.isNotBlank()) thumbnailUrl = meta.thumbnailUrl
        if (meta.authorName.isNotBlank() && sourcePermission.isBlank()) {
            sourcePermission = "قناة: ${meta.authorName} - تضمين رسمي"
        }
    }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val readRes = com.example.data.local.AudioMetadataHelper.readImageFile(
                    context,
                    uri.toString(),
                )
                readRes.onSuccess { (fileName, bytes, mimeType) ->
                    localError = null
                    onUploadCover(fileName, bytes, mimeType)
                }.onFailure { err ->
                    onShowMessage(err.message ?: "تعذر قراءة صورة الغلاف")
                }
            }
        }
    }

    LaunchedEffect(adminState.uploadedAudio) {
        val uploaded = adminState.uploadedAudio ?: return@LaunchedEffect
        audioUrl = uploaded.publicUrl
        audioStoragePath = uploaded.storagePath
        localError = null
    }

    LaunchedEffect(adminState.uploadedCoverUrl) {
        val uploadedCover = adminState.uploadedCoverUrl ?: return@LaunchedEffect
        thumbnailUrl = uploadedCover
        localError = null
    }

    LaunchedEffect(adminState.extractedLyricsNonce) {
        val extracted = adminState.extractedLyricsText ?: return@LaunchedEffect
        if (adminState.extractedLyricsNonce > 0L && extracted.isNotBlank()) {
            lyricsText = extracted
            lyricLines = com.example.data.model.SyncedLyricsHelper.parseFromText(extracted)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        title = {
            Text(
                text = if (isNew) "إضافة نشيد جديد" else "تعديل النشيد",
                color = colors.yellow,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (strings.language == AppLanguage.AR) "نوع المحتوى:" else "Media Type:",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = mediaType == SongMediaType.YOUTUBE,
                        onClick = {
                            mediaType = SongMediaType.YOUTUBE
                            localError = null
                        },
                        label = {
                            Text(
                                text = if (strings.language == AppLanguage.AR) "يوتيوب" else "YouTube",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.turquoise,
                            selectedLabelColor = NavyDeep,
                            containerColor = colors.cardElevated,
                            labelColor = colors.textSecondary,
                        ),
                        border = null,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("editor_type_youtube"),
                    )
                    FilterChip(
                        selected = mediaType == SongMediaType.AUDIO,
                        onClick = {
                            mediaType = SongMediaType.AUDIO
                            if (isNew && sourcePermission == defaultYouTubePermission) {
                                sourcePermission = ""
                            }
                            localError = null
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                text = if (strings.language == AppLanguage.AR) "ملف صوتي" else "Audio File",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.purple,
                            selectedLabelColor = Color.White,
                            containerColor = colors.cardElevated,
                            labelColor = colors.textSecondary,
                        ),
                        border = null,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("editor_type_audio"),
                    )
                    FilterChip(
                        selected = mediaType == SongMediaType.SOUNDCLOUD,
                        onClick = {
                            mediaType = SongMediaType.SOUNDCLOUD
                            localError = null
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Cloud,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = {
                            Text(
                                text = "SoundCloud",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFFF7A00),
                            selectedLabelColor = Color.White,
                            containerColor = colors.cardElevated,
                            labelColor = colors.textSecondary,
                        ),
                        border = null,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("editor_type_soundcloud"),
                    )
                }

                when (mediaType) {
                    SongMediaType.YOUTUBE -> {
                        OutlinedTextField(
                            value = youtubeInput,
                            onValueChange = {
                                youtubeInput = it
                                localError = null
                            },
                            label = { Text("رابط يوتيوب أو معرّف الفيديو (youtube_id)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = { onFetchYouTubeMeta(youtubeInput) },
                            enabled = youtubeInput.isNotBlank() && !adminState.isFetchingYouTubeMeta,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.turquoise, contentColor = NavyDeep),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (adminState.isFetchingYouTubeMeta) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NavyDeep)
                            } else {
                                Text("جلب العنوان والصورة من يوتيوب", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    SongMediaType.SOUNDCLOUD -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFFF7A00).copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "يعمل بالمشغل الرسمي الظاهر لـ SoundCloud فقط داخل WebView بدون تنزيل أو تشغيل في الخلفية.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                        OutlinedTextField(
                            value = trackUrl,
                            onValueChange = {
                                trackUrl = it
                                localError = null
                            },
                            label = { Text("رابط مقطع SoundCloud (track_url) *") },
                            placeholder = { Text("https://soundcloud.com/...") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_soundcloud_url_input"),
                        )
                        OutlinedTextField(
                            value = thumbnailUrl,
                            onValueChange = { thumbnailUrl = it },
                            label = { Text("رابط صورة الغلاف (اختياري)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    SongMediaType.AUDIO -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.purple.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "هذا النوع يعمل في الخلفية عبر Media3 ويمكن تنزيله للاستماع بدون إنترنت. حقل المصدر والإذن إلزامي.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                        Button(
                            onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                            enabled = !adminState.isUploadingAudio,
                            colors = ButtonDefaults.buttonColors(containerColor = colors.purple, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_pick_audio_btn"),
                        ) {
                            if (adminState.isUploadingAudio) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("جاري الرفع إلى Supabase Storage...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("اختيار ورفع ملف صوتي (MP3/M4A)", fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedTextField(
                            value = audioUrl,
                            onValueChange = {
                                audioUrl = it
                                localError = null
                            },
                            label = { Text("رابط الملف الصوتي (audio_url) *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    coverPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                enabled = !adminState.isUploadingCover && !adminState.isGeneratingCover,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_pick_cover_btn"),
                            ) {
                                if (adminState.isUploadingCover) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("جاري الرفع...", maxLines = 1)
                                } else {
                                    Icon(Icons.Rounded.Image, contentDescription = null, tint = colors.turquoise, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("رفع غلاف", color = colors.turquoise, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                            Button(
                                onClick = {
                                    onGenerateCover(title.ifBlank { "نشيد أطفال" })
                                },
                                enabled = !adminState.isGeneratingCover && !adminState.isUploadingCover,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.yellow,
                                    contentColor = NavyDeep,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_generate_cover_btn"),
                            ) {
                                if (adminState.isGeneratingCover) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = NavyDeep,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("جاري الإنشاء...", maxLines = 1)
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("إنشاء صورة", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                        Text(
                            text = "يُنشئ «إنشاء صورة» غلاف أطفال أصلياً عبر Gemini (بدون شخصيات أو شعارات معروفة)، وفي حال التعذر يُصمّم غلافاً ملوناً بالاسم داخل التطبيق.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary,
                        )
                        OutlinedTextField(
                            value = thumbnailUrl,
                            onValueChange = { thumbnailUrl = it },
                            label = { Text("رابط صورة الغلاف (اختياري)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                if (thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = "صورة النشيد",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        localError = null
                    },
                    label = { Text("عنوان النشيد *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("القسم:", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = { categoryId = cat.id },
                            label = { Text(cat.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.yellow,
                                selectedLabelColor = NavyDeep,
                                containerColor = colors.cardElevated,
                                labelColor = colors.textSecondary,
                            ),
                            border = null,
                        )
                    }
                }

                OutlinedTextField(
                    value = sortOrder,
                    onValueChange = { sortOrder = it.filter { c -> c.isDigit() } },
                    label = { Text("الترتيب (sort_order)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = keywordsText,
                    onValueChange = { keywordsText = it },
                    label = { Text("الكلمات المفتاحية (keywords)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                LyricsEditorSection(
                    mediaType = mediaType,
                    audioUrl = audioUrl,
                    hasLocalAudioBytes = pickedAudioBytes != null,
                    lyricsText = lyricsText,
                    onLyricsTextChange = { lyricsText = it },
                    lyricLines = lyricLines,
                    onLyricLinesChange = { lyricLines = it },
                    durationSecondsHint = initialSong.localDurationSeconds,
                    adminState = adminState,
                    initialSavedGeminiApiKey = initialSavedGeminiApiKey,
                    initialSavedGeminiModelId = initialSavedGeminiModelId,
                    onSaveGeminiApiKey = onSaveGeminiApiKey,
                    onClearGeminiApiKey = onClearGeminiApiKey,
                    onSaveGeminiModelId = onSaveGeminiModelId,
                    onResetGeminiModelId = onResetGeminiModelId,
                    onExtractLyrics = { apiKey, url, modelId, language ->
                        onExtractLyrics(apiKey, pickedAudioBytes, pickedAudioMime, url.ifBlank { null }, modelId, language)
                    },
                )

                OutlinedTextField(
                    value = sourcePermission,
                    onValueChange = {
                        sourcePermission = it
                        localError = null
                    },
                    label = {
                        Text(
                            if (mediaType == SongMediaType.AUDIO) {
                                "المصدر والإذن (source_permission) * إلزامي"
                            } else {
                                "المصدر والإذن (source_permission)"
                            },
                        )
                    },
                    isError = mediaType == SongMediaType.AUDIO && sourcePermission.isBlank(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_source_permission_input"),
                )

                // Mandatory no_music confirmation before publishing
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.cardElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val next = !noMusic
                            noMusic = next
                            if (!next) published = false
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = noMusic,
                            onCheckedChange = {
                                noMusic = it
                                if (!it) published = false
                            },
                        )
                        Text(
                            text = "أؤكد أن هذا النشيد بدون موسيقى (no_music)",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("الحالة: ${if (published) "منشور" else "مسودة"}", color = colors.textPrimary)
                        if (!noMusic) {
                            Text(
                                text = "يتطلب تأكيد أنه بدون موسيقى قبل النشر",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.pink,
                            )
                        }
                    }
                    Switch(
                        checked = published,
                        onCheckedChange = { wantPublish ->
                            if (wantPublish && !noMusic) {
                                localError = "يجب تأكيد أنه بدون موسيقى أولاً قبل النشر"
                            } else {
                                published = wantPublish
                                localError = null
                            }
                        },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("تعيين كـ نشيد اليوم (featured)", color = colors.textPrimary)
                    Switch(checked = featured, onCheckedChange = { featured = it })
                }

                if (localError != null) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.pink,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val vid = when (mediaType) {
                        SongMediaType.YOUTUBE -> {
                            val extracted = YouTubeHelper.extractVideoId(youtubeInput)
                            if (extracted == null) {
                                localError = "يرجى إدخال رابط يوتيوب أو معرّف صحيح"
                                return@Button
                            }
                            extracted
                        }
                        SongMediaType.SOUNDCLOUD -> {
                            if (trackUrl.isBlank() || !isValidSoundCloudUrl(trackUrl)) {
                                localError = "يرجى إدخال رابط SoundCloud صحيح"
                                return@Button
                            }
                            ""
                        }
                        SongMediaType.AUDIO -> {
                            if (audioUrl.isBlank()) {
                                localError = "يرجى رفع ملف صوتي أو إدخال رابط الصوت"
                                return@Button
                            }
                            if (sourcePermission.isBlank()) {
                                localError = "حقل المصدر والإذن (source_permission) إلزامي للملفات الصوتية"
                                return@Button
                            }
                            ""
                        }
                    }
                    if (title.isBlank()) {
                        localError = "يرجى إدخال عنوان النشيد"
                        return@Button
                    }
                    if (published && !noMusic) {
                        localError = "لا يمكن نشر النشيد قبل تأكيد خلوه من الموسيقى"
                        return@Button
                    }

                    onSave(
                        initialSong.copy(
                            categoryId = categoryId,
                            title = title.trim(),
                            mediaType = mediaType,
                            source = mediaType.rawValue,
                            youtubeId = vid,
                            trackUrl = if (mediaType == SongMediaType.SOUNDCLOUD) trackUrl.trim() else null,
                            audioUrl = if (mediaType == SongMediaType.AUDIO) audioUrl.trim() else null,
                            audioStoragePath = if (mediaType == SongMediaType.AUDIO) audioStoragePath.trim().ifBlank { null } else null,
                            thumbnailUrl = if (mediaType == SongMediaType.YOUTUBE) {
                                thumbnailUrl.ifBlank { YouTubeHelper.defaultThumbnailUrl(vid) }
                            } else {
                                thumbnailUrl.trim().ifBlank { null }
                            },
                            keywords = keywordsText.trim().ifBlank { null },
                            lyrics = if (lyricLines.isNotEmpty()) {
                                com.example.data.model.SyncedLyricsHelper.serializeToLyricsText(lyricLines)
                                    .ifBlank { lyricsText.trim().ifBlank { null } }
                            } else {
                                lyricsText.trim().ifBlank { null }
                            },
                            syncedLyrics = com.example.data.model.SyncedLyricsHelper.serializeToSyncedJson(lyricLines),
                            sourcePermission = sourcePermission.trim().ifBlank { null },
                            sortOrder = sortOrder.toIntOrNull() ?: 0,
                            noMusic = noMusic,
                            published = published,
                            featured = featured,
                        )
                    )
                },
                enabled = !adminState.isSaving && !adminState.isUploadingAudio,
                colors = ButtonDefaults.buttonColors(containerColor = colors.yellow, contentColor = NavyDeep),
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

@Composable
private fun CategoryEditorDialog(
    initialCategory: Category,
    isNew: Boolean,
    isSaving: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSave: (Category) -> Unit,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(initialCategory.name) }
    var colorHex by remember { mutableStateOf(initialCategory.resolvedColorHex) }
    var sortOrder by remember { mutableStateOf(initialCategory.sortOrder.toString()) }
    var localError by remember { mutableStateOf<String?>(null) }
    val colorOptions = listOf(
        "#3DD6D0",
        "#FFC93C",
        "#FF5D8F",
        "#9B7BFF",
        "#4CD97B",
        "#FF8C42",
        "#58A6FF",
    )

    fun normalizeDigits(raw: String): String = buildString {
        raw.forEach { ch ->
            when (ch) {
                in '٠'..'٩' -> append(('0' + (ch - '٠')))
                in '۰'..'۹' -> append(('0' + (ch - '۰')))
                in '0'..'9' -> append(ch)
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = colors.cardBackground,
        title = {
            Text(
                text = if (isNew) {
                    if (strings.language == AppLanguage.AR) "إضافة قسم جديد" else "Add Category"
                } else {
                    if (strings.language == AppLanguage.AR) "تعديل القسم" else "Edit Category"
                },
                color = colors.yellow,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        localError = null
                    },
                    label = { Text(if (strings.language == AppLanguage.AR) "اسم القسم" else "Category Name") },
                    singleLine = true,
                    enabled = !isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_name_input"),
                )
                OutlinedTextField(
                    value = sortOrder,
                    onValueChange = { sortOrder = normalizeDigits(it).take(5) },
                    label = { Text(if (strings.language == AppLanguage.AR) "الترتيب (sort_order)" else "Sort Order") },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_sort_input"),
                )
                Text(
                    text = if (strings.language == AppLanguage.AR) "لون البطاقة:" else "Card Color:",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    colorOptions.forEach { hex ->
                        val c = parseHexColor(hex, colors.turquoise)
                        val selected = colorHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(c)
                                .clickable(enabled = !isSaving) { colorHex = hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Text("✓", color = NavyDeep, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                val shownError = localError ?: errorMessage
                if (!shownError.isNullOrBlank()) {
                    Text(
                        text = shownError,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.pink,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isBlank()) {
                        localError = if (strings.language == AppLanguage.AR) "يرجى إدخال اسم القسم" else "Please enter a category name"
                    } else {
                        val parsedOrder = normalizeDigits(sortOrder).toIntOrNull() ?: 0
                        onSave(
                            initialCategory.copy(
                                name = trimmed,
                                color = colorHex,
                                sortOrder = parsedOrder,
                            )
                        )
                    }
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = colors.yellow, contentColor = NavyDeep),
                modifier = Modifier.testTag("category_save_btn"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = NavyDeep,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(strings.save, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(strings.cancel, color = colors.textSecondary)
            }
        },
    )
}
