package com.example.ui.screens

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.data.local.AudioMetadataHelper
import com.example.data.model.AppLanguage
import com.example.data.model.BulkMp3Item
import com.example.data.model.Category
import com.example.data.model.LyricsLanguage
import com.example.data.model.SoundCloudTrackPreview
import com.example.data.model.formatDuration
import com.example.data.network.SoundCloudPlaylistHelper
import com.example.ui.AdminUiState
import com.example.ui.components.isValidSoundCloudUrl
import com.example.ui.components.normalizeSoundCloudUrl
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NavyDeep
import kotlinx.coroutines.launch

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SoundCloudPlaylistImportDialog(
    categories: List<Category>,
    existingNormalizedTrackUrls: Set<String>,
    adminState: AdminUiState,
    onImportDrafts: (List<SoundCloudTrackPreview>, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()

    var playlistUrl by remember { mutableStateOf("") }
    var resolvedScanUrl by remember { mutableStateOf<String?>(null) }
    var isScanning by remember { mutableStateOf(false) }
    var scanLoadedCount by remember { mutableIntStateOf(0) }
    var scanTotalCount by remember { mutableIntStateOf(0) }
    var scanError by remember { mutableStateOf<String?>(null) }
    var previewTracks by remember { mutableStateOf<List<SoundCloudTrackPreview>>(emptyList()) }
    var selectedCategoryId by remember(categories) { mutableStateOf(categories.firstOrNull()?.id) }

    val selectableCount = previewTracks.count { !it.isDuplicate }
    val selectedCount = previewTracks.count { !it.isDuplicate && it.isSelected }
    val duplicateCount = previewTracks.count { it.isDuplicate }
    val allSelected = selectableCount > 0 && selectedCount == selectableCount

    val isBusy = isScanning || adminState.isImportingSoundCloud

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = colors.cardBackground,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Cloud,
                    contentDescription = null,
                    tint = Color(0xFFFF7A00),
                )
                Text(
                    text = if (strings.language == AppLanguage.AR) "استيراد قائمة SoundCloud" else "Import SoundCloud Playlist",
                    color = colors.yellow,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (strings.language == AppLanguage.AR) {
                        "ألصق رابط قائمة تشغيل SoundCloud لجلب كل المقاطع عبر SoundCloud Widget API الرسمي (getSounds) مع الاسم الكامل والصورة والرابط، وحفظها كمسودات بدون تنزيل أو استخراج الصوت."
                    } else {
                        "Paste a SoundCloud playlist URL to load all tracks via the official Widget API (getSounds) with full title, artwork, and link. Saved as drafts with official embed playback only."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )

                OutlinedTextField(
                    value = playlistUrl,
                    onValueChange = {
                        playlistUrl = it
                        scanError = null
                    },
                    label = {
                        Text(if (strings.language == AppLanguage.AR) "رابط قائمة SoundCloud" else "SoundCloud Playlist URL")
                    },
                    placeholder = { Text("https://soundcloud.com/.../sets/...") },
                    singleLine = true,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sc_playlist_url_input"),
                )

                Button(
                    onClick = {
                        val trimmed = playlistUrl.trim()
                        if (!isValidSoundCloudUrl(trimmed)) {
                            scanError = "يرجى إدخال رابط SoundCloud صحيح"
                            return@Button
                        }
                        scanError = null
                        scanLoadedCount = 0
                        scanTotalCount = 0
                        previewTracks = emptyList()
                        isScanning = true
                        resolvedScanUrl = null
                        scope.launch {
                            val resolved = SoundCloudPlaylistHelper.resolvePlaylistUrl(trimmed)
                            if (resolved.isSuccess) {
                                resolvedScanUrl = resolved.getOrThrow()
                            } else {
                                isScanning = false
                                scanError = resolved.exceptionOrNull()?.message ?: "الرابط غير صالح"
                            }
                        }
                    },
                    enabled = !isBusy && playlistUrl.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF7A00),
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("sc_fetch_playlist_btn"),
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (scanTotalCount > 0) {
                                "جاري اكتمال بيانات المقاطع ($scanLoadedCount / $scanTotalCount)..."
                            } else {
                                "جاري قراءة القائمة من SoundCloud..."
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    } else {
                        Text(
                            text = if (strings.language == AppLanguage.AR) "جلب المقاطع (getSounds)" else "Load Tracks (getSounds)",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // Official Widget API scanner WebView (kept visually compact while hydrating metadata)
                val activeUrl = resolvedScanUrl
                if (isScanning && activeUrl != null) {
                    var scannerWebView by remember(activeUrl) { mutableStateOf<WebView?>(null) }
                    DisposableEffect(activeUrl) {
                        onDispose {
                            scannerWebView?.apply {
                                stopLoading()
                                destroy()
                            }
                            scannerWebView = null
                        }
                    }
                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .alpha(0.95f),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    mediaPlaybackRequiresUserGesture = true
                                    allowFileAccess = false
                                    allowContentAccess = false
                                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                }
                                webChromeClient = WebChromeClient()
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?,
                                    ): Boolean {
                                        val host = request?.url?.host?.lowercase().orEmpty()
                                        val allowed = host == "soundcloud.com" ||
                                            host.endsWith(".soundcloud.com") ||
                                            host.endsWith(".sndcdn.com") ||
                                            host == "sndcdn.com" ||
                                            host == "anasheed.app"
                                        return !allowed
                                    }
                                }
                                addJavascriptInterface(
                                    object {
                                        @JavascriptInterface
                                        fun onProgress(loaded: Int, total: Int) {
                                            post {
                                                scanLoadedCount = loaded
                                                scanTotalCount = total
                                            }
                                        }

                                        @JavascriptInterface
                                        fun onComplete(rawJson: String) {
                                            post {
                                                val parsed = SoundCloudPlaylistHelper.parseWidgetSoundsJson(
                                                    rawJson = rawJson,
                                                    existingNormalizedTrackUrls = existingNormalizedTrackUrls,
                                                )
                                                previewTracks = parsed
                                                isScanning = false
                                                resolvedScanUrl = null
                                                if (parsed.isEmpty()) {
                                                    scanError = "لم يتم العثور على مقاطع مكتملة البيانات"
                                                }
                                            }
                                        }

                                        @JavascriptInterface
                                        fun onError(msg: String) {
                                            post {
                                                isScanning = false
                                                resolvedScanUrl = null
                                                scanError = msg.ifBlank { "تعذر قراءة قائمة SoundCloud" }
                                            }
                                        }
                                    },
                                    "SCScannerBridge",
                                )
                                val html = SoundCloudPlaylistHelper.buildWidgetScannerHtml(activeUrl)
                                loadDataWithBaseURL(
                                    "https://anasheed.app/",
                                    html,
                                    "text/html",
                                    "UTF-8",
                                    null,
                                )
                                scannerWebView = this
                            }
                        },
                    )
                }

                if (!scanError.isNullOrBlank()) {
                    Text(
                        text = scanError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.pink,
                    )
                }

                if (previewTracks.isNotEmpty()) {
                    // Target category selector
                    Text(
                        text = if (strings.language == AppLanguage.AR) "القسم المستهدف:" else "Target Category:",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.turquoise,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.id,
                                onClick = { selectedCategoryId = cat.id },
                                label = { Text(cat.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.turquoise,
                                    selectedLabelColor = NavyDeep,
                                    containerColor = colors.cardElevated,
                                    labelColor = colors.textSecondary,
                                ),
                                border = null,
                            )
                        }
                    }

                    // Summary & Select All
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "المقاطع: ${previewTracks.size} (محدد: $selectedCount)",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            if (duplicateCount > 0) {
                                Text(
                                    text = "تم تجاهل $duplicateCount مقطع مكرر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.yellow,
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                val next = !allSelected
                                previewTracks = previewTracks.map { t ->
                                    if (t.isDuplicate) t else t.copy(isSelected = next)
                                }
                            },
                            enabled = selectableCount > 0,
                        ) {
                            Text(
                                text = if (allSelected) "إلغاء تحديد الكل" else "تحديد الكل",
                                color = colors.turquoise,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    // Preview list with full untruncated titles and artwork
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        previewTracks.forEach { track ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (track.isDuplicate) {
                                    colors.cardElevated.copy(alpha = 0.5f)
                                } else {
                                    colors.cardElevated
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !track.isDuplicate && !isBusy) {
                                        previewTracks = previewTracks.map {
                                            if (it.id == track.id) it.copy(isSelected = !it.isSelected) else it
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Checkbox(
                                        checked = !track.isDuplicate && track.isSelected,
                                        enabled = !track.isDuplicate && !isBusy,
                                        onCheckedChange = { checked ->
                                            previewTracks = previewTracks.map {
                                                if (it.id == track.id) it.copy(isSelected = checked) else it
                                            }
                                        },
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFFFF7A00).copy(alpha = 0.25f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (track.artworkUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = track.artworkUrl,
                                                contentDescription = track.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Cloud,
                                                contentDescription = null,
                                                tint = Color(0xFFFF7A00),
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (track.isDuplicate) colors.textSecondary else colors.textPrimary,
                                            softWrap = true,
                                        )
                                        Text(
                                            text = buildString {
                                                if (track.durationMs > 0L) {
                                                    append(formatDuration((track.durationMs / 1000L).toInt()))
                                                    append(" • ")
                                                }
                                                append(normalizeSoundCloudUrl(track.trackUrl))
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.textSecondary,
                                            softWrap = true,
                                        )
                                        if (track.isDuplicate) {
                                            Text(
                                                text = "مكرر — تم التجاهل",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.yellow,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onImportDrafts(previewTracks, selectedCategoryId)
                },
                enabled = !isBusy && selectedCount > 0,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.yellow,
                    contentColor = NavyDeep,
                ),
                modifier = Modifier.testTag("sc_save_drafts_btn"),
            ) {
                if (adminState.isImportingSoundCloud) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = NavyDeep,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = if (selectedCount > 0) "حفظ ($selectedCount) كمسودات" else "حفظ كمسودات",
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(strings.cancel, color = colors.textSecondary)
            }
        },
    )
}

@Composable
fun BulkMp3UploadDialog(
    categories: List<Category>,
    adminState: AdminUiState,
    onSaveGeminiModelId: (String) -> Unit = {},
    onGenerateCoverForItem: suspend (String) -> Result<String> = {
        Result.failure(IllegalStateException("غير مهيأ"))
    },
    onExtractLyricsForItem: suspend (BulkMp3Item, LyricsLanguage) -> Result<String> = { _, _ ->
        Result.failure(IllegalStateException("غير مهيأ"))
    },
    onUploadAll: (
        items: List<BulkMp3Item>,
        categoryId: String?,
        sourcePermission: String,
        publishNow: Boolean,
        confirmedNoMusic: Boolean,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalAppColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedItems by remember { mutableStateOf<List<BulkMp3Item>>(emptyList()) }
    var sharedCoverUri by remember { mutableStateOf<String?>(null) }
    var activeCoverTargetId by remember { mutableStateOf<String?>(null) }
    var generatingCoverItemId by remember { mutableStateOf<String?>(null) }
    var extractingItemId by remember { mutableStateOf<String?>(null) }
    var itemErrors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var isReadingMeta by remember { mutableStateOf(false) }
    var selectedCategoryId by remember(categories) { mutableStateOf(categories.firstOrNull()?.id) }
    var sourcePermission by remember { mutableStateOf("") }
    var geminiModelInput by remember(adminState.geminiModelId) { mutableStateOf(adminState.geminiModelId) }
    var selectedLyricsLanguage by remember { mutableStateOf(LyricsLanguage.BOTH) }
    var publishNow by remember { mutableStateOf(false) }
    var confirmedNoMusic by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val multiAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            isReadingMeta = true
            localError = null
            scope.launch {
                val extracted = uris.map { uri ->
                    AudioMetadataHelper.extractBulkItem(context, uri).copy(
                        coverUriString = sharedCoverUri,
                    )
                }
                val existingUris = selectedItems.map { it.uriString }.toSet()
                selectedItems = selectedItems + extracted.filterNot { it.uriString in existingUris }
                isReadingMeta = false
            }
        }
    }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val uriStr = uri.toString()
            val targetId = activeCoverTargetId
            if (targetId == null) {
                sharedCoverUri = uriStr
                selectedItems = selectedItems.map { it.copy(coverUriString = uriStr) }
            } else {
                selectedItems = selectedItems.map {
                    if (it.id == targetId) it.copy(coverUriString = uriStr) else it
                }
            }
        }
        activeCoverTargetId = null
    }

    val isBusy = isReadingMeta || adminState.isUploadingBulkMp3 || extractingItemId != null || generatingCoverItemId != null

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = colors.cardBackground,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AudioFile,
                    contentDescription = null,
                    tint = colors.purple,
                )
                Text(
                    text = if (strings.language == AppLanguage.AR) "رفع عدة ملفات MP3" else "Bulk MP3 Upload",
                    color = colors.yellow,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (strings.language == AppLanguage.AR) {
                        "اختر عدة ملفات MP3 دفعة واحدة لرفعها إلى Supabase Storage. يتم قراءة اسم النشيد تلقائياً من بيانات الملف (ID3) أو اسم الملف ويمكنك تعديله قبل الرفع. تعمل الملفات في الخلفية عبر Media3."
                    } else {
                        "Pick multiple MP3 files to upload to Supabase Storage. Titles are read automatically from file metadata (ID3) and play in background via Media3."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )

                OutlinedButton(
                    onClick = { multiAudioPicker.launch(arrayOf("audio/mpeg", "audio/mp3", "audio/*")) },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("bulk_mp3_pick_btn"),
                ) {
                    if (isReadingMeta) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("جاري قراءة بيانات الملفات...")
                    } else {
                        Icon(Icons.Rounded.Upload, contentDescription = null, tint = colors.purple)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (selectedItems.isEmpty()) "اختيار ملفات MP3" else "إضافة ملفات أخرى (${selectedItems.size})",
                            color = colors.purple,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // Optional shared cover art picker (zero-permission Photo Picker)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            activeCoverTargetId = null
                            coverPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("bulk_mp3_shared_cover_btn"),
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = colors.turquoise)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (sharedCoverUri == null) "غلاف مشترك (اختياري)" else "تغيير الغلاف المشترك",
                            color = colors.turquoise,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (sharedCoverUri != null) {
                        AsyncImage(
                            model = sharedCoverUri,
                            contentDescription = "الغلاف المشترك",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                        IconButton(
                            onClick = {
                                val old = sharedCoverUri
                                sharedCoverUri = null
                                selectedItems = selectedItems.map {
                                    if (it.coverUriString == old) it.copy(coverUriString = null) else it
                                }
                            },
                            enabled = !isBusy,
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "إزالة الغلاف", tint = colors.pink)
                        }
                    }
                }

                // Target category chips
                Text(
                    text = if (strings.language == AppLanguage.AR) "القسم:" else "Category:",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.turquoise,
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = { selectedCategoryId = cat.id },
                            label = { Text(cat.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.turquoise,
                                selectedLabelColor = NavyDeep,
                                containerColor = colors.cardElevated,
                                labelColor = colors.textSecondary,
                            ),
                            border = null,
                        )
                    }
                }

                OutlinedTextField(
                    value = sourcePermission,
                    onValueChange = {
                        sourcePermission = it
                        localError = null
                    },
                    label = {
                        Text(if (strings.language == AppLanguage.AR) "المصدر والإذن (إلزامي)" else "Source & Permission (Required)")
                    },
                    placeholder = { Text("مثال: إذن رسمي من المنشد / القناة") },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bulk_mp3_permission_input"),
                )

                if (adminState.hasSavedGeminiApiKey) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = geminiModelInput,
                            onValueChange = { geminiModelInput = it },
                            label = { Text("موديل Gemini لكتابة الكلمات") },
                            placeholder = { Text(com.example.data.network.GeminiLyricsHelper.DEFAULT_MODEL_ID) },
                            singleLine = true,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bulk_mp3_gemini_model_input"),
                        )
                        OutlinedButton(
                            onClick = { onSaveGeminiModelId(geminiModelInput) },
                            enabled = !isBusy && geminiModelInput.isNotBlank(),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("حفظ")
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LyricsLanguage.entries.forEach { lang ->
                            val selected = selectedLyricsLanguage == lang
                            FilterChip(
                                selected = selected,
                                onClick = { selectedLyricsLanguage = lang },
                                enabled = !isBusy,
                                label = {
                                    Text(
                                        text = lang.labelAr,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.yellow,
                                    selectedLabelColor = NavyDeep,
                                    containerColor = colors.cardElevated,
                                    labelColor = colors.textSecondary,
                                ),
                                border = null,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("bulk_lyrics_lang_${lang.name}"),
                            )
                        }
                    }
                }

                // Optional direct publish check (strictly requires no-music confirmation)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (strings.language == AppLanguage.AR) "أؤكد أن جميع الملفات بدون موسيقى" else "Confirm all files are music-free",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = confirmedNoMusic,
                        enabled = !isBusy,
                        onCheckedChange = {
                            confirmedNoMusic = it
                            if (!it) publishNow = false
                        },
                    )
                }
                if (confirmedNoMusic) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (strings.language == AppLanguage.AR) "نشر مباشرة بعد الرفع (وإلا كمسودات)" else "Publish immediately after upload",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.turquoise,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = publishNow,
                            enabled = !isBusy,
                            onCheckedChange = { publishNow = it },
                        )
                    }
                }

                if (selectedItems.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        selectedItems.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.cardElevated,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        OutlinedTextField(
                                            value = item.title,
                                            onValueChange = { updatedTitle ->
                                                selectedItems = selectedItems.map {
                                                    if (it.id == item.id) it.copy(title = updatedTitle) else it
                                                }
                                            },
                                            label = { Text("عنوان النشيد") },
                                            singleLine = true,
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = {
                                                selectedItems = selectedItems.filterNot { it.id == item.id }
                                            },
                                            enabled = !isBusy,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "إزالة",
                                                tint = colors.pink,
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${item.originalFileName} • ${formatDuration(item.durationSeconds)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary,
                                    )
                                    // Per-item cover thumbnail + pick / AI generate / AI lyrics actions
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (!item.coverUriString.isNullOrBlank()) {
                                            AsyncImage(
                                                model = item.coverUriString,
                                                contentDescription = "غلاف ${item.title}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(RoundedCornerShape(8.dp)),
                                            )
                                        }
                                        TextButton(
                                            onClick = {
                                                activeCoverTargetId = item.id
                                                coverPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                                )
                                            },
                                            enabled = !isBusy,
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Image,
                                                contentDescription = null,
                                                tint = colors.turquoise,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (item.coverUriString.isNullOrBlank()) "صورة غلاف" else "تغيير الغلاف",
                                                color = colors.turquoise,
                                            )
                                        }
                                        val isGeneratingCoverThis = generatingCoverItemId == item.id
                                        TextButton(
                                            onClick = {
                                                generatingCoverItemId = item.id
                                                itemErrors = itemErrors - item.id
                                                scope.launch {
                                                    val res = onGenerateCoverForItem(item.title)
                                                    if (res.isSuccess) {
                                                        val uriStr = res.getOrThrow()
                                                        selectedItems = selectedItems.map {
                                                            if (it.id == item.id) it.copy(coverUriString = uriStr) else it
                                                        }
                                                    } else {
                                                        itemErrors = itemErrors + (
                                                            item.id to (res.exceptionOrNull()?.message ?: "تعذر إنشاء صورة الغلاف")
                                                        )
                                                    }
                                                    generatingCoverItemId = null
                                                }
                                            },
                                            enabled = !isBusy,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("bulk_mp3_generate_cover_${item.id}"),
                                        ) {
                                            if (isGeneratingCoverThis) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(14.dp),
                                                    strokeWidth = 2.dp,
                                                    color = colors.yellow,
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = colors.yellow,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isGeneratingCoverThis) "جاري..." else "إنشاء صورة",
                                                color = colors.yellow,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        if (adminState.hasSavedGeminiApiKey) {
                                            val isExtractingThis = extractingItemId == item.id
                                            TextButton(
                                                onClick = {
                                                    extractingItemId = item.id
                                                    itemErrors = itemErrors - item.id
                                                    scope.launch {
                                                        val res = onExtractLyricsForItem(item, selectedLyricsLanguage)
                                                        if (res.isSuccess) {
                                                            val extractedText = res.getOrThrow()
                                                            selectedItems = selectedItems.map {
                                                                if (it.id == item.id) it.copy(lyrics = extractedText) else it
                                                            }
                                                        } else {
                                                            itemErrors = itemErrors + (
                                                                item.id to (res.exceptionOrNull()?.message ?: "تعذر كتابة الكلمات")
                                                            )
                                                        }
                                                        extractingItemId = null
                                                    }
                                                },
                                                enabled = !isBusy,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("bulk_mp3_extract_lyrics_${item.id}"),
                                            ) {
                                                if (isExtractingThis) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(14.dp),
                                                        strokeWidth = 2.dp,
                                                        color = colors.purple,
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Rounded.AutoAwesome,
                                                        contentDescription = null,
                                                        tint = colors.purple,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (isExtractingThis) "جاري الكتابة..." else "كتابة الكلمات",
                                                    color = colors.purple,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = item.lyrics,
                                        onValueChange = { updatedLyrics ->
                                            selectedItems = selectedItems.map {
                                                if (it.id == item.id) it.copy(lyrics = updatedLyrics) else it
                                            }
                                        },
                                        label = { Text("كلمات النشيد (اختياري — يدعم توقيت [mm:ss])") },
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            textDirection = androidx.compose.ui.text.style.TextDirection.Content,
                                        ),
                                        minLines = 2,
                                        maxLines = Int.MAX_VALUE,
                                        enabled = !isBusy,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    val perItemErr = itemErrors[item.id]
                                    if (!perItemErr.isNullOrBlank()) {
                                        Text(
                                            text = perItemErr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.pink,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (adminState.isUploadingBulkMp3 && adminState.bulkMp3TotalCount > 0) {
                    val progress = (adminState.bulkMp3UploadedCount + adminState.bulkMp3FailedCount).toFloat() /
                        adminState.bulkMp3TotalCount.toFloat()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0f, 1f) },
                            color = colors.purple,
                            trackColor = colors.cardElevated,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "تم رفع ${adminState.bulkMp3UploadedCount} / ${adminState.bulkMp3TotalCount}" +
                                if (adminState.bulkMp3CurrentFile.isNotBlank()) " — ${adminState.bulkMp3CurrentFile}" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.turquoise,
                        )
                    }
                }

                val err = localError ?: adminState.bulkMp3Error
                if (!err.isNullOrBlank()) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.pink,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedItems.isEmpty()) {
                        localError = "يرجى اختيار ملف واحد على الأقل"
                        return@Button
                    }
                    if (sourcePermission.trim().isBlank()) {
                        localError = "يرجى إدخال المصدر والإذن قبل الرفع"
                        return@Button
                    }
                    onUploadAll(
                        selectedItems,
                        selectedCategoryId,
                        sourcePermission.trim(),
                        publishNow,
                        confirmedNoMusic,
                    )
                },
                enabled = !isBusy && selectedItems.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.yellow,
                    contentColor = NavyDeep,
                ),
                modifier = Modifier.testTag("bulk_mp3_upload_submit_btn"),
            ) {
                if (adminState.isUploadingBulkMp3) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = NavyDeep,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = if (selectedItems.isNotEmpty()) "رفع (${selectedItems.size})" else "رفع الملفات",
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text(strings.cancel, color = colors.textSecondary)
            }
        },
    )
}
