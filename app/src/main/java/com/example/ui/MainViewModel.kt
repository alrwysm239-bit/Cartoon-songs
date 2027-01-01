package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.BuildConfig
import com.example.data.local.AudioDownloadManager
import com.example.data.local.AudioMetadataHelper
import com.example.data.local.LocalStorageRepository
import com.example.data.local.SecureKeyStore
import com.example.data.model.AdminSession
import com.example.data.model.AppAnnouncement
import com.example.data.model.AppColorTheme
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.BulkMp3Item
import com.example.data.model.BulkOperationState
import com.example.data.model.Category
import com.example.data.model.DailyWatchEntry
import com.example.data.model.FontScaleLevel
import com.example.data.model.KidProfile
import com.example.data.model.LyricsLanguage
import com.example.data.model.QuizProgress
import com.example.data.model.RepeatMode
import com.example.data.model.ReportItem
import com.example.data.model.Song
import com.example.data.model.SongMediaType
import com.example.data.model.SoundCloudTrackPreview
import com.example.data.model.StarterCatalog
import com.example.data.model.SuggestionItem
import com.example.data.model.SyncedLyricsHelper
import com.example.data.model.UserPlaylist
import com.example.data.network.AppUpdateInfo
import com.example.data.network.AppUpdater
import com.example.data.network.GeminiImageHelper
import com.example.data.network.GeminiLyricsHelper
import com.example.data.network.NetworkMonitor
import com.example.data.network.PlaylistPreviewItem
import com.example.data.network.SupabaseRepository
import com.example.data.network.UpdateCheckResult
import com.example.data.network.YouTubeHelper
import com.example.data.network.YouTubeOEmbedInfo
import com.example.media.AnasheedAudioService
import com.example.ui.components.normalizeSoundCloudUrl
import org.json.JSONObject
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

data class PlayerUiState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val currentSeconds: Float = 0f,
    val initialSeekSeconds: Float = 0f,
    val durationSeconds: Float = 135f,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val isShuffle: Boolean = false,
    val isFullscreen: Boolean = false,
    val sleepTimerRemainingSeconds: Int? = null,
    val playbackSpeed: Float = 1.0f,
    val volumeFraction: Float = 1.0f,
    val playerError: String? = null,
    val seekCommandId: Long = 0L,
    val pendingSeekSeconds: Float = 0f,
    val playPauseCommandId: Long = 0L,
    val targetPlayingState: Boolean = false,
) {
    val nextSong: Song?
        get() {
            if (queue.isEmpty()) return null
            if (queue.size == 1) return queue.firstOrNull()
            val nextIdx = (currentIndex + 1) % queue.size
            return queue.getOrNull(nextIdx)
        }
}

data class CatalogUiState(
    val isLoading: Boolean = true,
    val isOffline: Boolean = false,
    val errorMessage: String? = null,
    val isUsingStarterFallback: Boolean = false,
    val categories: List<Category> = emptyList(),
    val publishedSongs: List<Song> = emptyList(),
    val allAdminSongs: List<Song> = emptyList(),
    val reports: List<ReportItem> = emptyList(),
    val suggestions: List<SuggestionItem> = emptyList(),
    val announcements: List<AppAnnouncement> = emptyList(),
) {
    val songOfDay: Song?
        get() = publishedSongs.firstOrNull { it.featured } ?: publishedSongs.firstOrNull()
}

data class AdminUiState(
    val session: AdminSession? = null,
    val isAuthenticating: Boolean = false,
    val isSaving: Boolean = false,
    val isFetchingYouTubeMeta: Boolean = false,
    val isImportingBatch: Boolean = false,
    val isUploadingAudio: Boolean = false,
    val isUploadingCover: Boolean = false,
    val isGeneratingCover: Boolean = false,
    val authError: String? = null,
    val statusMessage: String? = null,
    val fetchedYouTubeMeta: YouTubeOEmbedInfo? = null,
    val uploadedAudio: SupabaseRepository.UploadedAudioResult? = null,
    val uploadedCoverUrl: String? = null,
    val hasSavedYouTubeApiKey: Boolean = false,
    val isFetchingPlaylistPreview: Boolean = false,
    val playlistPreviewItems: List<PlaylistPreviewItem> = emptyList(),
    val playlistPreviewError: String? = null,
    val playlistSkippedPrivateOrDeleted: Int = 0,
    val playlistDuplicateCount: Int = 0,
    val playlistPagesFetched: Int = 0,
    val hasSavedGeminiApiKey: Boolean = false,
    val geminiModelId: String = GeminiLyricsHelper.DEFAULT_MODEL_ID,
    val isExtractingLyrics: Boolean = false,
    val lyricsExtractionError: String? = null,
    val extractedLyricsText: String? = null,
    val extractedLyricsNonce: Long = 0L,
    val isImportingSoundCloud: Boolean = false,
    val isUploadingBulkMp3: Boolean = false,
    val bulkMp3UploadedCount: Int = 0,
    val bulkMp3TotalCount: Int = 0,
    val bulkMp3FailedCount: Int = 0,
    val bulkMp3CurrentFile: String = "",
    val bulkMp3Error: String? = null,
    val bulkOp: BulkOperationState = BulkOperationState(),
)

enum class UpdateDownloadStage {
    IDLE,
    DOWNLOADING,
    READY_TO_INSTALL,
    NEEDS_INSTALL_PERMISSION,
    ERROR,
}

