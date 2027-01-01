package com.example

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.AppLanguage
import com.example.data.network.AppUpdater
import com.example.ui.MainViewModel
import com.example.ui.components.AnasheedBottomBar
import com.example.ui.components.AnasheedNavigationRail
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.BottomNavTab
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.ParentalGateDialog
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

    var pendingParentalAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var parentalGateTitle by remember { mutableStateOf("قفل الوالدين") }
    val unlockedActionChannel = remember {
        kotlinx.coroutines.channels.Channel<() -> Unit>(kotlinx.coroutines.channels.Channel.UNLIMITED)
    }

    LaunchedEffect(Unit) {
        for (action in unlockedActionChannel) {
            kotlinx.coroutines.delay(50)
            action()
        }
    }

    fun requestParentalUnlock(title: String = "قفل الوالدين", onUnlocked: () -> Unit) {
        parentalGateTitle = title
        pendingParentalAction = onUnlocked
    }

    AnasheedTheme(
        darkTheme = settings.isDarkTheme,
        fontScale = settings.fontScaleLevel.scale,
        language = settings.language,
    ) {
        val colors = LocalAppColors.current
        val strings = LocalAppStrings.current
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

        fun onNavigateTab(tab: BottomNavTab) {
            when (tab) {
                BottomNavTab.HOME -> {
                    navController.navigate(AppRoutes.HOME) {
                        popUpTo(AppRoutes.HOME) { inclusive = true }
                        launchSingleTop = true
                    }
                }
                BottomNavTab.SEARCH -> {
                    navController.navigate(AppRoutes.SEARCH) {
                        popUpTo(AppRoutes.HOME)
                        launchSingleTop = true
                    }
                }
                BottomNavTab.FAVORITES -> {
                    navController.navigate(AppRoutes.FAVORITES) {
                        popUpTo(AppRoutes.HOME)
                        launchSingleTop = true
                    }
                }
                BottomNavTab.SETTINGS -> {
                    if (currentRoute != AppRoutes.SETTINGS) {
                        val title = if (strings.language == AppLanguage.AR) {
                            "قفل الوالدين قبل الإعدادات"
                        } else {
                            "Parental Gate: Settings"
                        }
                        requestParentalUnlock(title) {
                            navController.navigate(AppRoutes.SETTINGS) {
                                popUpTo(AppRoutes.HOME)
                                launchSingleTop = true
                            }
                        }
                    }
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = colors.navyBackground,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail && currentRoute != AppRoutes.ADMIN) {
                        Column {
                            if (showMiniPlayer && playerState.currentSong != null) {
                                MiniPlayerBar(
                                    song = playerState.currentSong!!,
                                    isPlaying = playerState.isPlaying,
                                    onOpenPlayer = { navController.navigate(AppRoutes.PLAYER) },
                                    onTogglePlayPause = { viewModel.togglePlayPause() },
                                    onNext = { viewModel.playNext() },
                                )
                            }
                            AnasheedBottomBar(
                                currentRoute = bottomBarActiveRoute,
                                onNavigate = ::onNavigateTab,
                            )
                        }
                    } else if (useNavigationRail && showMiniPlayer && playerState.currentSong != null) {
                        Box(modifier = Modifier.navigationBarsPadding()) {
                            MiniPlayerBar(
                                song = playerState.currentSong!!,
                                isPlaying = playerState.isPlaying,
                                onOpenPlayer = { navController.navigate(AppRoutes.PLAYER) },
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onNext = { viewModel.playNext() },
                            )
                        }
                    }
                },
            ) { innerPadding ->
                val bottomPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useNavigationRail && currentRoute != AppRoutes.ADMIN) {
                        AnasheedNavigationRail(
                            currentRoute = bottomBarActiveRoute,
                            onNavigate = ::onNavigateTab,
                            modifier = Modifier.fillMaxHeight(),
                        )
                    }

                    NavHost(
                        navController = navController,
                        startDestination = AppRoutes.HOME,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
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
                                playlists = playlists,
                                kidProfile = kidProfile,
                                quizProgress = quizProgress,
                                activeAnnouncement = activeAnnouncement,
                                isDailyLimitReached = isDailyLimitReached,
                                dailyLimitMinutes = settings.dailyLimitMinutes,
                                isBedtimeActive = isBedtimeActive,
                                onRetry = { viewModel.refreshCatalog() },
                                onCategoryClick = { cat ->
                                    navController.navigate(AppRoutes.category(cat.id))
                                },
                                onPlaySong = { song, queue ->
                                    viewModel.playSong(song, queue)
                                    navController.navigate(AppRoutes.PLAYER)
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onAddSongToPlaylist = { plId, songId ->
                                    viewModel.addSongToPlaylist(plId, songId)
                                },
                                onCreatePlaylistWithSong = { name, songId ->
                                    viewModel.createPlaylist(name, songId)
                                },
                                onUnlockDailyLimit = {
                                    requestParentalUnlock(
                                        if (strings.language == AppLanguage.AR) "تمديد وقت المشاهدة" else "Extend Watch Time",
                                    ) {
                                        viewModel.resetTodayWatchTime()
                                    }
                                },
                                onUnlockBedtime = {
                                    requestParentalUnlock(
                                        if (strings.language == AppLanguage.AR) "فتح وقت النوم" else "Unlock Bedtime",
                                    ) {
                                        viewModel.unlockBedtimeTemporarily()
                                    }
                                },
                                onSaveKidProfile = { name, avatarId ->
                                    viewModel.saveKidProfile(name, avatarId)
                                },
                                onOpenQuiz = {
                                    navController.navigate(AppRoutes.QUIZ)
                                },
                                onDismissAnnouncement = { id ->
                                    viewModel.dismissActiveAnnouncement(id)
                                },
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
                                val catSongs = visibleSongs.filter { it.categoryId == catId }
                                CategoryScreen(
                                    category = category,
                                    songs = catSongs,
                                    playCounts = playCounts,
                                    playbackPositions = playbackPositions,
                                    favoriteIds = favoriteIds,
                                    playlists = playlists,
                                    onBack = { navController.popBackStack() },
                                    onPlaySong = { song, queue ->
                                        viewModel.playSong(song, queue)
                                        navController.navigate(AppRoutes.PLAYER)
                                    },
                                    onPlayAll = { queue ->
                                        if (queue.isNotEmpty()) {
                                            viewModel.playSong(queue.first(), queue)
                                            navController.navigate(AppRoutes.PLAYER)
                                        }
                                    },
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onAddSongToPlaylist = { plId, songId ->
                                        viewModel.addSongToPlaylist(plId, songId)
                                    },
                                    onCreatePlaylistWithSong = { name, songId ->
                                        viewModel.createPlaylist(name, songId)
                                    },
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
                                    viewModel.playSong(song, queue)
                                    navController.navigate(AppRoutes.PLAYER)
                                },
                                bottomContentPadding = bottomPadding,
                            )
                        }

                        composable(AppRoutes.PLAYER) {
                            val catName = catalog.categories
                                .firstOrNull { it.id == playerState.currentSong?.categoryId }
                                ?.name
                            PlayerScreen(
                                playerState = playerState,
                                categoryName = catName,
                                isFavorite = playerState.currentSong?.id in favoriteIds,
                                isDailyLimitReached = isDailyLimitReached,
                                dailyLimitMinutes = settings.dailyLimitMinutes,
                                isBedtimeActive = isBedtimeActive,
                                autoPlayNext = settings.autoPlayNext,
                                onBack = { navController.popBackStack() },
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onNext = { viewModel.playNext() },
                                onPrevious = { viewModel.playPrevious() },
                                onSeekTo = { viewModel.seekTo(it) },
                                onCycleRepeat = { viewModel.cycleRepeatMode() },
                                onToggleShuffle = { viewModel.toggleShuffle() },
                                onToggleAutoPlayNext = { viewModel.setAutoPlayNext(!settings.autoPlayNext) },
                                onSetFullscreen = { viewModel.setFullscreen(it) },
                                onToggleFavorite = {
                                    playerState.currentSong?.let { viewModel.toggleFavorite(it.id) }
                                },
                                onSetSleepTimer = { viewModel.setSleepTimerMinutes(it) },
                                onSubmitReport = { song, reason, details ->
                                    viewModel.submitSongReport(song, reason, details)
                                },
                                onYouTubeStateChanged = { playing, cur, dur ->
                                    viewModel.onYouTubeStateChanged(playing, cur, dur)
                                },
                                onYouTubeEnded = { viewModel.onYouTubeEnded() },
                                onYouTubeError = { viewModel.onYouTubeError(it) },
                                onLifecyclePause = { viewModel.pausePlayback() },
                                onUnlockDailyLimit = {
                                    requestParentalUnlock(
                                        if (strings.language == AppLanguage.AR) "تمديد وقت المشاهدة" else "Extend Watch Time",
                                    ) {
                                        viewModel.resetTodayWatchTime()
                                    }
                                },
                                onUnlockBedtime = {
                                    requestParentalUnlock(
                                        if (strings.language == AppLanguage.AR) "فتح وقت النوم" else "Unlock Bedtime",
                                    ) {
                                        viewModel.unlockBedtimeTemporarily()
                                    }
                                },
                                onPlayNextCard = { upcoming ->
                                    viewModel.playSong(upcoming, playerState.queue)
                                },
                                onShareSong = { song ->
                                    requestParentalUnlock(
                                        if (strings.language == AppLanguage.AR) "قفل الوالدين قبل المشاركة" else "Parental Gate: Share",
                                    ) {
                                        val shareText = "أنشودة بدون موسيقى: ${song.title}\n${song.youtubeUrl}"
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, strings.share))
                                    }
                                },
                                onOpenExternalUrl = { url ->
                                    val parsed = runCatching { Uri.parse(url) }.getOrNull()
                                    val scheme = parsed?.scheme?.lowercase()
                                    if (parsed != null && (scheme == "https" || scheme == "http")) {
                                        requestParentalUnlock(
                                            if (strings.language == AppLanguage.AR) "قفل الوالدين قبل الرابط الخارجي" else "Parental Gate: External Link",
                                        ) {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, parsed))
                                            }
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
                                playlists = playlists,
                                playbackPositions = playbackPositions,
                                onPlaySong = { song, queue ->
                                    viewModel.playSong(song, queue)
                                    navController.navigate(AppRoutes.PLAYER)
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onAddSongToPlaylist = { plId, songId ->
                                    viewModel.addSongToPlaylist(plId, songId)
                                },
                                onCreatePlaylistWithSong = { name, songId ->
                                    viewModel.createPlaylist(name, songId)
                                },
                                bottomContentPadding = bottomPadding,
                            )
                        }

                        composable(AppRoutes.FAVORITES) {
                            FavoritesScreen(
                                categories = visibleCategories,
                                allSongs = visibleSongs,
                                favoriteIds = favoriteIds,
                                playlists = playlists,
                                playbackPositions = playbackPositions,
                                onPlaySong = { song, queue ->
                                    viewModel.playSong(song, queue)
                                    navController.navigate(AppRoutes.PLAYER)
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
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
                                onOpenAdmin = {
                                    navController.navigate(AppRoutes.ADMIN)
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
                                onSaveSong = { song, isNew, onDone ->
                                    viewModel.saveSongAdmin(song, isNew, onDone)
                                },
                                onDeleteSong = { viewModel.deleteSongAdmin(it) },
                                onSaveCategory = { cat, isNew, onDone ->
                                    viewModel.saveCategoryAdmin(cat, isNew, onDone)
                                },
                                onDeleteCategory = { viewModel.deleteCategoryAdmin(it) },
                                onDeleteReport = { viewModel.deleteReportAdmin(it) },
                                onImportPlaylist = { url, catId, onDone ->
                                    viewModel.importPlaylistAsDrafts(url, catId, onDone)
                                },
                                onImportBatchLinks = { raw, catId, onDone ->
                                    viewModel.importBatchLinksAsDrafts(raw, catId, onDone)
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
                }
            }
        }

        pendingParentalAction?.let { action ->
            val gateSubtitle = if (strings.language == AppLanguage.AR) {
                "هذا القسم مخصص للوالدين فقط لحماية الأطفال"
            } else {
                "This section is protected for parents only"
            }
            ParentalGateDialog(
                title = parentalGateTitle,
                subtitle = gateSubtitle,
                onDismiss = { pendingParentalAction = null },
                onUnlocked = {
                    val toRun = action
                    pendingParentalAction = null
                    unlockedActionChannel.trySend(toRun)
                },
            )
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
