package com.example.ui.screens

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlaylistAdd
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppAnnouncement
import com.example.data.model.AppLanguage
import com.example.data.model.Category
import com.example.data.model.Song
import com.example.data.model.SongMediaType
import com.example.data.network.YouTubeHelper
import com.example.ui.AdminUiState
import com.example.ui.CatalogUiState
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
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val isAuthorized = adminState.session != null

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Songs, 1=Categories, 2=Reports, 3=Announcements
    var editingSong by remember { mutableStateOf<Song?>(null) }
    var isNewSong by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var isNewCategory by remember { mutableStateOf(false) }
    var showBatchImportDialog by remember { mutableStateOf(false) }
    var editingAnnouncement by remember { mutableStateOf<AppAnnouncement?>(null) }
    var isNewAnnouncement by remember { mutableStateOf(false) }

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

        val songsList = catalog.allAdminSongs.ifEmpty { catalog.publishedSongs }
        val draftsCount = songsList.count { !it.published }
        val topPlayedSongs = remember(songsList) {
            songsList.sortedByDescending { it.playCount }.take(5)
        }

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

            // 3 Stat Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AdminStatCard(
                        value = formatLocalizedDigits(songsList.size.toString(), strings.language),
                        label = if (strings.language == AppLanguage.AR) "الأناشيد" else "Songs",
                        valueColor = colors.turquoise,
                        modifier = Modifier.weight(1f),
                    )
                    AdminStatCard(
                        value = formatLocalizedDigits(catalog.categories.size.toString(), strings.language),
                        label = if (strings.language == AppLanguage.AR) "الأقسام" else "Categories",
                        valueColor = colors.yellow,
                        modifier = Modifier.weight(1f),
                    )
                    AdminStatCard(
                        value = formatLocalizedDigits(draftsCount.toString(), strings.language),
                        label = if (strings.language == AppLanguage.AR) "المسودات" else "Drafts",
                        valueColor = colors.pink,
                        modifier = Modifier.weight(1f),
                    )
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
                                Column {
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
                            }
                            topPlayedSongs.forEachIndexed { idx, s ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${formatLocalizedDigits((idx + 1).toString(), strings.language)}. ${s.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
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
                            categoryId = catalog.categories.firstOrNull()?.id,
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
                            text = if (strings.language == AppLanguage.AR) "استيراد قائمة/روابط" else "Batch Import",
                            color = colors.turquoise,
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
                    items(songsList, key = { it.id }) { song ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.cardBackground,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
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
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (song.published) NavyDeep else Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = song.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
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

                1 -> {
                    item {
                        OutlinedButton(
                            onClick = {
                                isNewCategory = true
                                editingCategory = Category(
                                    id = "",
                                    name = "",
                                    color = "#3DD6D0",
                                    sortOrder = catalog.categories.size + 1,
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.turquoise)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (strings.language == AppLanguage.AR) "إضافة قسم جديد" else "Add Category",
                                color = colors.turquoise,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    items(catalog.categories, key = { it.id }) { cat ->
                        val catColor = parseHexColor(cat.resolvedColorHex, colors.turquoise)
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
                                        text = "${if (strings.language == AppLanguage.AR) "ترتيب:" else "Order:"} ${formatLocalizedDigits(cat.sortOrder.toString(), strings.language)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                    )
                                }
                                IconButton(onClick = {
                                    isNewCategory = false
                                    editingCategory = cat
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit Category", tint = colors.turquoise)
                                }
                                IconButton(onClick = { onDeleteCategory(cat.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete Category", tint = colors.pink)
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
            categories = catalog.categories,
            adminState = adminState,
            onFetchYouTubeMeta = onFetchYouTubeMeta,
            onUploadAudio = onUploadAudio,
            onShowMessage = onShowMessage,
            onDismiss = { editingSong = null },
            onSave = { updated ->
                onSaveSong(updated, isNewSong) {
                    editingSong = null
                }
            },
        )
    }

    editingCategory?.let { initialCat ->
        CategoryEditorDialog(
            initialCategory = initialCat,
            isNew = isNewCategory,
            onDismiss = { editingCategory = null },
            onSave = { updated ->
                onSaveCategory(updated, isNewCategory) {
                    editingCategory = null
                }
            },
        )
    }

    if (showBatchImportDialog) {
        BatchImportDialog(
            categories = catalog.categories,
            isImporting = adminState.isImportingBatch,
            onDismiss = { showBatchImportDialog = false },
            onImportPlaylist = { url, catId ->
                onImportPlaylist(url, catId) {
                    showBatchImportDialog = false
                }
            },
            onImportBatchLinks = { lines, catId ->
                onImportBatchLinks(lines, catId) {
                    showBatchImportDialog = false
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
    onShowMessage: (String) -> Unit,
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
            if (initialSong.youtubeId.isNotBlank()) initialSong.youtubeUrl else ""
        )
    }
    var audioUrl by remember { mutableStateOf(initialSong.audioUrl.orEmpty()) }
    var audioStoragePath by remember { mutableStateOf(initialSong.audioStoragePath.orEmpty()) }
    var thumbnailUrl by remember { mutableStateOf(initialSong.thumbnailUrl.orEmpty()) }
    var categoryId by remember { mutableStateOf(initialSong.categoryId ?: categories.firstOrNull()?.id) }
    var keywordsText by remember { mutableStateOf(initialSong.keywords.orEmpty()) }
    var lyricsText by remember { mutableStateOf(initialSong.lyrics.orEmpty()) }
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

    LaunchedEffect(adminState.uploadedAudio) {
        val uploaded = adminState.uploadedAudio ?: return@LaunchedEffect
        audioUrl = uploaded.publicUrl
        audioStoragePath = uploaded.storagePath
        localError = null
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
                    modifier = Modifier.fillMaxWidth(),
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
                                overflow = TextOverflow.Ellipsis,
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
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("editor_type_audio"),
                    )
                }

                if (mediaType == SongMediaType.YOUTUBE) {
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
                } else {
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
                    OutlinedTextField(
                        value = thumbnailUrl,
                        onValueChange = { thumbnailUrl = it },
                        label = { Text("رابط صورة الغلاف (اختياري)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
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

                OutlinedTextField(
                    value = lyricsText,
                    onValueChange = { lyricsText = it },
                    label = { Text("كلمات النشيد (lyrics - اختياري)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_lyrics_input"),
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
                    val vid = if (mediaType == SongMediaType.YOUTUBE) {
                        val extracted = YouTubeHelper.extractVideoId(youtubeInput)
                        if (extracted == null) {
                            localError = "يرجى إدخال رابط يوتيوب أو معرّف صحيح"
                            return@Button
                        }
                        extracted
                    } else {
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
                            youtubeId = vid,
                            audioUrl = if (mediaType == SongMediaType.AUDIO) audioUrl.trim() else null,
                            audioStoragePath = if (mediaType == SongMediaType.AUDIO) audioStoragePath.trim().ifBlank { null } else null,
                            thumbnailUrl = if (mediaType == SongMediaType.YOUTUBE) {
                                thumbnailUrl.ifBlank { YouTubeHelper.defaultThumbnailUrl(vid) }
                            } else {
                                thumbnailUrl.trim().ifBlank { null }
                            },
                            keywords = keywordsText.trim().ifBlank { null },
                            lyrics = lyricsText.trim().ifBlank { null },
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
    onDismiss: () -> Unit,
    onSave: (Category) -> Unit,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf(initialCategory.name) }
    var colorHex by remember { mutableStateOf(initialCategory.resolvedColorHex) }
    var sortOrder by remember { mutableStateOf(initialCategory.sortOrder.toString()) }
    val colorOptions = listOf("#3DD6D0", "#FFC93C", "#FF5D8F", "#9B7BFF")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        title = {
            Text(if (isNew) "إضافة قسم جديد" else "تعديل القسم", color = colors.yellow)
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
                    onValueChange = { name = it },
                    label = { Text("اسم القسم") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = sortOrder,
                    onValueChange = { sortOrder = it.filter { c -> c.isDigit() } },
                    label = { Text("الترتيب") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("لون البطاقة:", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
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
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Text("✓", color = NavyDeep, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            initialCategory.copy(
                                name = name.trim(),
                                color = colorHex,
                                sortOrder = sortOrder.toIntOrNull() ?: 0,
                            )
                        )
                    }
                },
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
