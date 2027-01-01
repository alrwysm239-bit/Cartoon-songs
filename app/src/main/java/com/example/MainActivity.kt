package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.AppLanguage
import com.example.data.model.Song
import com.example.data.network.AppUpdater
import com.example.ui.MainViewModel
import com.example.ui.components.AnasheedBottomBar
import com.example.ui.components.AnasheedNavigationRail
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.BottomNavTab
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.CategoryScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.GuessNasheedScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AnasheedTheme
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalAppStrings

object AppRoutes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val FAVORITES = "favorites"
    const val SETTINGS = "settings"
    const val PLAYER = "player"
    const val QUIZ = "quiz"
    const val ADMIN = "admin"
    const val CATEGORY = "category/{categoryId}"
    fun category(id: String) = "category/$id"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AnasheedAppRoot()
        }
    }
}

@Composable
fun AnasheedAppRoot(viewModel: MainViewModel = viewModel()) {
    val catalog by viewModel.catalogState.collectAsStateWithLifecycle()
    val visibleCategories by viewModel.visibleCategories.collectAsStateWithLifecycle()
    val visibleSongs by viewModel.visiblePublishedSongs.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val adminState by viewModel.adminState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val listenLaterIds by viewModel.listenLaterIds.collectAsStateWithLifecycle()
    val recentIds by viewModel.recentIds.collectAsStateWithLifecycle()
    val playCounts by viewModel.playCounts.collectAsStateWithLifecycle()
    val playbackPositions by viewModel.playbackPositions.collectAsStateWithLifecycle()
    val lastPlayedSongId by viewModel.lastPlayedSongId.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val kidProfile by viewModel.kidProfile.collectAsStateWithLifecycle()
    val quizProgress by viewModel.quizProgress.collectAsStateWithLifecycle()
    val weeklyWatchHistory by viewModel.weeklyWatchHistory.collectAsStateWithLifecycle()
    val activeAnnouncement by viewModel.activeAnnouncement.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val isDailyLimitReached by viewModel.isDailyLimitReached.collectAsStateWithLifecycle()
    val isBedtimeActive by viewModel.isBedtimeActive.collectAsStateWithLifecycle()
    val downloadedAudioIds by viewModel.downloadedAudioIds.collectAsStateWithLifecycle()
    val audioDownloadProgress by viewModel.audioDownloadProgress.collectAsStateWithLifecycle()
    val offlineStorageBytes by viewModel.offlineStorageBytes.collectAsStateWithLifecycle()
    val isDownloadingAll by viewModel.isDownloadingAll.collectAsStateWithLifecycle()
    val downloadAllCompleted by viewModel.downloadAllCompleted.collectAsStateWithLifecycle()
    val downloadAllTotal by viewModel.downloadAllTotal.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val context = LocalContext.current
    var askedNotificationPerm by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    fun ensureNotificationPermissionForAudio(song: Song) {
        if (!song.isAudioFile || askedNotificationPerm) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                askedNotificationPerm = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun handleToggleDownloadAudio(song: Song) {
        if (song.id in downloadedAudioIds) {
            viewModel.deleteDownloadedAudio(song.id)
        } else {
            viewModel.downloadAudioSong(song)
        }
    }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.onInstallPermissionReturned()
    }

    LaunchedEffect(updateState.installLaunchNonce) {
        val nonce = updateState.installLaunchNonce
        val apkFile = updateState.downloadedApkFile
        if (nonce > 0L && apkFile != null && apkFile.exists()) {
            AppUpdater.installApk(context, apkFile).onFailure { err ->
                viewModel.onApkInstallerLaunchFailed(
                    err.message ?: "تعذر فتح مثبّت التطبيق",
                )
            }
        }
    }

    AnasheedTheme(
        darkTheme = settings.isDarkTheme,
        colorTheme = settings.colorTheme,
        fontScale = settings.fontScaleLevel.scale,
        language = settings.language,
    ) {
        val view = LocalView.current
        if (!view.isInEditMode) {
            SideEffect {
                val activity = view.context as? Activity ?: return@SideEffect
                if (!playerState.isFullscreen) {
                    val controller = WindowCompat.getInsetsController(activity.window, view)
                    controller.isAppearanceLightStatusBars = !settings.isDarkTheme
                    controller.isAppearanceLightNavigationBars = !settings.isDarkTheme
                }
            }
        }

        val colors = LocalAppColors.current
        val strings = LocalAppStrings.current
        val layoutDirection = LocalLayoutDirection.current
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.HOME

        val bottomBarActiveRoute = when {
            currentRoute == AppRoutes.HOME ||
                currentRoute.startsWith("category") ||
                currentRoute == AppRoutes.QUIZ -> AppRoutes.HOME
            currentRoute == AppRoutes.SEARCH -> AppRoutes.SEARCH
            currentRoute == AppRoutes.FAVORITES -> AppRoutes.FAVORITES
            currentRoute == AppRoutes.SETTINGS || currentRoute == AppRoutes.ADMIN -> AppRoutes.SETTINGS
            else -> AppRoutes.HOME
        }

        val showMiniPlayer = currentRoute != AppRoutes.PLAYER &&
            currentRoute != AppRoutes.ADMIN &&
            playerState.currentSong != null

        fun navigateToTab(tab: BottomNavTab) {
            viewModel.setFullscreen(false)
            val destination = when (tab) {
                BottomNavTab.HOME -> AppRoutes.HOME
                BottomNavTab.SEARCH -> AppRoutes.SEARCH
                BottomNavTab.FAVORITES -> AppRoutes.FAVORITES
                BottomNavTab.SETTINGS -> AppRoutes.SETTINGS
            }
            val currentDestRoute = navController.currentDestination?.route
            if (currentDestRoute == destination) return

            val startId = navController.graph.findStartDestination().id
            navController.navigate(destination) {
                popUpTo(startId) {
                    inclusive = false
                    saveState = false
                }
                launchSingleTop = true
                restoreState = false
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp
            val showRail = useNavigationRail && currentRoute != AppRoutes.ADMIN

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = colors.navyBackground,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail && currentRoute != AppRoutes.ADMIN) {
                        Column(modifier = Modifier.zIndex(2f)) {
                            if (showMiniPlayer && playerState.currentSong != null) {
                                MiniPlayerBar(
                                    song = playerState.currentSong!!,
                                    isPlaying = playerState.isPlaying,
                                    onOpenPlayer = { navController.navigate(AppRoutes.PLAYER) },
                                    onTogglePlayPause = {
                                        playerState.currentSong?.let { ensureNotificationPermissionForAudio(it) }
                                        viewModel.togglePlayPause()
                                    },
                                    onNext = { viewModel.playNext() },
                                    modifier = Modifier.windowInsetsPadding(
                                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                                    ),
                                )
                            }
                            AnasheedBottomBar(
                                currentRoute = bottomBarActiveRoute,
                                onNavigate = { tab -> navigateToTab(tab) },
                            )
                        }
                    }
                },
            ) { innerPadding ->
                val railDockedMiniPlayer = showRail && showMiniPlayer && playerState.currentSong != null
                val bottomPadding = if (railDockedMiniPlayer) {
                    PaddingValues(bottom = 8.dp)
                } else {
                    PaddingValues(bottom = innerPadding.calculateBottomPadding())
                }

                Row(modifier = Modifier.fillMaxSize()) {
                    if (showRail) {
                        AnasheedNavigationRail(
                            currentRoute = bottomBarActiveRoute,
                            onNavigate = { tab -> navigateToTab(tab) },
                            modifier = Modifier.fillMaxHeight(),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(
                                top = innerPadding.calculateTopPadding(),
                                start = if (showRail) 0.dp else innerPadding.calculateStartPadding(layoutDirection),
                                end = innerPadding.calculateEndPadding(layoutDirection),
                            ),
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoutes.HOME,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                        composable(AppRoutes.HOME) {
                            HomeScreen(
                                catalog = catalog,
                                visibleCategories = visibleCategories,
                                visibleSongs = visibleSongs,
                                recentIds = recentIds,
                                playCounts = playCounts,
                                playbackPositions = playbackPositions,
                                lastPlayedSongId = lastPlayedSongId,
                                favoriteIds = favoriteIds,
                                listenLaterIds = listenLaterIds,
                                playlists = playlists,
                                kidProfile = kidProfile,
                                quizProgress = quizProgress,
                                activeAnnouncement = activeAnnouncement,
                                isDailyLimitReached = isDailyLimitReached,
                                dailyLimitMinutes = settings.dailyLimitMinutes,
                                isBedtimeActive = isBedtimeActive,
                                downloadedAudioIds = downloadedAudioIds,
                                audioDownloadProgress = audioDownloadProgress,
                                offlineStorageBytes = offlineStorageBytes,
                                isDownloadingAll = isDownloadingAll,
                                downloadAllCompleted = downloadAllCompleted,
                                downloadAllTotal = downloadAllTotal,
                                onRetry = { viewModel.refreshCatalog() },
                                onCategoryClick = { cat ->
                                    navController.navigate(AppRoutes.category(cat.id))
                                },
                                onPlaySong = { song, queue ->
                                    ensureNotificationPermissionForAudio(song)
                                    viewModel.playSong(song, queue)
                                    navController.navigate(AppRoutes.PLAYER)
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onToggleListenLater = { viewModel.toggleListenLater(it) },
                                onAddSongToPlaylist = { plId, songId ->
                                    viewModel.addSongToPlaylist(plId, songId)
                                },
                                onCreatePlaylistWithSong = { name, songId ->
                                    viewModel.createPlaylist(name, songId)
                                },
                                onToggleDownloadAudio = ::handleToggleDownloadAudio,
                                onDownloadAllAudio = { viewModel.downloadAllAudioSongs(it) },
                                onDeleteAllDownloads = { viewModel.deleteAllDownloadedAudio() },
                                onUnlockDailyLimit = {
                                    viewModel.resetTodayWatchTime()
                                },
                                onUnlockBedtime = {
                                    viewModel.unlockBedtimeTemporarily()
                                },
                                onSaveKidProfile = { name, avatarId ->
                                    viewModel.saveKidProfile(name, avatarId)
                                },
                                onOpenQuiz = {
                                    navController.navigate(AppRoutes.QUIZ)
                                },
                                onSubmitSuggestion = { title, notes ->
                                    viewModel.submitSuggestion(title, notes)
                                },
                                onDismissAnnouncement = { id ->
                                    viewModel.dismissActiveAnnouncement(id)
                                },
                                onOpenSettings = { navigateToTab(BottomNavTab.SETTINGS) },
                                bottomContentPadding = bottomPadding,
                            )
                        }

                        composable(
                            route = AppRoutes.CATEGORY,
                            arguments = listOf(navArgument("categoryId") { type = NavType.StringType }),
                        ) { entry ->
                            val catId = entry.arguments?.getString("categoryId").orEmpty()
                            val category = visibleCategories.firstOrNull { it.id == catId }
                                ?: catalog.categories.firstOrNull { it.id == catId }
                            if (category != null) {
                                val catSongs = if (category.name.contains("بدون إنترنت")) {
                                    visibleSongs.filter { it.isAudioFile }
                                } else {
                                    visibleSongs.filter { it.categoryId == catId }
                                }
                                CategoryScreen(
                                    category = category,
                                    songs = catSongs,
                                    playCounts = playCounts,
                                    playbackPositions = playbackPositions,
                                    favoriteIds = favoriteIds,
                                    listenLaterIds = listenLaterIds,
                                    playlists = playlists,
                                    downloadedAudioIds = downloadedAudioIds,
                                    audioDownloadProgress = audioDownloadProgress,
                                    offlineStorageBytes = offlineStorageBytes,
                                    isDownloadingAll = isDownloadingAll,
                                    downloadAllCompleted = downloadAllCompleted,
                                    downloadAllTotal = downloadAllTotal,
                                    onBack = { navController.popBackStack() },
                                    onPlaySong = { song, queue ->
                                        ensureNotificationPermissionForAudio(song)
                                        viewModel.playSong(song, queue)
                                        navController.navigate(AppRoutes.PLAYER)
                                    },
                                    onPlayAll = { queue ->
                                        if (queue.isNotEmpty()) {
                                            ensureNotificationPermissionForAudio(queue.first())
                                            viewModel.playSong(queue.first(), queue)
                                            navController.navigate(AppRoutes.PLAYER)
                                        }
                                    },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onToggleListenLater = { viewModel.toggleListenLater(it) },
                                    onAddSongToPlaylist = { plId, songId ->
                                        viewModel.addSongToPlaylist(plId, songId)
                                    },
                                    onCreatePlaylistWithSong = { name, songId ->
                                        viewModel.createPlaylist(name, songId)
                                    },
                                    onToggleDownloadAudio = ::handleToggleDownloadAudio,
                                    onDownloadAllAudio = { viewModel.downloadAllAudioSongs(it) },
                                    onDeleteAllDownloads = { viewModel.deleteAllDownloadedAudio() },
                                    bottomContentPadding = bottomPadding,
                                )
                            }
                        }

                        composable(AppRoutes.QUIZ) {
                            GuessNasheedScreen(
                                songs = visibleSongs,
                                categories = visibleCategories,
                                quizProgress = quizProgress,
                                onBack = { navController.popBackStack() },
                                onAnswerRecorded = { isCorrect ->
                                    viewModel.recordQuizAnswer(isCorrect)
                                },
                                onPlaySong = { song, queue ->
                                    ensureNotificationPermissionForAudio(song)
                                    viewModel.playSong(song, queue)
                                    navController.navigate(AppRoutes.PLAYER)
                                },
                                bottomContentPadding = bottomPadding,
                            )
                        }

                        composable(AppRoutes.PLAYER) {
                            val currentSong = playerState.currentSong
                            val catName = catalog.categories
                                .firstOrNull { it.id == currentSong?.categoryId }
                                ?.name
                            PlayerScreen(
                                playerState = playerState,
                                categoryName = catName,
                                isFavorite = currentSong?.id in favoriteIds,
                                isInListenLater = currentSong?.id in listenLaterIds,
                                isDailyLimitReached = isDailyLimitReached,
                                dailyLimitMinutes = settings.dailyLimitMinutes,
                                isBedtimeActive = isBedtimeActive,
                                autoPlayNext = settings.autoPlayNext,
                                isDownloaded = currentSong?.id in downloadedAudioIds,
                                downloadProgress = currentSong?.let { audioDownloadProgress[it.id] },
                                onBack = { navController.popBackStack() },
                                onTogglePlayPause = {
                                    currentSong?.let { ensureNotificationPermissionForAudio(it) }
                                    viewModel.togglePlayPause()
                                },
                                onNext = { viewModel.playNext() },
                                onPrevious = { viewModel.playPrevious() },
                                onSeekTo = { viewModel.seekTo(it) },
                                onCycleRepeat = { viewModel.cycleRepeatMode() },
                                onToggleShuffle = { viewModel.toggleShuffle() },
                                onToggleAutoPlayNext = { viewModel.setAutoPlayNext(!settings.autoPlayNext) },
                                onSetFullscreen = { viewModel.setFullscreen(it) },
                                onToggleFavorite = {
                                    currentSong?.let { viewModel.toggleFavorite(it.id) }
                                },
                                onToggleListenLater = {
                                    currentSong?.let { viewModel.toggleListenLater(it.id) }
                                },
                                onSetSleepTimer = { viewModel.setSleepTimerMinutes(it) },
                                onSetPlaybackSpeed = { viewModel.setPlaybackSpeed(it) },
                                onToggleDownloadAudio = ::handleToggleDownloadAudio,
                                onSubmitReport = { song, reason, details ->
                                    viewModel.submitSongReport(song, reason, details)
                                },
                                onYouTubeStateChanged = { playing, cur, dur ->
                                    viewModel.onYouTubeStateChanged(playing, cur, dur)
                                },
                                onYouTubeEnded = { viewModel.onYouTubeEnded() },
                                onYouTubeError = { viewModel.onYouTubeError(it) },
                                onSoundCloudError = { viewModel.onSoundCloudError(it) },
                                onLifecyclePause = { viewModel.pauseYouTubeOnLifecycleStop() },
                                onUnlockDailyLimit = {
                                    viewModel.resetTodayWatchTime()
                                },
                                onUnlockBedtime = {
                                    viewModel.unlockBedtimeTemporarily()
                                },
                                onPlayNextCard = { upcoming ->
                                    ensureNotificationPermissionForAudio(upcoming)
                                    viewModel.playSong(upcoming, playerState.queue)
                                },
                                onShareSong = { song ->
                                    val targetUrl = song.shareUrl
                                    val shareText = "أنشودة بدون موسيقى: ${song.title}\n$targetUrl"
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, strings.share))
                                },
                                onOpenExternalUrl = { url ->
                                    val parsed = runCatching { Uri.parse(url) }.getOrNull()
                                    val scheme = parsed?.scheme?.lowercase()
                                    if (parsed != null && (scheme == "https" || scheme == "http")) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, parsed))
                                        }
                                    }
                                },
                                bottomContentPadding = bottomPadding,
                            )
                        }

                        composable(AppRoutes.SEARCH) {
                            SearchScreen(
                                categories = visibleCategories,
                                songs = visibleSongs,
                                favoriteIds = favoriteIds,
                                listenLaterIds = listenLaterIds,
                                playlists = playlists,
                                playbackPositions = playbackPositions,
                                playCounts = playCounts,
                                downloadedAudioIds = downloadedAudioIds,
                                audioDownloadProgress = audioDownloadProgress,
                                onPlaySong = { song, queue ->
                                    ensureNotificationPermissionForAudio(song)
                                    viewModel.playSong(song, queue)
                                    navController.navigate(AppRoutes.PLAYER)
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onToggleListenLater = { viewModel.toggleListenLater(it) },
                                onAddSongToPlaylist = { plId, songId ->
                                    viewModel.addSongToPlaylist(plId, songId)
                                },
                                onCreatePlaylistWithSong = { name, songId ->
                                    viewModel.createPlaylist(name, songId)
                                },
                                onToggleDownloadAudio = ::handleToggleDownloadAudio,
                                bottomContentPadding = bottomPadding,
                            )
                        }

                        composable(AppRoutes.FAVORITES) {
                            FavoritesScreen(
                                categories = visibleCategories,
                                allSongs = visibleSongs,
                                favoriteIds = favoriteIds,
                                listenLaterIds = listenLaterIds,
                                playlists = playlists,
                                playbackPositions = playbackPositions,
                                downloadedAudioIds = downloadedAudioIds,
                                audioDownloadProgress = audioDownloadProgress,
                                onPlaySong = { song, queue ->
                                    ensureNotificationPermissionForAudio(song)
                                    viewModel.playSong(song, queue)
                                    navController.navigate(AppRoutes.PLAYER)
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onToggleListenLater = { viewModel.toggleListenLater(it) },
                                onCreatePlaylist = { viewModel.createPlaylist(it) },
                                onRenamePlaylist = { id, newName ->
                                    viewModel.renamePlaylist(id, newName)
                                },
                                onMovePlaylist = { id, delta ->
                                    viewModel.movePlaylist(id, delta)
                                },
                                onMoveSongInPlaylist = { plId, songId, delta ->
                                    viewModel.moveSongInPlaylist(plId, songId, delta)
                                },
                                onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                onAddSongToPlaylist = { plId, songId ->
                                    viewModel.addSongToPlaylist(plId, songId)
                                },
                                onRemoveSongFromPlaylist = { plId, songId ->
                                    viewModel.removeSongFromPlaylist(plId, songId)
                                },
                                onCreatePlaylistWithSong = { name, songId ->
                                    viewModel.createPlaylist(name, songId)
                                },
                                onToggleDownloadAudio = ::handleToggleDownloadAudio,
                                bottomContentPadding = bottomPadding,
                            )
                        }

                        composable(AppRoutes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                updateState = updateState,
                                categories = catalog.categories,
                                publishedSongs = catalog.publishedSongs,
                                weeklyWatchHistory = weeklyWatchHistory,
                                isSupabaseConfigured = viewModel.isSupabaseConfigured,
                                onSetDarkTheme = { viewModel.setThemeDark(it) },
                                onSetColorTheme = { viewModel.setColorTheme(it) },
                                onSetLanguage = { viewModel.setLanguage(it) },
                                onSetFontScale = { viewModel.setFontScale(it) },
                                onSetDailyLimitMinutes = { viewModel.setDailyLimitMinutes(it) },
                                onSetBedtime = { enabled, hr, min ->
                                    viewModel.setBedtime(enabled, hr, min)
                                },
                                onSetAutoPlayNext = { viewModel.setAutoPlayNext(it) },
                                onToggleHiddenCategory = { viewModel.toggleHiddenCategory(it) },
                                onToggleHiddenSong = { viewModel.toggleHiddenSong(it) },
                                onResetTodayWatchTime = { viewModel.resetTodayWatchTime() },
                                onClearHistory = { viewModel.clearHistory() },
                                onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                                onShareApp = {
                                    val repoLink = if (BuildConfig.UPDATE_REPO.isNotBlank()) {
                                        "\nhttps://github.com/${BuildConfig.UPDATE_REPO}/releases/latest"
                                    } else {
                                        ""
                                    }
                                    val shareText = if (settings.language == AppLanguage.AR) {
                                        "تطبيق أناشيد الكرتون بدون موسيقى للأطفال — محتوى آمن بدون موسيقى$repoLink"
                                    } else {
                                        "Cartoon Nasheeds (Music-Free) — Safe kids nasheeds$repoLink"
                                    }
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(intent, strings.shareAppTitle))
                                },
                                onSubmitSuggestion = { title, notes ->
                                    viewModel.submitSuggestion(title, notes)
                                },
                                onOpenAdmin = {
                                    navController.navigate(AppRoutes.ADMIN) {
                                        launchSingleTop = true
                                    }
                                },
                                bottomContentPadding = bottomPadding,
                            )
                        }

                        composable(AppRoutes.ADMIN) {
                            AdminScreen(
                                catalog = catalog,
                                adminState = adminState,
                                isSupabaseConfigured = viewModel.isSupabaseConfigured,
                                onBack = { navController.popBackStack() },
                                onSignIn = { email, pass -> viewModel.signInAdmin(email, pass) },
                                onSignOut = { viewModel.signOutAdmin() },
                                onFetchYouTubeMeta = { viewModel.fetchYouTubeMetadataForAdmin(it) },
                                onClearYouTubeMeta = { viewModel.clearFetchedYouTubeMeta() },
                                onUploadAudio = { name, bytes, mime ->
                                    viewModel.uploadAudioForAdmin(name, bytes, mime)
                                },
                                onUploadCover = { name, bytes, mime ->
                                    viewModel.uploadCoverImageForAdmin(name, bytes, mime)
                                },
                                onGenerateCover = { songTitle ->
                                    viewModel.generateCoverForAdmin(songTitle)
                                },
                                onGenerateCoverForBulkItem = { songTitle ->
                                    viewModel.generateCoverForBulkItem(songTitle)
                                },
                                onExtractLyricsForBulkItem = { item, language ->
                                    viewModel.extractLyricsForBulkItem(item, language)
                                },
                                onSaveSong = { song, isNew, onDone ->
                                    viewModel.saveSongAdmin(song, isNew, onDone)
                                },
                                onDeleteSong = { viewModel.deleteSongAdmin(it) },
                                onSaveCategory = { cat, isNew, onDone ->
                                    viewModel.saveCategoryAdmin(cat, isNew, onDone)
                                },
                                onDeleteCategory = { viewModel.deleteCategoryAdmin(it) },
                                onDeleteReport = { viewModel.deleteReportAdmin(it) },
                                onDeleteSuggestion = { viewModel.deleteSuggestionAdmin(it) },
                                onImportPlaylist = { url, catId, onDone ->
                                    viewModel.importPlaylistAsDrafts(url, catId, onDone)
                                },
                                onImportBatchLinks = { raw, catId, onDone ->
                                    viewModel.importBatchLinksAsDrafts(raw, catId, onDone)
                                },
                                getSavedYouTubeApiKey = { viewModel.getSavedYouTubeApiKey() },
                                onSaveYouTubeApiKey = { viewModel.saveYouTubeApiKey(it) },
                                onClearYouTubeApiKey = { viewModel.clearYouTubeApiKey() },
                                onFetchPlaylistPreview = { url, key ->
                                    viewModel.fetchPlaylistPreviewWithApiKey(url, key)
                                },
                                onTogglePreviewItem = { viewModel.togglePlaylistPreviewSelection(it) },
                                onSetAllPreviewSelected = { viewModel.setAllPlaylistPreviewSelected(it) },
                                onImportSelectedPreview = { catId, onDone ->
                                    viewModel.importSelectedPlaylistDrafts(catId, onDone)
                                },
                                onClearPreview = { viewModel.clearPlaylistPreview() },
                                onBulkPublishSongs = { ids, confirmNoMusic, onDone ->
                                    viewModel.bulkPublishSongsAdmin(ids, confirmNoMusic, onDone)
                                },
                                onBulkMoveSongs = { ids, catId, onDone ->
                                    viewModel.bulkMoveSongsAdmin(ids, catId, onDone)
                                },
                                onBulkEditSongs = { ids, catId, kw, perm, setNoMusic, setDraft, onDone ->
                                    viewModel.bulkEditSongsAdmin(ids, catId, kw, perm, setNoMusic, setDraft, onDone)
                                },
                                onBulkDeleteSongs = { ids, onDone ->
                                    viewModel.bulkDeleteSongsAdmin(ids, onDone)
                                },
                                onResetBulkOperation = { viewModel.resetBulkOperation() },
                                onReorderSongs = { viewModel.reorderSongsAdmin(it) },
                                getSavedGeminiApiKey = { viewModel.getSavedGeminiApiKey() },
                                onSaveGeminiApiKey = { viewModel.saveGeminiApiKey(it) },
                                onClearGeminiApiKey = { viewModel.clearGeminiApiKey() },
                                getSavedGeminiModelId = { viewModel.getSavedGeminiModelId() },
                                onSaveGeminiModelId = { viewModel.saveGeminiModelId(it) },
                                onResetGeminiModelId = { viewModel.resetGeminiModelId() },
                                onExtractLyricsWithGemini = { key, bytes, mime, url, modelId, language ->
                                    viewModel.extractLyricsWithGemini(key, bytes, mime, url, modelId, language)
                                },
                                onClearExtractedLyrics = { viewModel.clearExtractedLyricsState() },
                                onRefreshAdmin = { viewModel.refreshAdminDashboard() },
                                onMoveCategory = { id, delta -> viewModel.moveCategoryOrderAdmin(id, delta) },
                                onClearStatusMessage = { viewModel.clearAdminStatusMessage() },
                                onImportSoundCloudDrafts = { tracks, catId, onDone ->
                                    viewModel.importSoundCloudDrafts(tracks, catId, onDone)
                                },
                                onUploadBulkMp3Files = { items, catId, perm, publishNow, noMusic, onDone ->
                                    viewModel.uploadBulkMp3Files(items, catId, perm, publishNow, noMusic, onDone)
                                },
                                onSaveAnnouncement = { ann, isNew, onDone ->
                                    viewModel.saveAnnouncementAdmin(ann, isNew, onDone)
                                },
                                onDeleteAnnouncement = { viewModel.deleteAnnouncementAdmin(it) },
                                onBuildBackupJson = { viewModel.buildBackupJson() },
                                onImportBackupJson = { viewModel.importBackupJson(it) },
                                onShowMessage = { viewModel.showMessage(it) },
                                bottomContentPadding = bottomPadding,
                            )
                        }
                        }
                        if (railDockedMiniPlayer && playerState.currentSong != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = innerPadding.calculateBottomPadding()),
                            ) {
                                MiniPlayerBar(
                                    song = playerState.currentSong!!,
                                    isPlaying = playerState.isPlaying,
                                    onOpenPlayer = { navController.navigate(AppRoutes.PLAYER) },
                                    onTogglePlayPause = {
                                        playerState.currentSong?.let { ensureNotificationPermissionForAudio(it) }
                                        viewModel.togglePlayPause()
                                    },
                                    onNext = { viewModel.playNext() },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (updateState.showUpdateDialog && updateState.availableUpdate != null) {
            AppUpdateDialog(
                updateState = updateState,
                onStartDownload = { viewModel.startUpdateDownload() },
                onRequestInstallPermission = {
                    val intent = AppUpdater.createUnknownSourcesIntent(context)
                    if (intent != null) {
                        unknownSourcesLauncher.launch(intent)
                    } else {
                        viewModel.triggerPendingInstallIfReady()
                    }
                },
                onInstallNow = { viewModel.triggerPendingInstallIfReady() },
                onDismiss = { viewModel.dismissUpdateDialog() },
            )
        }
    }
}
