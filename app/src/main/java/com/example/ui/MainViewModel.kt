package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.LocalStorageRepository
import com.example.data.model.AdminSession
import com.example.data.model.AppSettings
import com.example.data.model.Category
import com.example.data.model.FontScaleLevel
import com.example.data.model.RepeatMode
import com.example.data.model.ReportItem
import com.example.data.model.Song
import com.example.data.model.StarterCatalog
import com.example.data.model.UserPlaylist
import com.example.BuildConfig
import com.example.data.network.AppUpdateInfo
import com.example.data.network.AppUpdater
import com.example.data.network.NetworkMonitor
import com.example.data.network.SupabaseRepository
import com.example.data.network.UpdateCheckResult
import com.example.data.network.YouTubeHelper
import com.example.data.network.YouTubeOEmbedInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class PlayerUiState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val currentSeconds: Float = 0f,
    val durationSeconds: Float = 135f,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val isShuffle: Boolean = false,
    val isFullscreen: Boolean = false,
    val sleepTimerRemainingSeconds: Int? = null,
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
) {
    val songOfDay: Song?
        get() = publishedSongs.firstOrNull { it.featured } ?: publishedSongs.firstOrNull()
}

data class AdminUiState(
    val session: AdminSession? = null,
    val isAuthenticating: Boolean = false,
    val isSaving: Boolean = false,
    val isFetchingYouTubeMeta: Boolean = false,
    val authError: String? = null,
    val statusMessage: String? = null,
    val fetchedYouTubeMeta: YouTubeOEmbedInfo? = null,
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
    private val supabaseRepo = SupabaseRepository()
    private val networkMonitor = NetworkMonitor(application)

    private val _catalogState = MutableStateFlow(CatalogUiState())
    val catalogState: StateFlow<CatalogUiState> = _catalogState.asStateFlow()

    private val _playerState = MutableStateFlow(PlayerUiState())
    val playerState: StateFlow<PlayerUiState> = _playerState.asStateFlow()

    private val _adminState = MutableStateFlow(AdminUiState())
    val adminState: StateFlow<AdminUiState> = _adminState.asStateFlow()

    private val _updateState = MutableStateFlow(AppUpdateUiState())
    val updateState: StateFlow<AppUpdateUiState> = _updateState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val favoriteIds: StateFlow<List<String>> = localRepo.favoriteIdsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentIds: StateFlow<List<String>> = localRepo.recentIdsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StarterCatalog.initialRecentIds)

    val playCounts: StateFlow<Map<String, Int>> = localRepo.playCountsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val playlists: StateFlow<List<UserPlaylist>> = localRepo.playlistsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = localRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnlineFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), networkMonitor.isCurrentlyOnline())

    val isDailyLimitReached: StateFlow<Boolean> = settings.combine(_catalogState) { s, _ ->
        s.dailyLimitMinutes > 0 && s.watchedSecondsToday >= s.dailyLimitMinutes * 60
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isSupabaseConfigured: Boolean
        get() = supabaseRepo.isConfigured

    private var sleepTimerJob: Job? = null
    private var watchTrackerJob: Job? = null
    private var updateDownloadJob: Job? = null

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

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun refreshCatalog() {
        viewModelScope.launch {
            _catalogState.update { it.copy(isLoading = true, errorMessage = null) }

            if (!supabaseRepo.isConfigured) {
                val starterCategories = StarterCatalog.categories
                val starterSongs = StarterCatalog.songs
                val published = starterSongs.filter { it.published }
                _catalogState.update {
                    it.copy(
                        isLoading = false,
                        isOffline = !networkMonitor.isCurrentlyOnline(),
                        isUsingStarterFallback = true,
                        categories = starterCategories,
                        publishedSongs = published,
                        allAdminSongs = starterSongs,
                    )
                }
                ensureInitialPlayerSong(published)
                return@launch
            }

            val categoriesResult = supabaseRepo.fetchCategories()
            val songsResult = supabaseRepo.fetchPublishedSongs()

            if (categoriesResult.isSuccess && songsResult.isSuccess) {
                val cats = categoriesResult.getOrThrow()
                val songs = songsResult.getOrThrow()
                localRepo.saveCachedCatalog(cats, songs)
                _catalogState.update {
                    it.copy(
                        isLoading = false,
                        isOffline = !networkMonitor.isCurrentlyOnline(),
                        errorMessage = null,
                        isUsingStarterFallback = false,
                        categories = cats,
                        publishedSongs = songs,
                    )
                }
                ensureInitialPlayerSong(songs)
            } else {
                val cachedCats = localRepo.getCachedCategories()
                val cachedSongs = localRepo.getCachedSongs()
                if (!cachedCats.isNullOrEmpty() && !cachedSongs.isNullOrEmpty()) {
                    _catalogState.update {
                        it.copy(
                            isLoading = false,
                            isOffline = !networkMonitor.isCurrentlyOnline(),
                            errorMessage = "تم عرض النسخة المحفوظة لعدم توفر الاتصال بالسحابة",
                            isUsingStarterFallback = false,
                            categories = cachedCats,
                            publishedSongs = cachedSongs,
                        )
                    }
                    ensureInitialPlayerSong(cachedSongs)
                } else {
                    val starterPublished = StarterCatalog.songs.filter { it.published }
                    _catalogState.update {
                        it.copy(
                            isLoading = false,
                            isOffline = !networkMonitor.isCurrentlyOnline(),
                            errorMessage = categoriesResult.exceptionOrNull()?.message
                                ?: songsResult.exceptionOrNull()?.message
                                ?: "تعذر الاتصال بالسحابة",
                            isUsingStarterFallback = true,
                            categories = StarterCatalog.categories,
                            publishedSongs = starterPublished,
                            allAdminSongs = StarterCatalog.songs,
                        )
                    }
                    ensureInitialPlayerSong(starterPublished)
                }
            }
        }
    }

    private fun ensureInitialPlayerSong(songs: List<Song>) {
        if (_playerState.value.currentSong == null && songs.isNotEmpty()) {
            val hero = songs.firstOrNull { it.featured } ?: songs.first()
            val idx = songs.indexOfFirst { it.id == hero.id }.coerceAtLeast(0)
            _playerState.update {
                it.copy(
                    currentSong = hero,
                    queue = songs,
                    currentIndex = idx,
                    durationSeconds = hero.localDurationSeconds.toFloat().coerceAtLeast(1f),
                    isPlaying = false,
                )
            }
        }
    }

    // --- Playback Controls ---

    fun playSong(song: Song, queue: List<Song> = _catalogState.value.publishedSongs) {
        if (isDailyLimitReached.value) {
            showMessage("انتهى وقت المشاهدة اليومي، يمكنك التمديد من الإعدادات")
            return
        }
        val effectiveQueue = if (queue.any { it.id == song.id }) queue else listOf(song) + queue
        val idx = effectiveQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        _playerState.update {
            it.copy(
                currentSong = song,
                queue = effectiveQueue,
                currentIndex = idx,
                isPlaying = true,
                currentSeconds = 0f,
                durationSeconds = song.localDurationSeconds.toFloat().coerceAtLeast(1f),
                playerError = null,
            )
        }
        viewModelScope.launch {
            localRepo.recordPlayed(song.id)
        }
    }

    fun togglePlayPause() {
        if (isDailyLimitReached.value && !_playerState.value.isPlaying) {
            showMessage("انتهى وقت المشاهدة اليومي")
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

    fun playNext(fromAutoEnd: Boolean = false) {
        val state = _playerState.value
        val queue = state.queue
        if (queue.isEmpty()) return

        if (fromAutoEnd && state.repeatMode == RepeatMode.ONE && state.currentSong != null) {
            seekTo(0f)
            _playerState.update {
                it.copy(
                    targetPlayingState = true,
                    playPauseCommandId = it.playPauseCommandId + 1,
                )
            }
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
        playSong(queue[nextIdx], queue)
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
        playSong(queue[prevIdx], queue)
    }

    fun seekTo(seconds: Float) {
        _playerState.update {
            it.copy(
                currentSeconds = seconds.coerceAtLeast(0f),
                pendingSeekSeconds = seconds.coerceAtLeast(0f),
                seekCommandId = it.seekCommandId + 1,
            )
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
        _playerState.update { state ->
            state.copy(
                isPlaying = playing,
                currentSeconds = currentSeconds.coerceAtLeast(0f),
                durationSeconds = if (durationSeconds > 1f) durationSeconds else state.durationSeconds,
                playerError = null,
            )
        }
    }

    fun onYouTubeEnded() {
        playNext(fromAutoEnd = true)
    }

    fun onYouTubeError(errorCode: Int) {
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

    // --- Sleep Timer ---

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _playerState.update { it.copy(sleepTimerRemainingSeconds = null) }
            showMessage("تم إلغاء مؤقت النوم")
            return
        }
        val totalSeconds = minutes * 60
        _playerState.update { it.copy(sleepTimerRemainingSeconds = totalSeconds) }
        showMessage("تم ضبط مؤقت النوم على $minutes دقيقة")
        sleepTimerJob = viewModelScope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _playerState.update { it.copy(sleepTimerRemainingSeconds = remaining) }
            }
            pausePlayback()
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
                    }
                }
            }
        }
    }

    // --- Favorites & Playlists ---

    fun toggleFavorite(songId: String) {
        viewModelScope.launch {
            localRepo.toggleFavorite(songId)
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

    // --- Reports ---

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

    // --- Settings ---

    fun setThemeDark(isDark: Boolean) {
        viewModelScope.launch { localRepo.setThemeDark(isDark) }
    }

    fun setFontScale(level: FontScaleLevel) {
        viewModelScope.launch { localRepo.setFontScale(level) }
    }

    fun setDailyLimitMinutes(minutes: Int) {
        viewModelScope.launch { localRepo.setDailyLimitMinutes(minutes) }
    }

    fun resetTodayWatchTime() {
        viewModelScope.launch {
            localRepo.resetTodayWatchTime()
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
        _adminState.update { AdminUiState() }
    }

    fun loadAdminDashboardData(accessToken: String) {
        viewModelScope.launch {
            val songsRes = supabaseRepo.fetchAllSongsAdmin(accessToken)
            val catsRes = supabaseRepo.fetchCategories()
            val reportsRes = supabaseRepo.fetchReportsAdmin(accessToken)
            _catalogState.update { state ->
                val allSongs = songsRes.getOrElse { state.allAdminSongs }
                val cats = catsRes.getOrElse { state.categories }
                val reports = reportsRes.getOrElse { state.reports }.map { rep ->
                    val matchedTitle = allSongs.firstOrNull { it.id == rep.songId }?.title ?: rep.songTitle
                    rep.copy(songTitle = matchedTitle)
                }
                state.copy(
                    categories = cats,
                    allAdminSongs = allSongs,
                    publishedSongs = allSongs.filter { it.published },
                    reports = reports,
                )
            }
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
        _adminState.update { it.copy(fetchedYouTubeMeta = null) }
    }

    fun saveSongAdmin(song: Song, isNew: Boolean, onDone: () -> Unit) {
        if (song.published && !song.noMusic) {
            _adminState.update {
                it.copy(statusMessage = "لا يمكن نشر النشيد قبل تأكيد خلوه من الموسيقى")
            }
            return
        }
        viewModelScope.launch {
            val session = _adminState.value.session
            if (session == null) {
                val assignedId = if (isNew) "song-${UUID.randomUUID().toString().take(6)}" else song.id
                val finalSong = song.copy(id = assignedId)
                _catalogState.update { state ->
                    val base = if (finalSong.featured) {
                        state.allAdminSongs.map { it.copy(featured = false) }
                    } else {
                        state.allAdminSongs
                    }
                    val updatedAll = if (isNew) listOf(finalSong) + base else base.map {
                        if (it.id == finalSong.id) finalSong else it
                    }
                    state.copy(
                        allAdminSongs = updatedAll.sortedBy { it.sortOrder },
                        publishedSongs = updatedAll.filter { it.published }.sortedBy { it.sortOrder },
                    )
                }
                showMessage(if (isNew) "تمت إضافة النشيد (معاينة محلية)" else "تم تحديث النشيد")
                onDone()
                return@launch
            }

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
            val session = _adminState.value.session
            if (session == null) {
                _catalogState.update { state ->
                    val updatedAll = state.allAdminSongs.filterNot { it.id == songId }
                    state.copy(
                        allAdminSongs = updatedAll,
                        publishedSongs = updatedAll.filter { it.published },
                    )
                }
                showMessage("تم حذف النشيد")
                return@launch
            }
            val result = supabaseRepo.deleteSongAdmin(session.accessToken, songId)
            if (result.isSuccess) {
                loadAdminDashboardData(session.accessToken)
                showMessage("تم حذف النشيد")
            } else {
                showMessage(result.exceptionOrNull()?.message ?: "تعذر الحذف")
            }
        }
    }

    fun saveCategoryAdmin(category: Category, isNew: Boolean, onDone: () -> Unit) {
        viewModelScope.launch {
            val session = _adminState.value.session
            if (session == null) {
                val finalCat = if (isNew) {
                    category.copy(id = "cat-${UUID.randomUUID().toString().take(6)}")
                } else {
                    category
                }
                _catalogState.update { state ->
                    val updated = if (isNew) {
                        state.categories + finalCat
                    } else {
                        state.categories.map { if (it.id == finalCat.id) finalCat else it }
                    }
                    state.copy(categories = updated.sortedBy { it.sortOrder })
                }
                showMessage(if (isNew) "تمت إضافة القسم" else "تم تحديث القسم")
                onDone()
                return@launch
            }

            _adminState.update { it.copy(isSaving = true) }
            val result = supabaseRepo.upsertCategoryAdmin(session.accessToken, category, isNew)
            if (result.isSuccess) {
                _adminState.update { it.copy(isSaving = false) }
                loadAdminDashboardData(session.accessToken)
                showMessage("تم حفظ القسم")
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

    fun deleteCategoryAdmin(categoryId: String) {
        viewModelScope.launch {
            val session = _adminState.value.session
            if (session == null) {
                _catalogState.update { state ->
                    state.copy(categories = state.categories.filterNot { it.id == categoryId })
                }
                showMessage("تم حذف القسم")
                return@launch
            }
            val result = supabaseRepo.deleteCategoryAdmin(session.accessToken, categoryId)
            if (result.isSuccess) {
                loadAdminDashboardData(session.accessToken)
                showMessage("تم حذف القسم")
            } else {
                showMessage(result.exceptionOrNull()?.message ?: "تعذر حذف القسم")
            }
        }
    }

    fun deleteReportAdmin(reportId: String) {
        viewModelScope.launch {
            val session = _adminState.value.session
            if (session == null) {
                _catalogState.update { state ->
                    state.copy(reports = state.reports.filterNot { it.id == reportId })
                }
                showMessage("تمت إزالة البلاغ")
                return@launch
            }
            val res = supabaseRepo.deleteReportAdmin(session.accessToken, reportId)
            if (res.isSuccess) {
                loadAdminDashboardData(session.accessToken)
                showMessage("تمت إزالة البلاغ")
            } else {
                showMessage(res.exceptionOrNull()?.message ?: "تعذر حذف البلاغ")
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
        val apkFile = _updateState.value.downloadedApkFile ?: return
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
}