data class AppUpdateUiState(
    val isChecking: Boolean = false,
    val availableUpdate: AppUpdateInfo? = null,
    val showUpdateDialog: Boolean = false,
    val downloadStage: UpdateDownloadStage = UpdateDownloadStage.IDLE,
    val downloadProgress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val downloadedApkFile: File? = null,
    val errorMessage: String? = null,
    val settingsStatusMessage: String? = null,
    val installLaunchNonce: Long = 0L,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val localRepo = LocalStorageRepository(application)
    private val secureKeyStore = SecureKeyStore(application)
    private val audioDownloadManager = AudioDownloadManager(application)
    private val supabaseRepo = SupabaseRepository()
    private val networkMonitor = NetworkMonitor(application)

    private val _catalogState = MutableStateFlow(CatalogUiState())
    val catalogState: StateFlow<CatalogUiState> = _catalogState.asStateFlow()

    private val _playerState = MutableStateFlow(PlayerUiState())
    val playerState: StateFlow<PlayerUiState> = _playerState.asStateFlow()

    private val _adminState = MutableStateFlow(
        AdminUiState(
            hasSavedYouTubeApiKey = secureKeyStore.hasYouTubeApiKey(),
            hasSavedGeminiApiKey = secureKeyStore.hasGeminiApiKey(),
            geminiModelId = secureKeyStore.loadGeminiModelId(),
        ),
    )
    val adminState: StateFlow<AdminUiState> = _adminState.asStateFlow()

    private val _updateState = MutableStateFlow(AppUpdateUiState())
    val updateState: StateFlow<AppUpdateUiState> = _updateState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _bedtimeOverrideActive = MutableStateFlow(false)

    val favoriteIds: StateFlow<List<String>> = localRepo.favoriteIdsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val listenLaterIds: StateFlow<List<String>> = localRepo.listenLaterIdsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentIds: StateFlow<List<String>> = localRepo.recentIdsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StarterCatalog.initialRecentIds)

    val playCounts: StateFlow<Map<String, Int>> = localRepo.playCountsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val playlists: StateFlow<List<UserPlaylist>> = localRepo.playlistsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val kidProfile: StateFlow<KidProfile> = localRepo.kidProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), KidProfile())

    val quizProgress: StateFlow<QuizProgress> = localRepo.quizProgressFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QuizProgress())

    val playbackPositions: StateFlow<Map<String, Float>> = localRepo.playbackPositionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val lastPlayedSongId: StateFlow<String?> = localRepo.lastPlayedSongIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val weeklyWatchHistory: StateFlow<List<DailyWatchEntry>> = localRepo.weeklyWatchHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dismissedAnnouncementId: StateFlow<String?> = localRepo.dismissedAnnouncementIdFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val settings: StateFlow<AppSettings> = localRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnlineFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), networkMonitor.isCurrentlyOnline())

    val isDailyLimitReached: StateFlow<Boolean> = settings.combine(_catalogState) { s, _ ->
        s.dailyLimitMinutes > 0 && s.watchedSecondsToday >= s.dailyLimitMinutes * 60
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isBedtimeActive: StateFlow<Boolean> = settings.combine(_bedtimeOverrideActive) { s, overridden ->
        if (!s.bedtimeEnabled || overridden) return@combine false
        isCurrentTimeInBedtime(s.bedtimeHour, s.bedtimeMinute)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val visibleCategories: StateFlow<List<Category>> = _catalogState.combine(settings) { catState, s ->
        catState.categories
            .filterNot { it.id in s.hiddenCategoryIds }
            .sortedWith(compareBy<Category>({ it.sortOrder }, { it.name }))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val visiblePublishedSongs: StateFlow<List<Song>> = combine(
        _catalogState,
        settings,
        audioDownloadManager.downloadedCoverPaths,
    ) { catState, s, localCovers ->
        catState.publishedSongs
            .filterNot { song ->
                song.id in s.hiddenSongIds || (song.categoryId != null && song.categoryId in s.hiddenCategoryIds)
            }
            .map { song ->
                val localCover = if (song.isAudioFile) localCovers[song.id] else null
                if (!localCover.isNullOrBlank() && catState.isOffline) {
                    song.copy(thumbnailUrl = localCover)
                } else {
                    song
                }
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeAnnouncement: StateFlow<AppAnnouncement?> = _catalogState.combine(dismissedAnnouncementId) { catState, dismissedId ->
        val now = System.currentTimeMillis()
        catState.announcements.firstOrNull { ann ->
            ann.id != dismissedId && ann.isCurrentlyActive(now)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val downloadedAudioIds: StateFlow<Set<String>> = audioDownloadManager.downloadedSongIds
    val downloadedCoverPaths: StateFlow<Map<String, String>> = audioDownloadManager.downloadedCoverPaths
    val offlineStorageBytes: StateFlow<Long> = audioDownloadManager.totalStorageBytes
    val audioDownloadProgress: StateFlow<Map<String, Float>> = audioDownloadManager.downloadProgress

    private val _isDownloadingAll = MutableStateFlow(false)
    val isDownloadingAll: StateFlow<Boolean> = _isDownloadingAll.asStateFlow()

    private val _downloadAllCompleted = MutableStateFlow(0)
    val downloadAllCompleted: StateFlow<Int> = _downloadAllCompleted.asStateFlow()

    private val _downloadAllTotal = MutableStateFlow(0)
    val downloadAllTotal: StateFlow<Int> = _downloadAllTotal.asStateFlow()

    val isSupabaseConfigured: Boolean
        get() = supabaseRepo.isConfigured

    private var sleepTimerJob: Job? = null
    private var watchTrackerJob: Job? = null
    private var updateDownloadJob: Job? = null
    private var audioProgressJob: Job? = null
    private var lastSavedPositionSeconds: Float = 0f

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var audioController: MediaController? = null
    private val pendingControllerActions = mutableListOf<(MediaController) -> Unit>()

    init {
        viewModelScope.launch {
            isOnline.collect { online ->
                _catalogState.update { it.copy(isOffline = !online) }
            }
        }
        refreshCatalog()
        startWatchTimeTracker()
        checkForUpdates(manual = false)
    }

    override fun onCleared() {
        audioProgressJob?.cancel()
        sleepTimerJob?.cancel()
        watchTrackerJob?.cancel()
        updateDownloadJob?.cancel()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        audioController = null
        super.onCleared()
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun refreshCatalog() {
        viewModelScope.launch {
            _catalogState.update { it.copy(isLoading = true, errorMessage = null) }

            val cachedAnn = localRepo.getCachedAnnouncements()
            val cachedCats = localRepo.getCachedCategories().orEmpty()
            val cachedSongs = localRepo.getCachedSongs()

            if (!supabaseRepo.isConfigured) {
                val starterSongs = StarterCatalog.songs
                val published = starterSongs.filter { it.published }
                _catalogState.update {
                    it.copy(
                        isLoading = false,
                        isOffline = !networkMonitor.isCurrentlyOnline(),
                        isUsingStarterFallback = false,
                        errorMessage = "Supabase غير مهيأ — أضف SUPABASE_URL و SUPABASE_ANON_KEY لعرض الأقسام من قاعدة البيانات",
                        categories = emptyList(),
                        publishedSongs = published,
                        allAdminSongs = starterSongs,
                        announcements = cachedAnn,
                    )
                }
                ensureInitialPlayerSong(published)
                return@launch
            }

            val categoriesResult = supabaseRepo.fetchCategories()
            val songsResult = supabaseRepo.fetchPublishedSongs()
            val announcementsResult = supabaseRepo.fetchActiveAnnouncements()

            val sortedFetchedCats = categoriesResult.getOrNull()
                ?.sortedWith(compareBy<Category>({ it.sortOrder }, { it.name }))
            val finalCats = sortedFetchedCats ?: cachedCats.sortedWith(compareBy<Category>({ it.sortOrder }, { it.name }))
            if (sortedFetchedCats != null) {
                localRepo.saveCachedCategories(sortedFetchedCats)
            }

            val anns = announcementsResult.getOrElse { cachedAnn }
            if (announcementsResult.isSuccess) {
                localRepo.saveCachedAnnouncements(anns)
            }

            if (categoriesResult.isSuccess && songsResult.isSuccess) {
                val songs = songsResult.getOrThrow()
                localRepo.saveCachedCatalog(finalCats, songs)
                _catalogState.update {
                    it.copy(
                        isLoading = false,
                        isOffline = !networkMonitor.isCurrentlyOnline(),
                        errorMessage = null,
                        isUsingStarterFallback = false,
                        categories = finalCats,
                        publishedSongs = songs,
                        announcements = anns,
                    )
                }
                ensureInitialPlayerSong(songs)
            } else {
                val offlineSongs = audioDownloadManager.getOfflineSongs()
                val rawSongs = songsResult.getOrNull()
                    ?: cachedSongs
                    ?: emptyList()
                val offlineById = offlineSongs.associateBy { it.id }
                val mergedSongs = rawSongs.map { song ->
                    val offline = offlineById[song.id]
                    if (offline != null) {
                        song.copy(
                            thumbnailUrl = if (!networkMonitor.isCurrentlyOnline()) {
                                offline.thumbnailUrl ?: song.thumbnailUrl
                            } else {
                                song.thumbnailUrl ?: offline.thumbnailUrl
                            },
                            lyrics = song.lyrics?.takeIf { it.isNotBlank() } ?: offline.lyrics,
                            syncedLyrics = song.syncedLyrics?.takeIf { it.isNotBlank() } ?: offline.syncedLyrics,
                        )
                    } else {
                        song
                    }
                }
                val existingIds = mergedSongs.map { it.id }.toSet()
                val finalSongs = mergedSongs + offlineSongs.filterNot { it.id in existingIds }

                if (songsResult.isSuccess) {
                    localRepo.saveCachedCatalog(finalCats, rawSongs)
                }
                val errorText = when {
                    categoriesResult.isFailure && cachedCats.isEmpty() && offlineSongs.isEmpty() ->
                        categoriesResult.exceptionOrNull()?.message ?: "تعذر جلب الأقسام من Supabase"
                    songsResult.isFailure && cachedSongs.isNullOrEmpty() && offlineSongs.isEmpty() ->
                        songsResult.exceptionOrNull()?.message ?: "تعذر جلب الأناشيد من Supabase"
                    else -> "تم عرض النسخة المحفوظة لعدم توفر الاتصال بالسحابة"
                }
                _catalogState.update {
                    it.copy(
                        isLoading = false,
                        isOffline = !networkMonitor.isCurrentlyOnline(),
                        errorMessage = errorText,
                        isUsingStarterFallback = false,
                        categories = finalCats,
                        publishedSongs = finalSongs,
                        announcements = anns,
                    )
                }
                ensureInitialPlayerSong(finalSongs)
            }
        }
    }

    private suspend fun ensureInitialPlayerSong(songs: List<Song>) {
        if (_playerState.value.currentSong == null && songs.isNotEmpty()) {
            val savedLastId = localRepo.lastPlayedSongIdFlow.first()
            val savedPos = savedLastId?.let { playbackPositions.value[it] } ?: 0f
            val restored = savedLastId?.let { id -> songs.firstOrNull { it.id == id } }
            val hero = restored ?: songs.firstOrNull { it.featured } ?: songs.first()
            val idx = songs.indexOfFirst { it.id == hero.id }.coerceAtLeast(0)
            _playerState.update {
                it.copy(
                    currentSong = hero,
                    queue = songs,
                    currentIndex = idx,
                    currentSeconds = savedPos,
                    initialSeekSeconds = savedPos,
                    durationSeconds = hero.localDurationSeconds.toFloat().coerceAtLeast(1f),
                    isPlaying = false,
                )
            }
        }
    }

    // --- Media3 Controller Management (Audio Nasheeds Only) ---

    private fun withAudioController(onReady: (MediaController) -> Unit) {
        val existing = audioController
        if (existing != null) {
            onReady(existing)
            return
        }
        pendingControllerActions.add(onReady)
        if (controllerFuture != null) return

        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, AnasheedAudioService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { controller ->
                    audioController = controller
                    attachAudioPlayerListener(controller)
                    val queued = pendingControllerActions.toList()
                    pendingControllerActions.clear()
                    queued.forEach { action -> action(controller) }
                }.onFailure { err ->
                    pendingControllerActions.clear()
                    controllerFuture = null
                    _playerState.update {
                        it.copy(
                            isPlaying = false,
                            playerError = err.message ?: "تعذر تشغيل خدمة الصوت",
                        )
                    }
                }
            },
            ContextCompat.getMainExecutor(ctx),
        )
    }

    private fun attachAudioPlayerListener(controller: MediaController) {
        controller.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (_playerState.value.currentSong?.isAudioFile != true) return
                _playerState.update { it.copy(isPlaying = isPlaying) }
                if (!isPlaying) {
                    val curSong = _playerState.value.currentSong
                    val curSec = controller.currentPosition.toFloat() / 1000f
                    if (curSong != null && curSec > 2f) {
                        viewModelScope.launch { localRepo.savePlaybackPosition(curSong.id, curSec) }
                    }
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (_playerState.value.currentSong?.isAudioFile != true) return
                if (playbackState == Player.STATE_ENDED) {
                    playNext(fromAutoEnd = true)
                } else if (playbackState == Player.STATE_READY) {
                    val durSec = (controller.duration.takeIf { it > 0L } ?: 0L).toFloat() / 1000f
                    if (durSec > 1f) {
                        _playerState.update { it.copy(durationSeconds = durSec, playerError = null) }
                    }
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val transitionedId = mediaItem?.mediaId ?: return
                val curQueue = _playerState.value.queue
                val matchedIdx = curQueue.indexOfFirst { it.id == transitionedId }
                val matchedSong = curQueue.getOrNull(matchedIdx) ?: return
                if (matchedSong.isAudioFile && _playerState.value.currentSong?.id != matchedSong.id) {
                    _playerState.update {
                        it.copy(
                            currentSong = matchedSong,
                            currentIndex = matchedIdx,
                            currentSeconds = 0f,
                            initialSeekSeconds = 0f,
                            durationSeconds = matchedSong.localDurationSeconds.toFloat().coerceAtLeast(1f),
                            playerError = null,
                        )
                    }
                    viewModelScope.launch {
                        localRepo.recordPlayed(matchedSong.id)
                        supabaseRepo.incrementSongPlay(matchedSong.id)
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (_playerState.value.currentSong?.isAudioFile != true) return
                _playerState.update {
                    it.copy(
                        isPlaying = false,
                        playerError = "تعذر تشغيل الملف الصوتي (${error.errorCodeName})",
                    )
                }
            }
        })
    }

    private fun startAudioProgressPolling() {
        audioProgressJob?.cancel()
        audioProgressJob = viewModelScope.launch {
            while (true) {
                delay(400L)
                val curSong = _playerState.value.currentSong
                val controller = audioController
                if (curSong == null || !curSong.isAudioFile || controller == null) break

                val posSec = (controller.currentPosition.coerceAtLeast(0L)).toFloat() / 1000f
                val durSec = (controller.duration.takeIf { it > 0L } ?: (curSong.localDurationSeconds * 1000L)).toFloat() / 1000f
                val playing = controller.isPlaying

                _playerState.update {
                    it.copy(
                        isPlaying = playing,
                        currentSeconds = posSec,
                        durationSeconds = durSec.coerceAtLeast(1f),
                    )
                }

                if (kotlin.math.abs(posSec - lastSavedPositionSeconds) >= 5f) {
                    lastSavedPositionSeconds = posSec
                    localRepo.savePlaybackPosition(curSong.id, posSec)
                }
            }
        }
    }

    private fun stopAudioServicePlayback() {
        audioProgressJob?.cancel()
        audioController?.let { controller ->
            if (controller.isPlaying || controller.mediaItemCount > 0) {
                controller.pause()
                controller.clearMediaItems()
            }
            controller.volume = 1.0f
        }
    }

    // --- Playback Controls ---

    fun playSong(
        song: Song,
        queue: List<Song> = visiblePublishedSongs.value.ifEmpty { _catalogState.value.publishedSongs },
        resumeFromSaved: Boolean = true,
    ) {
        if (isDailyLimitReached.value) {
            showMessage("انتهى وقت المشاهدة اليومي، يمكنك تمديد الوقت من الإعدادات")
            return
        }
        if (isBedtimeActive.value) {
            showMessage("حان وقت النوم، يمكنك تعديل وقت النوم من الإعدادات")
            return
        }
        val effectiveQueue = if (queue.any { it.id == song.id }) queue else listOf(song) + queue
        val idx = effectiveQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        val savedPosition = if (resumeFromSaved) {
            (playbackPositions.value[song.id] ?: 0f).takeIf { it >= 3f } ?: 0f
        } else {
            0f
        }
        lastSavedPositionSeconds = savedPosition

        if (song.isAudioFile) {
            val playableUri = audioDownloadManager.getPlayableUri(song.id, song.audioUrl)
            if (playableUri == null) {
                _playerState.update {
                    it.copy(
                        currentSong = song,
                        queue = effectiveQueue,
                        currentIndex = idx,
                        isPlaying = false,
                        playerError = "رابط الملف الصوتي غير صالح",
                    )
                }
                return
            }

            _playerState.update {
                it.copy(
                    currentSong = song,
                    queue = effectiveQueue,
                    currentIndex = idx,
                    isPlaying = true,
                    isFullscreen = false,
                    currentSeconds = savedPosition,
                    initialSeekSeconds = savedPosition,
                    durationSeconds = song.localDurationSeconds.toFloat().coerceAtLeast(1f),
                    volumeFraction = 1.0f,
                    playerError = null,
                )
            }

            val categoriesById = _catalogState.value.categories.associateBy { it.id }
            val audioQueuePairs = effectiveQueue.filter { it.isAudioFile }.mapNotNull { candidate ->
                val uri = audioDownloadManager.getPlayableUri(candidate.id, candidate.audioUrl) ?: return@mapNotNull null
                val meta = MediaMetadata.Builder()
                    .setTitle(candidate.title)
                    .setArtist(categoriesById[candidate.categoryId]?.name ?: "بدون موسيقى")
                audioDownloadManager.getPlayableCoverUri(candidate.id, candidate.effectiveThumbnailUrl)
                    ?.let { artUri -> meta.setArtworkUri(artUri) }
                candidate.id to MediaItem.Builder()
                    .setMediaId(candidate.id)
                    .setUri(uri)
                    .setMediaMetadata(meta.build())
                    .build()
            }
            val startAudioIdx = audioQueuePairs.indexOfFirst { it.first == song.id }.coerceAtLeast(0)
            val mediaItems = if (audioQueuePairs.isNotEmpty()) {
                audioQueuePairs.map { it.second }
            } else {
                val catName = categoriesById[song.categoryId]?.name
                val metadataBuilder = MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(catName ?: "بدون موسيقى")
                audioDownloadManager.getPlayableCoverUri(song.id, song.effectiveThumbnailUrl)
                    ?.let { artUri -> metadataBuilder.setArtworkUri(artUri) }
                listOf(
                    MediaItem.Builder()
                        .setMediaId(song.id)
                        .setUri(playableUri)
                        .setMediaMetadata(metadataBuilder.build())
                        .build(),
                )
            }

            withAudioController { controller ->
                controller.volume = _playerState.value.volumeFraction
                controller.playbackParameters = PlaybackParameters(_playerState.value.playbackSpeed)
                controller.setMediaItems(mediaItems, startAudioIdx, (savedPosition * 1000L).toLong())
                controller.prepare()
                controller.play()
                startAudioProgressPolling()
            }
        } else {
            // YouTube nasheeds NEVER use background Media3 service
            stopAudioServicePlayback()
            _playerState.update {
                it.copy(
                    currentSong = song,
                    queue = effectiveQueue,
                    currentIndex = idx,
                    isPlaying = true,
                    currentSeconds = savedPosition,
                    initialSeekSeconds = savedPosition,
                    durationSeconds = song.localDurationSeconds.toFloat().coerceAtLeast(1f),
                    volumeFraction = 1.0f,
                    playerError = null,
                )
            }
        }

        viewModelScope.launch {
            localRepo.recordPlayed(song.id)
            supabaseRepo.incrementSongPlay(song.id)
        }
    }

    fun togglePlayPause() {
        val curSong = _playerState.value.currentSong ?: return
        if (!_playerState.value.isPlaying) {
            if (isDailyLimitReached.value) {
                showMessage("انتهى وقت المشاهدة اليومي")
                return
            }
            if (isBedtimeActive.value) {
                showMessage("حان وقت النوم")
                return
            }
        }

        if (curSong.isAudioFile) {
            val controller = audioController
            if (controller == null || controller.currentMediaItem?.mediaId != curSong.id) {
                playSong(curSong, _playerState.value.queue, resumeFromSaved = true)
            } else if (controller.isPlaying) {
                controller.pause()
                _playerState.update { it.copy(isPlaying = false) }
            } else {
                controller.volume = _playerState.value.volumeFraction
                controller.playbackParameters = PlaybackParameters(_playerState.value.playbackSpeed)
                controller.play()
                _playerState.update { it.copy(isPlaying = true) }
                startAudioProgressPolling()
            }
            return
        }

        val nextTarget = !_playerState.value.isPlaying
        _playerState.update {
            it.copy(
                targetPlayingState = nextTarget,
                playPauseCommandId = it.playPauseCommandId + 1,
            )
        }
    }

    fun pausePlayback() {
        val curSong = _playerState.value.currentSong
        val curSec = _playerState.value.currentSeconds
        if (curSong != null && curSec > 2f) {
            viewModelScope.launch {
                localRepo.savePlaybackPosition(curSong.id, curSec)
            }
        }
        if (curSong?.isAudioFile == true) {
            audioController?.pause()
            _playerState.update { it.copy(isPlaying = false) }
            return
        }
        if (_playerState.value.isPlaying) {
            _playerState.update {
                it.copy(
                    isPlaying = false,
                    targetPlayingState = false,
                    playPauseCommandId = it.playPauseCommandId + 1,
                )
            }
        }
    }

    fun pauseYouTubeOnLifecycleStop() {
        val curSong = _playerState.value.currentSong ?: return
        // Strictly stop YouTube in background; keep Audio nasheed playing via Media3 service
        if (!curSong.isAudioFile) {
            pausePlayback()
        }
    }

    fun playNext(fromAutoEnd: Boolean = false) {
        val state = _playerState.value
        val queue = state.queue
        if (queue.isEmpty()) return

        if (fromAutoEnd) {
            state.currentSong?.let { finished ->
                viewModelScope.launch { localRepo.clearPlaybackPosition(finished.id) }
            }
        }

        if (fromAutoEnd && state.repeatMode == RepeatMode.ONE && state.currentSong != null) {
            seekTo(0f)
            if (state.currentSong.isAudioFile) {
                audioController?.play()
                _playerState.update { it.copy(isPlaying = true) }
            } else {
                _playerState.update {
                    it.copy(
                        targetPlayingState = true,
                        playPauseCommandId = it.playPauseCommandId + 1,
                    )
                }
            }
            return
        }

        if (fromAutoEnd && !settings.value.autoPlayNext && state.repeatMode == RepeatMode.OFF) {
            pausePlayback()
            return
        }

        val nextIdx = if (state.isShuffle && queue.size > 1) {
            val candidates = queue.indices.filter { it != state.currentIndex }
            candidates.random()
        } else {
            val rawNext = state.currentIndex + 1
            if (rawNext >= queue.size) {
                if (fromAutoEnd && state.repeatMode == RepeatMode.OFF) {
                    pausePlayback()
                    return
                }
                0
            } else {
                rawNext
            }
        }
        playSong(queue[nextIdx], queue, resumeFromSaved = false)
    }

    fun playPrevious() {
        val state = _playerState.value
        val queue = state.queue
        if (queue.isEmpty()) return
        if (state.currentSeconds > 4f) {
            seekTo(0f)
            return
        }
        val prevIdx = if (state.currentIndex - 1 < 0) queue.lastIndex else state.currentIndex - 1
        playSong(queue[prevIdx], queue, resumeFromSaved = false)
    }

    fun seekTo(seconds: Float) {
        val safe = seconds.coerceAtLeast(0f)
        if (_playerState.value.currentSong?.isAudioFile == true) {
            audioController?.seekTo((safe * 1000L).toLong())
            _playerState.update { it.copy(currentSeconds = safe) }
        } else {
            _playerState.update {
                it.copy(
                    currentSeconds = safe,
                    pendingSeekSeconds = safe,
                    seekCommandId = it.seekCommandId + 1,
                )
            }
        }
        _playerState.value.currentSong?.let { cur ->
            viewModelScope.launch { localRepo.savePlaybackPosition(cur.id, safe) }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 1.5f)
        _playerState.update { it.copy(playbackSpeed = clamped) }
        if (_playerState.value.currentSong?.isAudioFile == true) {
            audioController?.playbackParameters = PlaybackParameters(clamped)
        }
    }

    fun cycleRepeatMode() {
        _playerState.update {
            val next = when (it.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    fun toggleShuffle() {
        _playerState.update { it.copy(isShuffle = !it.isShuffle) }
    }

    fun setFullscreen(fullscreen: Boolean) {
        _playerState.update { it.copy(isFullscreen = fullscreen) }
    }

    fun onYouTubeStateChanged(playing: Boolean, currentSeconds: Float, durationSeconds: Float) {
        if (_playerState.value.currentSong?.isAudioFile == true) return
        val safeCur = currentSeconds.coerceAtLeast(0f)
        _playerState.update { state ->
            state.copy(
                isPlaying = playing,
                currentSeconds = safeCur,
                durationSeconds = if (durationSeconds > 1f) durationSeconds else state.durationSeconds,
                playerError = null,
            )
        }
        val curSong = _playerState.value.currentSong
        if (curSong != null && kotlin.math.abs(safeCur - lastSavedPositionSeconds) >= 5f) {
            lastSavedPositionSeconds = safeCur
            viewModelScope.launch {
                localRepo.savePlaybackPosition(curSong.id, safeCur)
            }
        }
    }

    fun onYouTubeEnded() {
        if (_playerState.value.currentSong?.isAudioFile == true) return
        playNext(fromAutoEnd = true)
    }

    fun onYouTubeError(errorCode: Int) {
        if (_playerState.value.currentSong?.isAudioFile == true) return
        val msg = when (errorCode) {
            2 -> "معرّف الفيديو غير صالح"
            5 -> "خطأ في مشغل HTML5"
            100 -> "الفيديو غير متوفر أو خاص"
            101, 150 -> "صاحب الفيديو لم يسمح بالتضمين"
            153 -> "تعذر تحميل المشغل (خطأ 153 في التحقق من المرجع)"
            else -> "تعذر تشغيل الفيديو حالياً ($errorCode)"
        }
        _playerState.update { it.copy(isPlaying = false, playerError = msg) }
    }

    fun onSoundCloudError(message: String) {
        if (_playerState.value.currentSong?.isSoundCloud != true) return
        _playerState.update {
            it.copy(
                isPlaying = false,
                playerError = message.ifBlank { "تعذر تشغيل مقطع SoundCloud" },
            )
        }
    }

    // --- Offline Audio Downloads (Audio Nasheeds Only) ---

    fun downloadAudioSong(song: Song) {
        if (!song.isAudioFile || song.audioUrl.isNullOrBlank()) return
        viewModelScope.launch {
            val res = audioDownloadManager.downloadAudio(song.id, song.audioUrl, song)
            if (res.isSuccess) {
                showMessage("تم حفظ النشيد والغلاف والكلمات للاستماع بدون إنترنت")
            } else {
                showMessage(res.exceptionOrNull()?.message ?: "تعذر تنزيل الملف الصوتي")
            }
        }
    }

    fun downloadAllAudioSongs(songs: List<Song>) {
        if (_isDownloadingAll.value) return
        val targets = songs.filter {
            it.isAudioFile && !it.audioUrl.isNullOrBlank() && it.id !in downloadedAudioIds.value
        }
        if (targets.isEmpty()) {
            showMessage("جميع الأناشيد الصوتية منزّلة بالفعل")
            return
        }
        viewModelScope.launch {
            _isDownloadingAll.value = true
            _downloadAllTotal.value = targets.size
            _downloadAllCompleted.value = 0
            var succeeded = 0
            var failed = 0
            for (song in targets) {
                val res = audioDownloadManager.downloadAudio(song.id, song.audioUrl.orEmpty(), song)
                if (res.isSuccess) succeeded++ else failed++
                _downloadAllCompleted.value = succeeded + failed
            }
            _isDownloadingAll.value = false
            val msg = if (failed == 0) {
                "تم تنزيل $succeeded نشيد للاستماع بدون إنترنت"
            } else {
                "تم تنزيل $succeeded وفشل $failed من أصل ${targets.size}"
            }
            showMessage(msg)
        }
    }

    fun deleteDownloadedAudio(songId: String) {
        viewModelScope.launch {
            audioDownloadManager.deleteDownload(songId)
            showMessage("تم حذف الملف الصوتي المحفوظ")
        }
    }

    fun deleteAllDownloadedAudio() {
        viewModelScope.launch {
            audioDownloadManager.deleteAllDownloads()
            showMessage("تم حذف جميع الأناشيد المنزّلة وتفريغ المساحة")
        }
    }

    // --- Sleep Timer with Gradual Volume Fade-Out & Bedtime ---

    private fun applyVolumeFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0.02f, 1.0f)
        _playerState.update { it.copy(volumeFraction = clamped) }
        audioController?.volume = clamped
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            applyVolumeFraction(1.0f)
            _playerState.update { it.copy(sleepTimerRemainingSeconds = null) }
            showMessage("تم إلغاء مؤقت النوم")
            return
        }
        val totalSeconds = minutes * 60
        applyVolumeFraction(1.0f)
        _playerState.update { it.copy(sleepTimerRemainingSeconds = totalSeconds) }
        showMessage("تم ضبط مؤقت النوم على $minutes دقيقة (مع خفض الصوت تدريجياً)")
        sleepTimerJob = viewModelScope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _playerState.update { it.copy(sleepTimerRemainingSeconds = remaining) }
                if (remaining in 1..10) {
                    applyVolumeFraction((remaining.toFloat() / 10f).coerceIn(0.05f, 1f))
                }
            }
            pausePlayback()
            applyVolumeFraction(1.0f)
            _playerState.update { it.copy(sleepTimerRemainingSeconds = null) }
            showMessage("انتهى مؤقت النوم وتم إيقاف التشغيل")
        }
    }

    private fun startWatchTimeTracker() {
        watchTrackerJob?.cancel()
        watchTrackerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                if (_playerState.value.isPlaying) {
                    localRepo.addWatchedSeconds(1)
                    val s = settings.value
                    if (s.dailyLimitMinutes > 0 && s.watchedSecondsToday + 1 >= s.dailyLimitMinutes * 60) {
                        pausePlayback()
                        showMessage("وصلت للحد اليومي لوقت المشاهدة")
                    } else if (isBedtimeActive.value) {
                        pausePlayback()
                        showMessage("حان وقت النوم")
                    }
                }
            }
        }
    }

    fun unlockBedtimeTemporarily() {
        _bedtimeOverrideActive.value = true
        showMessage("تم تمديد وقت المشاهدة من الوالدين")
    }

    private fun isCurrentTimeInBedtime(hour: Int, minute: Int): Boolean {
        val cal = Calendar.getInstance()
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val bedMinutes = hour * 60 + minute
        val morningMinutes = 6 * 60
        return if (bedMinutes >= morningMinutes) {
            nowMinutes >= bedMinutes || nowMinutes < morningMinutes
        } else {
            nowMinutes in bedMinutes until morningMinutes
        }
    }

    // --- Kid Profile & Quiz ---

    fun saveKidProfile(name: String, avatarId: String) {
        viewModelScope.launch {
            localRepo.saveKidProfile(KidProfile(name = name, avatarId = avatarId))
            showMessage("تم حفظ ملف الطفل")
        }
    }

    fun recordQuizAnswer(isCorrect: Boolean) {
        viewModelScope.launch {
            localRepo.recordQuizAnswer(isCorrect)
        }
    }

    fun dismissActiveAnnouncement(id: String) {
        viewModelScope.launch {
            localRepo.dismissAnnouncement(id)
        }
    }

    // --- Favorites & Playlists (Create, Rename, Reorder, Delete) ---

    fun toggleFavorite(songId: String) {
        viewModelScope.launch {
            localRepo.toggleFavorite(songId)
        }
    }

    fun toggleListenLater(songId: String) {
        viewModelScope.launch {
            val wasInList = songId in listenLaterIds.value
            localRepo.toggleListenLater(songId)
            showMessage(
                if (wasInList) "تمت الإزالة من «استمع لاحقاً»" else "تمت الإضافة إلى «استمع لاحقاً»",
            )
        }
    }

    fun createPlaylist(name: String, initialSongId: String? = null) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val newList = UserPlaylist(
                id = "pl-${UUID.randomUUID().toString().take(8)}",
                name = clean,
                songIds = if (initialSongId != null) listOf(initialSongId) else emptyList(),
            )
            localRepo.savePlaylists(listOf(newList) + playlists.value)
            showMessage("تم إنشاء قائمة \"$clean\"")
        }
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val updated = playlists.value.map { pl ->
                if (pl.id == playlistId) pl.copy(name = clean) else pl
            }
            localRepo.savePlaylists(updated)
            showMessage("تم تغيير اسم القائمة إلى \"$clean\"")
        }
    }

    fun movePlaylist(playlistId: String, delta: Int) {
        viewModelScope.launch {
            val list = playlists.value.toMutableList()
            val idx = list.indexOfFirst { it.id == playlistId }
            val targetIdx = idx + delta
            if (idx >= 0 && targetIdx in list.indices) {
                val item = list.removeAt(idx)
                list.add(targetIdx, item)
                localRepo.savePlaylists(list)
            }
        }
    }

    fun moveSongInPlaylist(playlistId: String, songId: String, delta: Int) {
        viewModelScope.launch {
            val updated = playlists.value.map { pl ->
                if (pl.id != playlistId) {
                    pl
                } else {
                    val ids = pl.songIds.toMutableList()
                    val idx = ids.indexOf(songId)
                    val targetIdx = idx + delta
                    if (idx >= 0 && targetIdx in ids.indices) {
                        val moved = ids.removeAt(idx)
                        ids.add(targetIdx, moved)
                        pl.copy(songIds = ids)
                    } else {
                        pl
                    }
                }
            }
            localRepo.savePlaylists(updated)
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            localRepo.savePlaylists(playlists.value.filterNot { it.id == playlistId })
            showMessage("تم حذف القائمة")
        }
    }

    fun addSongToPlaylist(playlistId: String, songId: String) {
        viewModelScope.launch {
            val updated = playlists.value.map { pl ->
                if (pl.id == playlistId && songId !in pl.songIds) {
                    pl.copy(songIds = pl.songIds + songId)
                } else {
                    pl
                }
            }
            localRepo.savePlaylists(updated)
            showMessage("تمت الإضافة إلى قائمة التشغيل")
        }
    }

    fun removeSongFromPlaylist(playlistId: String, songId: String) {
        viewModelScope.launch {
            val updated = playlists.value.map { pl ->
                if (pl.id == playlistId) {
                    pl.copy(songIds = pl.songIds - songId)
                } else {
                    pl
                }
            }
            localRepo.savePlaylists(updated)
        }
    }

    // --- Reports & Suggestions ---

    fun submitSongReport(song: Song, reason: String, details: String) {
        val combinedReason = if (details.isBlank()) {
            reason.trim()
        } else {
            "${reason.trim()}: ${details.trim()}"
        }.take(500)

        viewModelScope.launch {
            if (!supabaseRepo.isConfigured) {
                val localReport = ReportItem(
                    id = "rep-${UUID.randomUUID().toString().take(6)}",
                    songId = song.id,
                    songTitle = song.title,
                    reason = combinedReason,
                    createdAt = "الآن",
                )
                _catalogState.update { it.copy(reports = listOf(localReport) + it.reports) }
                showMessage("تم استلام البلاغ، شكراً لحرصك")
                return@launch
            }
            val result = supabaseRepo.submitReport(song.id, combinedReason)
            if (result.isSuccess) {
                showMessage("تم إرسال البلاغ للمراجعة، شكراً لك")
            } else {
                showMessage(result.exceptionOrNull()?.message ?: "تعذر إرسال البلاغ")
            }
        }
    }

    fun submitSuggestion(title: String, notes: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            if (!supabaseRepo.isConfigured) {
                val localItem = SuggestionItem(
                    id = "sug-${UUID.randomUUID().toString().take(6)}",
                    title = cleanTitle,
                    notes = notes.trim(),
                    createdAt = "الآن",
                )
                _catalogState.update { it.copy(suggestions = listOf(localItem) + it.suggestions) }
                showMessage("شكراً لاقتراحك! تم حفظه")
                return@launch
            }
            val res = supabaseRepo.submitSuggestion(cleanTitle, notes)
            if (res.isSuccess) {
                showMessage("شكراً لك! تم إرسال اقتراحك بنجاح")
            } else {
                showMessage(res.exceptionOrNull()?.message ?: "تعذر إرسال الاقتراح")
            }
        }
    }

    // --- Settings ---

    fun setThemeDark(isDark: Boolean) {
        viewModelScope.launch { localRepo.setThemeDark(isDark) }
    }

    fun setColorTheme(colorTheme: AppColorTheme) {
        viewModelScope.launch { localRepo.setColorTheme(colorTheme) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { localRepo.setLanguage(language) }
    }

    fun setFontScale(level: FontScaleLevel) {
        viewModelScope.launch { localRepo.setFontScale(level) }
    }

    fun setDailyLimitMinutes(minutes: Int) {
        viewModelScope.launch { localRepo.setDailyLimitMinutes(minutes) }
    }

    fun setBedtime(enabled: Boolean, hour: Int, minute: Int) {
        _bedtimeOverrideActive.value = false
        viewModelScope.launch { localRepo.setBedtime(enabled, hour, minute) }
    }

    fun setAutoPlayNext(enabled: Boolean) {
        viewModelScope.launch { localRepo.setAutoPlayNext(enabled) }
    }

    fun toggleHiddenCategory(categoryId: String) {
        viewModelScope.launch { localRepo.toggleHiddenCategory(categoryId) }
    }

    fun toggleHiddenSong(songId: String) {
        viewModelScope.launch { localRepo.toggleHiddenSong(songId) }
    }

    fun resetTodayWatchTime() {
        viewModelScope.launch {
            localRepo.resetTodayWatchTime()
            _bedtimeOverrideActive.value = true
            showMessage("تم تصفير عداد المشاهدة اليومي")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            localRepo.clearHistory()
            showMessage("تم مسح سجل الاستماع")
        }
    }

    // --- Admin Actions ---

    fun signInAdmin(email: String, password: String) {
        viewModelScope.launch {
            _adminState.update { it.copy(isAuthenticating = true, authError = null) }
            val result = supabaseRepo.signInAdmin(email, password)
            if (result.isSuccess) {
                val session = result.getOrThrow()
                _adminState.update {
                    it.copy(
                        session = session,
                        isAuthenticating = false,
                        authError = null,
                    )
                }
                loadAdminDashboardData(session.accessToken)
            } else {
                _adminState.update {
                    it.copy(
                        isAuthenticating = false,
                        authError = result.exceptionOrNull()?.message ?: "فشل تسجيل الدخول",
                    )
                }
            }
        }
    }

    fun signOutAdmin() {
        _adminState.update {
            AdminUiState(
                hasSavedYouTubeApiKey = secureKeyStore.hasYouTubeApiKey(),
                hasSavedGeminiApiKey = secureKeyStore.hasGeminiApiKey(),
                geminiModelId = secureKeyStore.loadGeminiModelId(),
            )
        }
    }

    // --- Encrypted Device-Only YouTube Data API v3 Key ---

    fun getSavedYouTubeApiKey(): String = secureKeyStore.loadYouTubeApiKey()

    fun saveYouTubeApiKey(rawKey: String) {
        val ok = secureKeyStore.saveYouTubeApiKey(rawKey)
        val hasKey = secureKeyStore.hasYouTubeApiKey()
        _adminState.update {
            it.copy(
                hasSavedYouTubeApiKey = hasKey,
                statusMessage = when {
                    !ok -> "تعذر حفظ مفتاح API مشفراً على الجهاز"
                    hasKey -> "تم حفظ مفتاح YouTube API مشفراً على جهازك فقط"
                    else -> "تم مسح مفتاح YouTube API من الجهاز"
                },
            )
        }
    }

    fun clearYouTubeApiKey() {
        secureKeyStore.clearYouTubeApiKey()
        _adminState.update {
            it.copy(
                hasSavedYouTubeApiKey = false,
                statusMessage = "تم مسح مفتاح YouTube API من الجهاز",
            )
        }
    }

    // --- Encrypted Device-Only Gemini API Key & AI Lyrics Extraction ---

    fun getSavedGeminiApiKey(): String = secureKeyStore.loadGeminiApiKey()

    fun saveGeminiApiKey(rawKey: String) {
        val ok = secureKeyStore.saveGeminiApiKey(rawKey)
        val hasKey = secureKeyStore.hasGeminiApiKey()
        _adminState.update {
            it.copy(
                hasSavedGeminiApiKey = hasKey,
                lyricsExtractionError = null,
                statusMessage = when {
                    !ok -> "تعذر حفظ مفتاح Gemini مشفراً على الجهاز"
                    hasKey -> "تم حفظ مفتاح Gemini API مشفراً على جهازك فقط"
                    else -> "تم مسح مفتاح Gemini API من الجهاز"
                },
            )
        }
    }

    fun clearGeminiApiKey() {
        secureKeyStore.clearGeminiApiKey()
        _adminState.update {
            it.copy(
                hasSavedGeminiApiKey = false,
                lyricsExtractionError = null,
                statusMessage = "تم مسح مفتاح Gemini API من الجهاز",
            )
        }
    }

    fun getSavedGeminiModelId(): String = secureKeyStore.loadGeminiModelId()

    fun saveGeminiModelId(rawModelId: String) {
        val saved = secureKeyStore.saveGeminiModelId(rawModelId)
        _adminState.update {
            it.copy(
                geminiModelId = saved,
                lyricsExtractionError = null,
                statusMessage = "تم حفظ اسم موديل Gemini: $saved",
            )
        }
    }

    fun resetGeminiModelId() {
        val def = secureKeyStore.resetGeminiModelId()
        _adminState.update {
            it.copy(
                geminiModelId = def,
                lyricsExtractionError = null,
                statusMessage = "تمت استعادة الموديل الافتراضي: $def",
            )
        }
    }

    fun clearExtractedLyricsState() {
        _adminState.update {
            it.copy(
                extractedLyricsText = null,
                lyricsExtractionError = null,
                isExtractingLyrics = false,
            )
        }
    }

    fun extractLyricsWithGemini(
        apiKeyInput: String,
        audioBytes: ByteArray?,
        audioMimeType: String?,
        audioUrl: String?,
        modelIdInput: String = secureKeyStore.loadGeminiModelId(),
        language: LyricsLanguage = LyricsLanguage.BOTH,
    ) {
        viewModelScope.launch {
            val keyToUse = apiKeyInput.trim().ifBlank { secureKeyStore.loadGeminiApiKey() }
            if (keyToUse.isBlank()) {
                _adminState.update {
                    it.copy(
                        lyricsExtractionError = "يرجى إدخال مفتاح Gemini API أولاً (يُحفظ مشفراً على جهازك فقط)",
                    )
                }
                return@launch
            }
            if (apiKeyInput.isNotBlank()) {
                secureKeyStore.saveGeminiApiKey(keyToUse)
            }
            val modelToUse = secureKeyStore.saveGeminiModelId(modelIdInput)
            _adminState.update {
                it.copy(
                    hasSavedGeminiApiKey = secureKeyStore.hasGeminiApiKey(),
                    geminiModelId = modelToUse,
                    isExtractingLyrics = true,
                    lyricsExtractionError = null,
                )
            }
            val result = GeminiLyricsHelper.extractLyricsFromAudio(
                apiKey = keyToUse,
                audioBytes = audioBytes,
                audioMimeType = audioMimeType,
                audioUrl = audioUrl,
                modelId = modelToUse,
                language = language,
            )
            if (result.isSuccess) {
                val extracted = result.getOrThrow()
                _adminState.update {
                    it.copy(
                        isExtractingLyrics = false,
                        lyricsExtractionError = null,
                        extractedLyricsText = extracted.rawLrcText,
                        extractedLyricsNonce = it.extractedLyricsNonce + 1L,
                        statusMessage = "تم استخراج ${extracted.lines.size} سطر بالكلمات والتوقيت (${extracted.modelUsed}) — راجعها قبل النشر",
                    )
                }
            } else {
                _adminState.update {
                    it.copy(
                        isExtractingLyrics = false,
                        lyricsExtractionError = result.exceptionOrNull()?.message
                            ?: "تعذر استخراج الكلمات عبر Gemini",
                    )
                }
            }
        }
    }

    // --- YouTube Data API v3 Playlist Preview & Import ---

    fun fetchPlaylistPreviewWithApiKey(playlistUrlOrId: String, apiKeyInput: String) {
        viewModelScope.launch {
            val keyToUse = apiKeyInput.trim().ifBlank { secureKeyStore.loadYouTubeApiKey() }
            if (keyToUse.isBlank()) {
                _adminState.update {
                    it.copy(
                        playlistPreviewError = "يرجى إدخال مفتاح YouTube Data API v3 أولاً (يُحفظ مشفراً على جهازك فقط)",
                    )
                }
                return@launch
            }
            if (apiKeyInput.isNotBlank()) {
                secureKeyStore.saveYouTubeApiKey(keyToUse)
            }
            _adminState.update {
                it.copy(
                    hasSavedYouTubeApiKey = secureKeyStore.hasYouTubeApiKey(),
                    isFetchingPlaylistPreview = true,
                    playlistPreviewError = null,
                    playlistPreviewItems = emptyList(),
                    playlistSkippedPrivateOrDeleted = 0,
                    playlistDuplicateCount = 0,
                    playlistPagesFetched = 0,
                )
            }
            val existingIds = _catalogState.value.allAdminSongs
                .map { it.youtubeId }
                .filter { it.isNotBlank() }
                .toSet()

            val result = YouTubeHelper.fetchPlaylistItemsWithApiKey(
                playlistUrlOrId = playlistUrlOrId,
                apiKey = keyToUse,
                existingVideoIds = existingIds,
            )
            if (result.isSuccess) {
                val data = result.getOrThrow()
                _adminState.update {
                    it.copy(
                        isFetchingPlaylistPreview = false,
                        playlistPreviewItems = data.items,
                        playlistSkippedPrivateOrDeleted = data.skippedPrivateOrDeletedCount,
                        playlistDuplicateCount = data.duplicateCount,
                        playlistPagesFetched = data.pagesFetched,
                        playlistPreviewError = if (data.items.isEmpty()) {
                            "لم يتم العثور على مقاطع صالحة في قائمة التشغيل"
                        } else {
                            null
                        },
                    )
                }
            } else {
                _adminState.update {
                    it.copy(
                        isFetchingPlaylistPreview = false,
                        playlistPreviewError = result.exceptionOrNull()?.message ?: "تعذر جلب قائمة التشغيل",
                    )
                }
            }
        }
    }

    fun togglePlaylistPreviewSelection(videoId: String) {
        _adminState.update { state ->
            state.copy(
                playlistPreviewItems = state.playlistPreviewItems.map { item ->
                    if (item.info.videoId == videoId && !item.isDuplicate) {
                        item.copy(selected = !item.selected)
                    } else {
                        item
                    }
                },
            )
        }
    }

    fun setAllPlaylistPreviewSelected(selected: Boolean) {
        _adminState.update { state ->
            state.copy(
                playlistPreviewItems = state.playlistPreviewItems.map { item ->
                    if (item.isDuplicate) item else item.copy(selected = selected)
                },
            )
        }
    }

    fun clearPlaylistPreview() {
        _adminState.update {
            it.copy(
                playlistPreviewItems = emptyList(),
                playlistPreviewError = null,
                playlistSkippedPrivateOrDeleted = 0,
                playlistDuplicateCount = 0,
                playlistPagesFetched = 0,
            )
        }
    }

    fun importSelectedPlaylistDrafts(categoryId: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            val session = _adminState.value.session ?: return@launch
            val selectedEntries = _adminState.value.playlistPreviewItems
                .filter { it.selected && !it.isDuplicate }
                .map { it.info }
            if (selectedEntries.isEmpty()) {
                _adminState.update {
                    it.copy(playlistPreviewError = "يرجى تحديد مقطع واحد على الأقل غير مكرر")
                }
                return@launch
            }
            _adminState.update { it.copy(isImportingBatch = true, statusMessage = null) }
            insertImportedDrafts(session.accessToken, selectedEntries, categoryId) {
                clearPlaylistPreview()
                onDone()
            }
        }
    }

    fun resetBulkOperation() {
        _adminState.update { it.copy(bulkOp = BulkOperationState()) }
    }

    private suspend fun ensureValidAdminToken(forceRefresh: Boolean = false): Result<String> {
        val currentSession = _adminState.value.session
            ?: return Result.failure(IllegalStateException("انتهت جلسة الأدمن، يرجى تسجيل الدخول مرة أخرى"))
        val shouldRefresh = forceRefresh || (currentSession.isExpiringSoon() && currentSession.refreshToken.isNotBlank())
        if (!shouldRefresh) return Result.success(currentSession.accessToken)
        val refreshed = supabaseRepo.refreshAdminSession(currentSession)
        return if (refreshed.isSuccess) {
            val next = refreshed.getOrThrow()
            _adminState.update { it.copy(session = next) }
            Result.success(next.accessToken)
        } else {
            val err = refreshed.exceptionOrNull()
                ?: IllegalStateException("انتهت جلسة الأدمن وتعذر تجديدها")
            if (forceRefresh || currentSession.isExpiringSoon(bufferMillis = 0L)) {
                Result.failure(err)
            } else {
                Result.success(currentSession.accessToken)
            }
        }
    }

    private fun isAuthExpiredError(throwable: Throwable?): Boolean {
        if (throwable is SupabaseRepository.SupabaseHttpException && throwable.code == 401) return true
        val msg = throwable?.message?.lowercase().orEmpty()
        return msg.contains("jwt expired") || msg.contains("invalid jwt") || msg.contains("pgrst301")
    }

    fun refreshAdminDashboard() {
        viewModelScope.launch {
            val tokenRes = ensureValidAdminToken()
            val token = tokenRes.getOrElse { err ->
                _adminState.update { it.copy(statusMessage = err.message) }
                return@launch
            }
            refreshAdminDashboardNow(token)
        }
    }

    fun clearAdminStatusMessage() {
        _adminState.update { it.copy(statusMessage = null) }
    }

    fun loadAdminDashboardData(accessToken: String) {
        viewModelScope.launch {
            refreshAdminDashboardNow(accessToken)
        }
    }

    private suspend fun refreshAdminDashboardNow(accessToken: String) {
        val songsRes = supabaseRepo.fetchAllSongsAdmin(accessToken)
        val catsRes = supabaseRepo.fetchCategories(accessToken)
        val reportsRes = supabaseRepo.fetchReportsAdmin(accessToken)
        val suggestionsRes = supabaseRepo.fetchSuggestionsAdmin(accessToken)
        val annsRes = supabaseRepo.fetchAnnouncementsAdmin(accessToken)

        val sortedFetchedCats = catsRes.getOrNull()
            ?.sortedWith(compareBy<Category>({ it.sortOrder }, { it.name }))
        if (sortedFetchedCats != null) {
            localRepo.saveCachedCategories(sortedFetchedCats)
        } else if (catsRes.isFailure) {
            _adminState.update {
                it.copy(
                    statusMessage = catsRes.exceptionOrNull()?.message
                        ?: "تعذر جلب الأقسام من Supabase",
                )
            }
        }

        _catalogState.update { state ->
            val allSongs = songsRes.getOrElse { state.allAdminSongs }
            val cats = sortedFetchedCats
                ?: state.categories.sortedWith(compareBy<Category>({ it.sortOrder }, { it.name }))
            val anns = annsRes.getOrElse { state.announcements }
            val reports = reportsRes.getOrElse { state.reports }.map { rep ->
                val matchedTitle = allSongs.firstOrNull { it.id == rep.songId }?.title ?: rep.songTitle
                rep.copy(songTitle = matchedTitle)
            }
            val suggestions = suggestionsRes.getOrElse { state.suggestions }
            state.copy(
                categories = cats,
                allAdminSongs = allSongs,
                publishedSongs = allSongs.filter { it.published },
                reports = reports,
                suggestions = suggestions,
                announcements = anns,
            )
        }
    }

    fun fetchYouTubeMetadataForAdmin(urlOrId: String) {
        viewModelScope.launch {
            _adminState.update { it.copy(isFetchingYouTubeMeta = true, statusMessage = null) }
            val res = YouTubeHelper.fetchOEmbedMetadata(urlOrId)
            if (res.isSuccess) {
                _adminState.update {
                    it.copy(
                        isFetchingYouTubeMeta = false,
                        fetchedYouTubeMeta = res.getOrThrow(),
                        statusMessage = "تم جلب العنوان والصورة من يوتيوب",
                    )
                }
            } else {
                _adminState.update {
                    it.copy(
                        isFetchingYouTubeMeta = false,
                        statusMessage = res.exceptionOrNull()?.message ?: "تعذر جلب بيانات الرابط",
                    )
                }
            }
        }
    }

    fun clearFetchedYouTubeMeta() {
        _adminState.update {
            it.copy(
                fetchedYouTubeMeta = null,
                uploadedAudio = null,
                uploadedCoverUrl = null,
                extractedLyricsText = null,
                lyricsExtractionError = null,
            )
        }
    }

    fun uploadAudioForAdmin(fileName: String, bytes: ByteArray, mimeType: String) {
        viewModelScope.launch {
            val token = ensureValidAdminToken().getOrElse { err ->
                _adminState.update { it.copy(statusMessage = err.message ?: "انتهت جلسة الأدمن") }
                return@launch
            }
            _adminState.update { it.copy(isUploadingAudio = true, statusMessage = null) }
            val res = supabaseRepo.uploadAudioFileAdmin(token, fileName, bytes, mimeType)
            if (res.isSuccess) {
                val uploaded = res.getOrThrow()
                _adminState.update {
                    it.copy(
                        isUploadingAudio = false,
                        uploadedAudio = uploaded,
                        statusMessage = "تم رفع الملف الصوتي بنجاح",
                    )
                }
            } else {
                _adminState.update {
                    it.copy(
                        isUploadingAudio = false,
                        statusMessage = res.exceptionOrNull()?.message ?: "تعذر رفع الملف الصوتي",
                    )
                }
            }
        }
    }

    fun uploadCoverImageForAdmin(fileName: String, bytes: ByteArray, mimeType: String) {
        viewModelScope.launch {
            val token = ensureValidAdminToken().getOrElse { err ->
                _adminState.update { it.copy(statusMessage = err.message ?: "انتهت جلسة الأدمن") }
                return@launch
            }
            _adminState.update { it.copy(isUploadingCover = true, statusMessage = null) }
            val res = supabaseRepo.uploadCoverImageAdmin(token, fileName, bytes, mimeType)
            if (res.isSuccess) {
                val uploaded = res.getOrThrow()
                _adminState.update {
                    it.copy(
                        isUploadingCover = false,
                        uploadedCoverUrl = uploaded.publicUrl,
                        statusMessage = "تم رفع صورة الغلاف بنجاح",
                    )
                }
            } else {
                _adminState.update {
                    it.copy(
                        isUploadingCover = false,
                        statusMessage = res.exceptionOrNull()?.message ?: "تعذر رفع صورة الغلاف",
                    )
                }
            }
        }
    }

    fun generateCoverForAdmin(songTitle: String) {
        viewModelScope.launch {
            _adminState.update { it.copy(isGeneratingCover = true, statusMessage = null) }
            val generated = GeminiImageHelper.generateCoverForTitle(
                apiKey = secureKeyStore.loadGeminiApiKey(),
                songTitle = songTitle,
            )
            val token = ensureValidAdminToken().getOrElse { err ->
                // Even if session expired, save locally to cacheDir won't upload; inform admin clearly
                _adminState.update {
                    it.copy(
                        isGeneratingCover = false,
                        statusMessage = err.message ?: "انتهت جلسة الأدمن، يرجى تسجيل الدخول لرفع الغلاف",
                    )
                }
                return@launch
            }
            val uploadRes = supabaseRepo.uploadCoverImageAdmin(
                accessToken = token,
                originalFileName = generated.fileName,
                bytes = generated.bytes,
                mimeType = generated.mimeType,
            )
            if (uploadRes.isSuccess) {
                val uploaded = uploadRes.getOrThrow()
                _adminState.update {
                    it.copy(
                        isGeneratingCover = false,
                        uploadedCoverUrl = uploaded.publicUrl,
                        statusMessage = generated.note ?: "تم إنشاء ورفع صورة الغلاف بنجاح",
                    )
                }
            } else {
                _adminState.update {
                    it.copy(
                        isGeneratingCover = false,
                        statusMessage = uploadRes.exceptionOrNull()?.message
                            ?: "تم إنشاء الغلاف ولكن تعذر رفعه إلى Supabase Storage",
                    )
                }
            }
        }
    }

    suspend fun generateCoverForBulkItem(songTitle: String): Result<String> {
        return runCatching {
            val generated = GeminiImageHelper.generateCoverForTitle(
                apiKey = secureKeyStore.loadGeminiApiKey(),
                songTitle = songTitle,
            )
            val dir = File(getApplication<Application>().cacheDir, "generated_covers").apply {
                if (!exists()) mkdirs()
            }
            val target = File(dir, generated.fileName)
            target.writeBytes(generated.bytes)
            Uri.fromFile(target).toString()
        }
    }

    suspend fun extractLyricsForBulkItem(
        item: BulkMp3Item,
        language: LyricsLanguage = LyricsLanguage.BOTH,
    ): Result<String> {
        val key = secureKeyStore.loadGeminiApiKey()
        if (key.isBlank()) {
            return Result.failure(
                IllegalStateException("لا يوجد مفتاح Gemini محفوظ على جهازك — أضفه من محرر النشيد أولاً"),
            )
        }
        val bytesRes = AudioMetadataHelper.readAudioBytes(getApplication(), item.uriString)
        if (bytesRes.isFailure) {
            return Result.failure(bytesRes.exceptionOrNull() ?: IllegalStateException("تعذر قراءة الملف الصوتي"))
        }
        val extracted = GeminiLyricsHelper.extractLyricsFromAudio(
            apiKey = key,
            audioBytes = bytesRes.getOrThrow(),
            audioMimeType = item.mimeType,
            audioUrl = null,
            modelId = secureKeyStore.loadGeminiModelId(),
            language = language,
        )
        return extracted.map { it.rawLrcText }
    }

    fun importSoundCloudDrafts(
        tracks: List<SoundCloudTrackPreview>,
        categoryId: String?,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val session = _adminState.value.session ?: return@launch
            val existingUrls = _catalogState.value.allAdminSongs
                .filter { it.isSoundCloud && !it.trackUrl.isNullOrBlank() }
                .map { normalizeSoundCloudUrl(it.trackUrl.orEmpty()) }
                .toSet()

            val toInsert = tracks.filter { t ->
                t.isSelected && !t.isDuplicate && normalizeSoundCloudUrl(t.trackUrl) !in existingUrls
            }
            if (toInsert.isEmpty()) {
                _adminState.update {
                    it.copy(statusMessage = "لا توجد مقاطع SoundCloud جديدة محددة للاستيراد")
                }
                return@launch
            }

            _adminState.update { it.copy(isImportingSoundCloud = true, statusMessage = null) }
            var order = (_catalogState.value.allAdminSongs.maxOfOrNull { it.sortOrder } ?: 0) + 1
            var insertedCount = 0
            var failedCount = 0

            for (track in toInsert) {
                val song = Song(
                    id = "",
                    categoryId = categoryId,
                    title = track.title.trim(),
                    youtubeId = "",
                    thumbnailUrl = track.artworkUrl.takeIf { it.isNotBlank() },
                    keywords = "SoundCloud",
                    sourcePermission = "SoundCloud — تشغيل عبر المشغل الرسمي المضمّن فقط",
                    noMusic = false,
                    published = false,
                    featured = false,
                    sortOrder = order++,
                    localDurationSeconds = (track.durationMs / 1000L).toInt().coerceAtLeast(1),
                    mediaType = SongMediaType.SOUNDCLOUD,
                    source = "soundcloud",
                    trackUrl = track.trackUrl.trim(),
                )
                val res = supabaseRepo.upsertSongAdmin(session.accessToken, song, isNew = true)
                if (res.isSuccess) {
                    insertedCount++
                } else {
                    failedCount++
                }
            }

            _adminState.update {
                it.copy(
                    isImportingSoundCloud = false,
                    statusMessage = if (failedCount > 0) {
                        "تم حفظ $insertedCount مسودة SoundCloud (تعذر حفظ $failedCount)"
                    } else {
                        "تم حفظ $insertedCount مسودة SoundCloud بنجاح"
                    },
                )
            }
            loadAdminDashboardData(session.accessToken)
            showMessage("تم استيراد $insertedCount مقطع SoundCloud كمسودات")
            if (insertedCount > 0) onDone()
        }
    }

    fun uploadBulkMp3Files(
        items: List<BulkMp3Item>,
        categoryId: String?,
        sourcePermission: String,
        publishNow: Boolean,
        confirmedNoMusic: Boolean,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val session = _adminState.value.session ?: return@launch
            if (items.isEmpty()) {
                _adminState.update { it.copy(bulkMp3Error = "يرجى اختيار ملف MP3 واحد على الأقل") }
                return@launch
            }
            val cleanPermission = sourcePermission.trim()
            if (cleanPermission.isBlank()) {
                _adminState.update { it.copy(bulkMp3Error = "حقل المصدر والإذن إلزامي لرفع الملفات الصوتية") }
                return@launch
            }
            val canPublish = publishNow && confirmedNoMusic
            _adminState.update {
                it.copy(
                    isUploadingBulkMp3 = true,
                    bulkMp3UploadedCount = 0,
                    bulkMp3TotalCount = items.size,
                    bulkMp3FailedCount = 0,
                    bulkMp3CurrentFile = "",
                    bulkMp3Error = null,
                    statusMessage = null,
                )
            }

            val context = getApplication<Application>()
            var order = (_catalogState.value.allAdminSongs.maxOfOrNull { it.sortOrder } ?: 0) + 1
            var successCount = 0
            var failCount = 0
            var lastErr: String? = null
            var latestToken: String = session.accessToken
            val uploadedCoversByUri = mutableMapOf<String, String>()

            items.forEachIndexed { _, item ->
                val tokenRes = ensureValidAdminToken()
                if (tokenRes.isFailure) {
                    failCount++
                    lastErr = tokenRes.exceptionOrNull()?.message ?: "انتهت جلسة الأدمن"
                    return@forEachIndexed
                }
                latestToken = tokenRes.getOrThrow()

                _adminState.update {
                    it.copy(
                        bulkMp3CurrentFile = item.title.ifBlank { item.originalFileName },
                        bulkMp3UploadedCount = successCount,
                        bulkMp3FailedCount = failCount,
                    )
                }
                val bytesRes = AudioMetadataHelper.readAudioBytes(context, item.uriString)
                if (bytesRes.isFailure) {
                    failCount++
                    lastErr = bytesRes.exceptionOrNull()?.message
                    return@forEachIndexed
                }
                val uploadRes = supabaseRepo.uploadAudioFileAdmin(
                    accessToken = latestToken,
                    originalFileName = item.originalFileName,
                    bytes = bytesRes.getOrThrow(),
                    mimeType = item.mimeType,
                )
                if (uploadRes.isFailure) {
                    failCount++
                    lastErr = uploadRes.exceptionOrNull()?.message
                    return@forEachIndexed
                }
                val uploaded = uploadRes.getOrThrow()

                // Upload cover image if provided (cached per URI so shared covers upload once)
                var coverPublicUrl: String? = null
                val coverUri = item.coverUriString?.takeIf { it.isNotBlank() }
                if (coverUri != null) {
                    coverPublicUrl = uploadedCoversByUri[coverUri]
                    if (coverPublicUrl == null) {
                        val imgRes = AudioMetadataHelper.readImageFile(context, coverUri)
                        if (imgRes.isSuccess) {
                            val (imgName, imgBytes, imgMime) = imgRes.getOrThrow()
                            val coverUpRes = supabaseRepo.uploadCoverImageAdmin(
                                accessToken = latestToken,
                                originalFileName = imgName,
                                bytes = imgBytes,
                                mimeType = imgMime,
                            )
                            if (coverUpRes.isSuccess) {
                                coverPublicUrl = coverUpRes.getOrThrow().publicUrl
                                uploadedCoversByUri[coverUri] = coverPublicUrl
                            } else {
                                lastErr = lastErr ?: coverUpRes.exceptionOrNull()?.message
                            }
                        } else {
                            lastErr = lastErr ?: imgRes.exceptionOrNull()?.message
                        }
                    }
                }

                val cleanLyrics = item.lyrics.trim().takeIf { it.isNotBlank() }
                val parsedLines = if (cleanLyrics != null) {
                    SyncedLyricsHelper.parseFromText(cleanLyrics)
                } else {
                    emptyList()
                }
                val syncedJson = if (SyncedLyricsHelper.hasSyncedTimestamps(parsedLines)) {
                    SyncedLyricsHelper.serializeToSyncedJson(parsedLines)
                } else {
                    null
                }

                val song = Song(
                    id = "",
                    categoryId = categoryId,
                    title = item.title.trim().ifBlank { item.originalFileName.substringBeforeLast('.') },
                    youtubeId = "",
                    thumbnailUrl = coverPublicUrl,
                    keywords = null,
                    sourcePermission = cleanPermission,
                    noMusic = confirmedNoMusic,
                    published = canPublish,
                    featured = false,
                    sortOrder = order++,
                    localDurationSeconds = item.durationSeconds.coerceAtLeast(1),
                    mediaType = SongMediaType.AUDIO,
                    source = "audio",
                    audioUrl = uploaded.publicUrl,
                    audioStoragePath = uploaded.storagePath,
                    lyrics = cleanLyrics,
                    syncedLyrics = syncedJson,
                )
                val saveRes = supabaseRepo.upsertSongAdmin(latestToken, song, isNew = true)
                if (saveRes.isSuccess) {
                    successCount++
                } else {
                    failCount++
                    lastErr = saveRes.exceptionOrNull()?.message
                }
                _adminState.update {
                    it.copy(
                        bulkMp3UploadedCount = successCount,
                        bulkMp3FailedCount = failCount,
                    )
                }
            }

            _adminState.update {
                it.copy(
                    isUploadingBulkMp3 = false,
                    bulkMp3CurrentFile = "",
                    bulkMp3Error = if (successCount == 0) (lastErr ?: "تعذر رفع الملفات الصوتية") else null,
                    statusMessage = if (failCount > 0) {
                        "تم رفع $successCount من ${items.size} ملف (فشل $failCount)" +
                            (lastErr?.let { err -> " — $err" } ?: "")
                    } else {
                        "تم رفع $successCount ملف صوتي بنجاح"
                    },
                )
            }
            refreshAdminDashboardNow(latestToken)
            if (successCount > 0) {
                showMessage("تم رفع $successCount ملف صوتي بنجاح")
                if (failCount == 0) onDone()
            }
        }
    }

    fun importPlaylistAsDrafts(playlistUrlOrId: String, categoryId: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            val session = _adminState.value.session ?: return@launch
            _adminState.update { it.copy(isImportingBatch = true, statusMessage = null) }
            val res = YouTubeHelper.fetchPlaylistEntries(playlistUrlOrId)
            if (res.isFailure) {
                _adminState.update {
                    it.copy(
                        isImportingBatch = false,
                        statusMessage = res.exceptionOrNull()?.message ?: "تعذر قراءة قائمة التشغيل",
                    )
                }
                return@launch
            }
            val entries = res.getOrThrow()
            insertImportedDrafts(session.accessToken, entries, categoryId, onDone)
        }
    }

    fun importBatchLinksAsDrafts(rawLinksText: String, categoryId: String?, onDone: () -> Unit) {
        viewModelScope.launch {
            val session = _adminState.value.session ?: return@launch
            _adminState.update { it.copy(isImportingBatch = true, statusMessage = null) }
            val entries = YouTubeHelper.fetchBatchMetadata(rawLinksText)
            if (entries.isEmpty()) {
                _adminState.update {
                    it.copy(
                        isImportingBatch = false,
                        statusMessage = "لم يتم العثور على روابط يوتيوب صالحة",
                    )
                }
                return@launch
            }
            insertImportedDrafts(session.accessToken, entries, categoryId, onDone)
        }
    }

    private suspend fun insertImportedDrafts(
        accessToken: String,
        entries: List<YouTubeOEmbedInfo>,
        categoryId: String?,
        onDone: () -> Unit,
    ) {
        val existingVideoIds = _catalogState.value.allAdminSongs.map { it.youtubeId }.toSet()
        var order = (_catalogState.value.allAdminSongs.maxOfOrNull { it.sortOrder } ?: 0) + 1
        var addedCount = 0

        for (item in entries) {
            if (item.videoId in existingVideoIds) continue
            val draft = Song(
                id = "",
                categoryId = categoryId,
                title = item.title.ifBlank { "نشيد (${item.videoId})" },
                youtubeId = item.videoId,
                thumbnailUrl = item.thumbnailUrl,
                sourcePermission = if (item.authorName.isNotBlank()) "قناة: ${item.authorName} - مسودة مستوردة" else null,
                noMusic = false,
                published = false,
                featured = false,
                sortOrder = order++,
            )
            if (supabaseRepo.upsertSongAdmin(accessToken, draft, isNew = true).isSuccess) {
                addedCount++
            }
        }
        loadAdminDashboardData(accessToken)
        _adminState.update {
            it.copy(
                isImportingBatch = false,
                statusMessage = "تم استيراد $addedCount نشيد كمسودة (يتطلب تأكيد الخلو من الموسيقى قبل النشر)",
            )
        }
        onDone()
    }

    fun saveSongAdmin(song: Song, isNew: Boolean, onDone: () -> Unit) {
        if (song.published && !song.noMusic) {
            _adminState.update {
                it.copy(statusMessage = "لا يمكن نشر النشيد قبل تأكيد خلوه من الموسيقى")
            }
            return
        }
        viewModelScope.launch {
            val session = _adminState.value.session ?: return@launch
            _adminState.update { it.copy(isSaving = true, statusMessage = null) }
            val result = supabaseRepo.upsertSongAdmin(session.accessToken, song, isNew)
            if (result.isSuccess) {
                _adminState.update { it.copy(isSaving = false, statusMessage = "تم حفظ النشيد بنجاح") }
                loadAdminDashboardData(session.accessToken)
                onDone()
            } else {
                _adminState.update {
                    it.copy(
                        isSaving = false,
                        statusMessage = result.exceptionOrNull()?.message ?: "تعذر حفظ النشيد",
                    )
                }
            }
        }
    }

    fun deleteSongAdmin(songId: String) {
        viewModelScope.launch {
            val session = _adminState.value.session ?: return@launch
            val storagePath = _catalogState.value.allAdminSongs
                .firstOrNull { it.id == songId }
                ?.audioStoragePath
            val result = supabaseRepo.deleteSongAdmin(session.accessToken, songId, storagePath)
            if (result.isSuccess) {
                audioDownloadManager.deleteDownload(songId)
                loadAdminDashboardData(session.accessToken)
                showMessage("تم حذف النشيد")
            } else {
                showMessage(result.exceptionOrNull()?.message ?: "تعذر الحذف")
            }
        }
    }

    // --- Bulk Admin Actions & Drag-and-Drop Reorder ---

    private suspend fun runBulkUpdateInBatches(
        songIds: Set<String>,
        fields: JSONObject,
        successVerb: String,
        failureVerb: String,
        onDone: () -> Unit,
    ) {
        val cleanIds = songIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanIds.isEmpty()) return
        if (_adminState.value.bulkOp.active) return

        val chunks = cleanIds.chunked(SupabaseRepository.BULK_BATCH_SIZE)
        _adminState.update {
            it.copy(
                isSaving = true,
                statusMessage = null,
                bulkOp = BulkOperationState(
                    active = true,
                    finished = false,
                    totalItems = cleanIds.size,
                    processedItems = 0,
                    succeededItems = 0,
                    failedItems = 0,
                    currentBatch = 0,
                    totalBatches = chunks.size,
                    errorMessage = null,
                ),
            )
        }

        var succeeded = 0
        var failed = 0
        var processed = 0
        var firstError: String? = null
        var latestToken: String? = _adminState.value.session?.accessToken

        for ((idx, chunk) in chunks.withIndex()) {
            val batchNum = idx + 1
            _adminState.update { state ->
                state.copy(bulkOp = state.bulkOp.copy(currentBatch = batchNum))
            }

            val tokenRes = ensureValidAdminToken()
            if (tokenRes.isFailure) {
                val errMsg = tokenRes.exceptionOrNull()?.message
                    ?: "انتهت جلسة الأدمن وتعذر تجديدها"
                firstError = firstError ?: errMsg
                val remaining = cleanIds.size - processed
                failed += remaining
                processed = cleanIds.size
                _adminState.update { state ->
                    state.copy(
                        bulkOp = state.bulkOp.copy(
                            processedItems = processed,
                            succeededItems = succeeded,
                            failedItems = failed,
                            errorMessage = firstError,
                        ),
                    )
                }
                break
            }

            var activeToken = tokenRes.getOrThrow()
            latestToken = activeToken
            var res = supabaseRepo.bulkUpdateSongsBatchAdmin(activeToken, chunk, fields)

            if (res.isFailure && isAuthExpiredError(res.exceptionOrNull())) {
                val refreshedRes = ensureValidAdminToken(forceRefresh = true)
                if (refreshedRes.isSuccess) {
                    activeToken = refreshedRes.getOrThrow()
                    latestToken = activeToken
                    res = supabaseRepo.bulkUpdateSongsBatchAdmin(activeToken, chunk, fields)
                } else {
                    res = Result.failure(
                        refreshedRes.exceptionOrNull()
                            ?: IllegalStateException("انتهت جلسة الأدمن، يرجى تسجيل الدخول مجدداً"),
                    )
                }
            }

            processed += chunk.size
            if (res.isSuccess) {
                val affected = res.getOrDefault(0).coerceIn(0, chunk.size)
                succeeded += affected
                val missing = (chunk.size - affected).coerceAtLeast(0)
                if (missing > 0) {
                    failed += missing
                    if (firstError == null) {
                        firstError = "لم يحدّث Supabase سوى $affected من ${chunk.size} في الدفعة $batchNum (تحقق من صلاحية الأدمن أو سياسة RLS)"
                    }
                }
            } else {
                failed += chunk.size
                val errMsg = res.exceptionOrNull()?.message ?: "$failureVerb (دفعة $batchNum)"
                if (firstError == null) {
                    firstError = "دفعة $batchNum/${chunks.size}: $errMsg"
                }
            }

            _adminState.update { state ->
                state.copy(
                    bulkOp = state.bulkOp.copy(
                        processedItems = processed,
                        succeededItems = succeeded,
                        failedItems = failed,
                        errorMessage = firstError,
                    ),
                )
            }
        }

        if (!latestToken.isNullOrBlank()) {
            refreshAdminDashboardNow(latestToken)
        }

        val summary = if (failed > 0) {
            "نجح $succeeded وفشل $failed من أصل ${cleanIds.size}" +
                (firstError?.let { " — $it" } ?: "")
        } else {
            "$successVerb $succeeded نشيد بنجاح"
        }

        _adminState.update {
            it.copy(
                isSaving = false,
                statusMessage = summary,
                bulkOp = it.bulkOp.copy(
                    active = false,
                    finished = true,
                    processedItems = processed,
                    succeededItems = succeeded,
                    failedItems = failed,
                    errorMessage = firstError,
                ),
            )
        }

        if (failed == 0) {
            showMessage(summary)
            resetBulkOperation()
            onDone()
        }
    }

    fun bulkPublishSongsAdmin(
        songIds: Set<String>,
        confirmedNoMusic: Boolean,
        onDone: () -> Unit,
    ) {
        if (!confirmedNoMusic) {
            _adminState.update {
                it.copy(
                    statusMessage = "يجب تأكيد أن جميع الأناشيد المحددة بدون موسيقى قبل النشر الجماعي",
                    bulkOp = BulkOperationState(
                        active = false,
                        finished = true,
                        totalItems = songIds.size,
                        failedItems = songIds.size,
                        errorMessage = "يجب تأكيد أن جميع الأناشيد المحددة بدون موسيقى قبل النشر الجماعي",
                    ),
                )
            }
            return
        }
        if (songIds.isEmpty()) return
        viewModelScope.launch {
            val fields = JSONObject()
                .put("no_music", true)
                .put("published", true)
            runBulkUpdateInBatches(
                songIds = songIds,
                fields = fields,
                successVerb = "تم نشر",
                failureVerb = "تعذر النشر الجماعي",
                onDone = onDone,
            )
        }
    }

    fun bulkMoveSongsAdmin(
        songIds: Set<String>,
        targetCategoryId: String?,
        onDone: () -> Unit,
    ) {
        if (songIds.isEmpty()) return
        viewModelScope.launch {
            val fields = JSONObject().put(
                "category_id",
                targetCategoryId?.takeIf { it.isNotBlank() } ?: JSONObject.NULL,
            )
            runBulkUpdateInBatches(
                songIds = songIds,
                fields = fields,
                successVerb = "تم نقل",
                failureVerb = "تعذر النقل الجماعي",
                onDone = onDone,
            )
        }
    }

    fun bulkEditSongsAdmin(
        songIds: Set<String>,
        categoryId: String?,
        keywords: String?,
        sourcePermission: String?,
        setNoMusicTrue: Boolean,
        setDraftOnly: Boolean,
        onDone: () -> Unit,
    ) {
        if (songIds.isEmpty()) return
        val fields = JSONObject()
        if (!categoryId.isNullOrBlank()) fields.put("category_id", categoryId)
        if (!keywords.isNullOrBlank()) fields.put("keywords", keywords.trim())
        if (!sourcePermission.isNullOrBlank()) fields.put("source_permission", sourcePermission.trim())
        if (setNoMusicTrue) fields.put("no_music", true)
        if (setDraftOnly) fields.put("published", false)
        if (fields.length() == 0) {
            _adminState.update {
                it.copy(
                    statusMessage = "لم يتم تغيير أي حقل للتعديل الجماعي",
                    bulkOp = BulkOperationState(
                        active = false,
                        finished = true,
                        totalItems = songIds.size,
                        errorMessage = "لم يتم تغيير أي حقل للتعديل الجماعي",
                    ),
                )
            }
            return
        }
        viewModelScope.launch {
            runBulkUpdateInBatches(
                songIds = songIds,
                fields = fields,
                successVerb = "تم تعديل",
                failureVerb = "تعذر التعديل الجماعي",
                onDone = onDone,
            )
        }
    }

    fun bulkDeleteSongsAdmin(songIds: Set<String>, onDone: () -> Unit) {
        if (songIds.isEmpty()) return
        viewModelScope.launch {
            if (_adminState.value.bulkOp.active) return@launch
            val targets = _catalogState.value.allAdminSongs
                .filter { it.id in songIds }
                .distinctBy { it.id }
            if (targets.isEmpty()) {
                _adminState.update {
                    it.copy(
                        bulkOp = BulkOperationState(
                            active = false,
                            finished = true,
                            errorMessage = "لم يتم العثور على الأناشيد المحددة في القائمة الحالية",
                        ),
                    )
                }
                return@launch
            }

            val chunks = targets.chunked(SupabaseRepository.BULK_BATCH_SIZE)
            _adminState.update {
                it.copy(
                    isSaving = true,
                    statusMessage = null,
                    bulkOp = BulkOperationState(
                        active = true,
                        finished = false,
                        totalItems = targets.size,
                        processedItems = 0,
                        succeededItems = 0,
                        failedItems = 0,
                        currentBatch = 0,
                        totalBatches = chunks.size,
                        errorMessage = null,
                    ),
                )
            }

            var succeeded = 0
            var failed = 0
            var processed = 0
            var firstError: String? = null
            var latestToken: String? = _adminState.value.session?.accessToken

            for ((idx, chunk) in chunks.withIndex()) {
                val batchNum = idx + 1
                _adminState.update { state ->
                    state.copy(bulkOp = state.bulkOp.copy(currentBatch = batchNum))
                }

                val tokenRes = ensureValidAdminToken()
                if (tokenRes.isFailure) {
                    val errMsg = tokenRes.exceptionOrNull()?.message
                        ?: "انتهت جلسة الأدمن وتعذر تجديدها"
                    firstError = firstError ?: errMsg
                    failed += (targets.size - processed)
                    processed = targets.size
                    _adminState.update { state ->
                        state.copy(
                            bulkOp = state.bulkOp.copy(
                                processedItems = processed,
                                succeededItems = succeeded,
                                failedItems = failed,
                                errorMessage = firstError,
                            ),
                        )
                    }
                    break
                }

                var activeToken = tokenRes.getOrThrow()
                latestToken = activeToken
                var res = supabaseRepo.bulkDeleteSongsBatchAdmin(activeToken, chunk)

                if (res.isFailure && isAuthExpiredError(res.exceptionOrNull())) {
                    val refreshedRes = ensureValidAdminToken(forceRefresh = true)
                    if (refreshedRes.isSuccess) {
                        activeToken = refreshedRes.getOrThrow()
                        latestToken = activeToken
                        res = supabaseRepo.bulkDeleteSongsBatchAdmin(activeToken, chunk)
                    } else {
                        res = Result.failure(
                            refreshedRes.exceptionOrNull()
                                ?: IllegalStateException("انتهت جلسة الأدمن، يرجى تسجيل الدخول مجدداً"),
                        )
                    }
                }

                processed += chunk.size
                if (res.isSuccess) {
                    val deletedIds = res.getOrDefault(emptyList())
                    deletedIds.forEach { audioDownloadManager.deleteDownload(it) }
                    val deletedCount = deletedIds.size.coerceIn(0, chunk.size)
                    succeeded += deletedCount
                    val missing = (chunk.size - deletedCount).coerceAtLeast(0)
                    if (missing > 0) {
                        failed += missing
                        if (firstError == null) {
                            firstError = "لم يُحذف سوى $deletedCount من ${chunk.size} في الدفعة $batchNum (تحقق من صلاحية الأدمن أو RLS)"
                        }
                    }
                } else {
                    failed += chunk.size
                    val errMsg = res.exceptionOrNull()?.message ?: "تعذر الحذف الجماعي (دفعة $batchNum)"
                    if (firstError == null) {
                        firstError = "دفعة $batchNum/${chunks.size}: $errMsg"
                    }
                }

                _adminState.update { state ->
                    state.copy(
                        bulkOp = state.bulkOp.copy(
                            processedItems = processed,
                            succeededItems = succeeded,
                            failedItems = failed,
                            errorMessage = firstError,
                        ),
                    )
                }
            }

            if (!latestToken.isNullOrBlank()) {
                refreshAdminDashboardNow(latestToken)
            }

            val summary = if (failed > 0) {
                "تم حذف $succeeded وفشل $failed من أصل ${targets.size}" +
                    (firstError?.let { " — $it" } ?: "")
            } else {
                "تم حذف $succeeded نشيد بنجاح"
            }

            _adminState.update {
                it.copy(
                    isSaving = false,
                    statusMessage = summary,
                    bulkOp = it.bulkOp.copy(
                        active = false,
                        finished = true,
                        processedItems = processed,
                        succeededItems = succeeded,
                        failedItems = failed,
                        errorMessage = firstError,
                    ),
                )
            }

            if (failed == 0) {
                showMessage(summary)
                resetBulkOperation()
                onDone()
            }
        }
    }

    fun reorderSongsAdmin(reorderedSongs: List<Song>) {
        if (reorderedSongs.isEmpty()) return
        val normalized = reorderedSongs.mapIndexed { idx, song -> song.copy(sortOrder = idx + 1) }
        // Optimistic UI update
        _catalogState.update { state ->
            state.copy(
                allAdminSongs = normalized,
                publishedSongs = normalized.filter { it.published },
            )
        }
        viewModelScope.launch {
            val session = _adminState.value.session ?: return@launch
            val orderPairs = normalized.map { it.id to it.sortOrder }
            val res = supabaseRepo.updateSongsSortOrderAdmin(session.accessToken, orderPairs)
            if (res.isSuccess) {
                _adminState.update { it.copy(statusMessage = "تم حفظ ترتيب الأناشيد") }
            } else {
                _adminState.update {
                    it.copy(statusMessage = res.exceptionOrNull()?.message ?: "تعذر حفظ الترتيب الجديد")
                }
                loadAdminDashboardData(session.accessToken)
            }
        }
    }

    fun deleteSuggestionAdmin(suggestionId: String) {
        viewModelScope.launch {
            val session = _adminState.value.session ?: return@launch
            val res = supabaseRepo.deleteSuggestionAdmin(session.accessToken, suggestionId)
            if (res.isSuccess) {
                loadAdminDashboardData(session.accessToken)
                showMessage("تم حذف الاقتراح")
            } else {
                showMessage(res.exceptionOrNull()?.message ?: "تعذر حذف الاقتراح")
            }
        }
    }

    fun saveCategoryAdmin(category: Category, isNew: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            val session = _adminState.value.session ?: return@launch
            if (category.name.trim().isBlank()) {
                _adminState.update { it.copy(statusMessage = "يرجى إدخال اسم القسم") }
                return@launch
            }
            _adminState.update { it.copy(isSaving = true, statusMessage = null) }
            val result = supabaseRepo.upsertCategoryAdmin(session.accessToken, category, isNew)
            if (result.isSuccess) {
                val saved = result.getOrThrow()
                val updatedList = (_catalogState.value.categories.filterNot { it.id == saved.id } + saved)
                    .sortedWith(compareBy<Category>({ it.sortOrder }, { it.name }))
                localRepo.saveCachedCategories(updatedList)
                _catalogState.update { it.copy(categories = updatedList) }
                _adminState.update { it.copy(isSaving = false, statusMessage = null) }
                loadAdminDashboardData(session.accessToken)
                showMessage(if (isNew) "تم إضافة القسم بنجاح" else "تم تعديل القسم بنجاح")
                onDone()
            } else {
                _adminState.update {
                    it.copy(
                        isSaving = false,
                        statusMessage = result.exceptionOrNull()?.message ?: "تعذر حفظ القسم",
                    )
                }
            }
        }
    }

    fun moveCategoryOrderAdmin(categoryId: String, delta: Int) {
        viewModelScope.launch {
            val session = _adminState.value.session ?: return@launch
            val current = _catalogState.value.categories
                .sortedWith(compareBy<Category>({ it.sortOrder }, { it.name }))
                .toMutableList()
            val index = current.indexOfFirst { it.id == categoryId }
            val target = index + delta
            if (index == -1 || target !in current.indices) return@launch

            val item = current.removeAt(index)
            current.add(target, item)
            val reindexed = current.mapIndexed { idx, cat -> cat.copy(sortOrder = idx + 1) }

            _catalogState.update { it.copy(categories = reindexed) }
            localRepo.saveCachedCategories(reindexed)

            val res = supabaseRepo.reorderCategoriesAdmin(
                accessToken = session.accessToken,
                orderPairs = reindexed.map { it.id to it.sortOrder },
            )
            if (res.isSuccess) {
                loadAdminDashboardData(session.accessToken)
            } else {
                showMessage(res.exceptionOrNull()?.message ?: "تعذر حفظ ترتيب الأقسام")
                loadAdminDashboardData(session.accessToken)
            }
        }
    }

    fun deleteCategoryAdmin(categoryId: String) {
        viewModelScope.launch {
            val session = _adminState.value.session ?: return@launch
            val result = supabaseRepo.deleteCategoryAdmin(session.accessToken, categoryId)
            if (result.isSuccess) {
                val updated = _catalogState.value.categories
                    .filterNot { it.id == categoryId }
                    .sortedWith(compareBy<Category>({ it.sortOrder }, { it.name }))
                localRepo.saveCachedCategories(updated)
                _catalogState.update { it.copy(categories = updated) }
                loadAdminDashboardData(session.accessToken)
                showMessage("تم حذف القسم")
            } else {
                showMessage(result.exceptionOrNull()?.message ?: "تعذر حذف القسم")
            }
        }
    }

    fun deleteReportAdmin(reportId: String) {
        viewModelScope.launch {
            val session = _adminState.value.session ?: return@launch
            val res = supabaseRepo.deleteReportAdmin(session.accessToken, reportId)
            if (res.isSuccess) {
                loadAdminDashboardData(session.accessToken)
                showMessage("تمت إزالة البلاغ")
            } else {
                showMessage(res.exceptionOrNull()?.message ?: "تعذر حذف البلاغ")
            }
        }
    }

    fun saveAnnouncementAdmin(announcement: AppAnnouncement, isNew: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            val session = _adminState.value.session ?: return@launch
            _adminState.update { it.copy(isSaving = true, statusMessage = null) }
            val res = supabaseRepo.upsertAnnouncementAdmin(session.accessToken, announcement, isNew)
            if (res.isSuccess) {
                _adminState.update { it.copy(isSaving = false, statusMessage = "تم حفظ الإعلان") }
                loadAdminDashboardData(session.accessToken)
                onDone()
            } else {
                _adminState.update {
                    it.copy(
                        isSaving = false,
                        statusMessage = res.exceptionOrNull()?.message ?: "تعذر حفظ الإعلان",
                    )
                }
            }
        }
    }

    fun deleteAnnouncementAdmin(announcementId: String) {
        viewModelScope.launch {
            val session = _adminState.value.session ?: return@launch
            val res = supabaseRepo.deleteAnnouncementAdmin(session.accessToken, announcementId)
            if (res.isSuccess) {
                loadAdminDashboardData(session.accessToken)
                showMessage("تم حذف الإعلان")
            } else {
                showMessage(res.exceptionOrNull()?.message ?: "تعذر حذف الإعلان")
            }
        }
    }

    fun buildBackupJson(): String {
        val state = _catalogState.value
        val songs = state.allAdminSongs.ifEmpty { state.publishedSongs }
        return supabaseRepo.buildBackupJson(state.categories, songs, state.announcements)
    }

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            val session = _adminState.value.session ?: return@launch
            val parsedRes = supabaseRepo.parseBackupJson(rawJson)
            if (parsedRes.isFailure) {
                _adminState.update {
                    it.copy(statusMessage = parsedRes.exceptionOrNull()?.message ?: "ملف JSON غير صالح")
                }
                return@launch
            }
            val parsed = parsedRes.getOrThrow()
            _adminState.update { it.copy(isSaving = true, statusMessage = "جاري استيراد النسخة الاحتياطية...") }

            val catMap = mutableMapOf<String, String>()
            val existingCats = supabaseRepo.fetchCategories().getOrElse { _catalogState.value.categories }
            for (cat in parsed.categories) {
                val match = existingCats.firstOrNull { it.name.equals(cat.name, ignoreCase = true) }
                if (match != null) {
                    catMap[cat.id] = match.id
                } else {
                    val created = supabaseRepo.upsertCategoryAdmin(session.accessToken, cat, isNew = true).getOrNull()
                    if (created != null) catMap[cat.id] = created.id
                }
            }

            val existingSongs = supabaseRepo.fetchAllSongsAdmin(session.accessToken).getOrElse { _catalogState.value.allAdminSongs }
            val existingKeys = existingSongs.map { "${it.mediaType.rawValue}:${it.youtubeId.ifBlank { it.audioUrl.orEmpty() }}" }.toSet()
            var importedSongs = 0
            for (song in parsed.songs) {
                val key = "${song.mediaType.rawValue}:${song.youtubeId.ifBlank { song.audioUrl.orEmpty() }}"
                if (key in existingKeys) continue
                val mappedCat = song.categoryId?.let { catMap[it] ?: it }
                val safeSong = song.copy(
                    categoryId = mappedCat,
                    published = song.published && song.noMusic,
                )
                if (supabaseRepo.upsertSongAdmin(session.accessToken, safeSong, isNew = true).isSuccess) {
                    importedSongs++
                }
            }

            var importedAnnouncements = 0
            for (ann in parsed.announcements) {
                if (supabaseRepo.upsertAnnouncementAdmin(session.accessToken, ann, isNew = true).isSuccess) {
                    importedAnnouncements++
                }
            }

            loadAdminDashboardData(session.accessToken)
            _adminState.update {
                it.copy(
                    isSaving = false,
                    statusMessage = "تم استيراد $importedSongs نشيد و $importedAnnouncements إعلان بنجاح",
                )
            }
        }
    }

    // --- In-App GitHub Releases Updater ---

    fun checkForUpdates(manual: Boolean) {
        if (_updateState.value.isChecking) return
        viewModelScope.launch {
            _updateState.update {
                it.copy(
                    isChecking = true,
                    settingsStatusMessage = if (manual) "جاري التحقق من التحديثات..." else it.settingsStatusMessage,
                )
            }
            when (val result = AppUpdater.checkLatestRelease(networkMonitor)) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            availableUpdate = result.update,
                            showUpdateDialog = true,
                            downloadStage = UpdateDownloadStage.IDLE,
                            downloadProgress = 0f,
                            downloadedBytes = 0L,
                            totalBytes = result.update.apkSizeBytes,
                            downloadedApkFile = null,
                            errorMessage = null,
                            settingsStatusMessage = "يتوفر تحديث جديد (${result.update.tagName})",
                        )
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            settingsStatusMessage = "أنت تستخدم أحدث إصدار (${BuildConfig.VERSION_NAME})",
                        )
                    }
                    if (manual) {
                        showMessage("التطبيق محدّث إلى أحدث إصدار")
                    }
                }
                UpdateCheckResult.Offline -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            settingsStatusMessage = if (manual) "لا يوجد اتصال بالإنترنت" else it.settingsStatusMessage,
                        )
                    }
                    if (manual) {
                        showMessage("لا يوجد اتصال بالإنترنت، تعذر البحث عن تحديث")
                    }
                }
                UpdateCheckResult.NotConfigured -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            settingsStatusMessage = if (manual) "لم يتم ضبط مستودع التحديثات (UPDATE_REPO)" else null,
                        )
                    }
                    if (manual) {
                        showMessage("لم يتم ضبط مستودع التحديثات أثناء البناء")
                    }
                }
                is UpdateCheckResult.Error -> {
                    _updateState.update {
                        it.copy(
                            isChecking = false,
                            settingsStatusMessage = if (manual) result.message else it.settingsStatusMessage,
                        )
                    }
                    if (manual) {
                        showMessage(result.message)
                    }
                }
            }
        }
    }

    fun startUpdateDownload() {
        val update = _updateState.value.availableUpdate ?: return
        if (_updateState.value.downloadStage == UpdateDownloadStage.DOWNLOADING) return

        val existingFile = _updateState.value.downloadedApkFile
        if (existingFile != null && existingFile.exists() && existingFile.length() > 0L) {
            proceedToInstallApk(existingFile)
            return
        }

        if (!networkMonitor.isCurrentlyOnline()) {
            _updateState.update {
                it.copy(
                    downloadStage = UpdateDownloadStage.ERROR,
                    errorMessage = "لا يوجد اتصال بالإنترنت، تحقق من الشبكة وحاول مرة أخرى",
                )
            }
            return
        }

        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch {
            _updateState.update {
                it.copy(
                    downloadStage = UpdateDownloadStage.DOWNLOADING,
                    downloadProgress = 0f,
                    downloadedBytes = 0L,
                    totalBytes = update.apkSizeBytes,
                    errorMessage = null,
                )
            }

            val result = AppUpdater.downloadApk(
                context = getApplication(),
                update = update,
                networkMonitor = networkMonitor,
            ) { progress, downloaded, total ->
                _updateState.update { state ->
                    state.copy(
                        downloadProgress = progress,
                        downloadedBytes = downloaded,
                        totalBytes = total,
                    )
                }
            }

            if (result.isSuccess) {
                val apkFile = result.getOrThrow()
                proceedToInstallApk(apkFile)
            } else {
                val msg = result.exceptionOrNull()?.message ?: "تعذر تنزيل التحديث"
                _updateState.update {
                    it.copy(
                        downloadStage = UpdateDownloadStage.ERROR,
                        errorMessage = msg,
                    )
                }
            }
        }
    }

    private fun proceedToInstallApk(apkFile: File) {
        val ctx = getApplication<Application>()
        if (AppUpdater.canRequestPackageInstalls(ctx)) {
            _updateState.update {
                it.copy(
                    downloadedApkFile = apkFile,
                    downloadStage = UpdateDownloadStage.READY_TO_INSTALL,
                    downloadProgress = 1f,
                    errorMessage = null,
                    installLaunchNonce = it.installLaunchNonce + 1,
                )
            }
        } else {
            _updateState.update {
                it.copy(
                    downloadedApkFile = apkFile,
                    downloadStage = UpdateDownloadStage.NEEDS_INSTALL_PERMISSION,
                    downloadProgress = 1f,
                    errorMessage = null,
                )
            }
        }
    }

    fun onInstallPermissionReturned() {
        val ctx = getApplication<Application>()
        if (AppUpdater.canRequestPackageInstalls(ctx)) {
            _updateState.update {
                it.copy(
                    downloadStage = UpdateDownloadStage.READY_TO_INSTALL,
                    errorMessage = null,
                    installLaunchNonce = it.installLaunchNonce + 1,
                )
            }
        } else {
            _updateState.update {
                it.copy(
                    downloadStage = UpdateDownloadStage.NEEDS_INSTALL_PERMISSION,
                    errorMessage = "يرجى تفعيل إذن تثبيت التطبيقات من هذا المصدر للمتابعة",
                )
            }
        }
    }

    fun triggerPendingInstallIfReady() {
        val apkFile = _updateState.value.downloadedApkFile ?: return
        if (!apkFile.exists()) {
            _updateState.update {
                it.copy(
                    downloadedApkFile = null,
                    downloadStage = UpdateDownloadStage.IDLE,
                )
            }
            startUpdateDownload()
            return
        }
        proceedToInstallApk(apkFile)
    }

    fun onApkInstallerLaunchFailed(message: String) {
        _updateState.update {
            it.copy(
                downloadStage = UpdateDownloadStage.ERROR,
                errorMessage = message,
            )
        }
    }

    fun dismissUpdateDialog() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        _updateState.update { state ->
            state.copy(
                showUpdateDialog = false,
                downloadStage = if (state.downloadStage == UpdateDownloadStage.DOWNLOADING) {
                    UpdateDownloadStage.IDLE
                } else {
                    state.downloadStage
                },
                errorMessage = null,
            )
        }
    }

    companion object {
        fun futureExpiryIso(daysAhead: Int): String {
            val ms = System.currentTimeMillis() + daysAhead * 24L * 60L * 60L * 1000L
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            return sdf.format(Date(ms))
        }
    }
}
