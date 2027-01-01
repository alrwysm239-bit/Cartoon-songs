package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.network.AppUpdater
import com.example.ui.MainViewModel
import com.example.ui.components.AnasheedBottomBar
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.BottomNavTab
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.ParentalGateDialog
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.CategoryScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AnasheedTheme
import com.example.ui.theme.LocalAppColors

object AppRoutes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val FAVORITES = "favorites"
    const val SETTINGS = "settings"
    const val PLAYER = "player"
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
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val adminState by viewModel.adminState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val recentIds by viewModel.recentIds.collectAsStateWithLifecycle()
    val playCounts by viewModel.playCounts.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val isDailyLimitReached by viewModel.isDailyLimitReached.collectAsStateWithLifecycle()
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
    ) {
        val colors = LocalAppColors.current
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.HOME

        val bottomBarActiveRoute = when {
            currentRoute == AppRoutes.HOME || currentRoute.startsWith("category") -> AppRoutes.HOME
            currentRoute == AppRoutes.SEARCH -> AppRoutes.SEARCH
            currentRoute == AppRoutes.FAVORITES -> AppRoutes.FAVORITES
            currentRoute == AppRoutes.SETTINGS || currentRoute == AppRoutes.ADMIN -> AppRoutes.SETTINGS
            else -> AppRoutes.HOME
        }

        val showMiniPlayer = currentRoute != AppRoutes.PLAYER &&
            currentRoute != AppRoutes.ADMIN &&
            playerState.currentSong != null

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.navyBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (currentRoute != AppRoutes.ADMIN) {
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
                            onNavigate = { tab ->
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
                                            requestParentalUnlock("قفل الوالدين قبل الإعدادات") {
                                                navController.navigate(AppRoutes.SETTINGS) {
                                                    popUpTo(AppRoutes.HOME)
                                                    launchSingleTop = true
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            },
        ) { innerPadding ->
            val bottomPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())

            NavHost(
                navController = navController,
                startDestination = AppRoutes.HOME,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(AppRoutes.HOME) {
                    HomeScreen(
                        catalog = catalog,
                        recentIds = recentIds,
                        playCounts = playCounts,
                        favoriteIds = favoriteIds,
                        playlists = playlists,
                        isDailyLimitReached = isDailyLimitReached,
                        dailyLimitMinutes = settings.dailyLimitMinutes,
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
                            requestParentalUnlock("تمديد وقت المشاهدة") {
                                viewModel.resetTodayWatchTime()
                            }
                        },
                        bottomContentPadding = bottomPadding,
                    )
                }

                composable(
                    route = AppRoutes.CATEGORY,
                    arguments = listOf(navArgument("categoryId") { type = NavType.StringType }),
                ) { entry ->
                    val catId = entry.arguments?.getString("categoryId").orEmpty()
                    val category = catalog.categories.firstOrNull { it.id == catId }
                    if (category != null) {
                        val catSongs = catalog.publishedSongs.filter { it.categoryId == catId }
                        CategoryScreen(
                            category = category,
                            songs = catSongs,
                            playCounts = playCounts,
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
                        onBack = { navController.popBackStack() },
                        onTogglePlayPause = { viewModel.togglePlayPause() },
                        onNext = { viewModel.playNext() },
                        onPrevious = { viewModel.playPrevious() },
                        onSeekTo = { viewModel.seekTo(it) },
                        onCycleRepeat = { viewModel.cycleRepeatMode() },
                        onToggleShuffle = { viewModel.toggleShuffle() },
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
                            requestParentalUnlock("تمديد وقت المشاهدة") {
                                viewModel.resetTodayWatchTime()
                            }
                        },
                        onPlayNextCard = { upcoming ->
                            viewModel.playSong(upcoming, playerState.queue)
                        },
                        onShareSong = { song ->
                            requestParentalUnlock("قفل الوالدين قبل المشاركة") {
                                val shareText = "أنشودة بدون موسيقى: ${song.title}\n${song.youtubeUrl}"
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(intent, "مشاركة النشيد"))
                            }
                        },
                        onOpenExternalUrl = { url ->
                            val parsed = runCatching { Uri.parse(url) }.getOrNull()
                            val scheme = parsed?.scheme?.lowercase()
                            if (parsed != null && (scheme == "https" || scheme == "http")) {
                                requestParentalUnlock("قفل الوالدين قبل الرابط الخارجي") {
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
                        categories = catalog.categories,
                        songs = catalog.publishedSongs,
                        favoriteIds = favoriteIds,
                        playlists = playlists,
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
                        categories = catalog.categories,
                        allSongs = catalog.publishedSongs,
                        favoriteIds = favoriteIds,
                        playlists = playlists,
                        onPlaySong = { song, queue ->
                            viewModel.playSong(song, queue)
                            navController.navigate(AppRoutes.PLAYER)
                        },
                        onToggleFavorite = { viewModel.toggleFavorite(it) },
                        onCreatePlaylist = { viewModel.createPlaylist(it) },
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
                        isSupabaseConfigured = viewModel.isSupabaseConfigured,
                        onSetDarkTheme = { viewModel.setThemeDark(it) },
                        onSetFontScale = { viewModel.setFontScale(it) },
                        onSetDailyLimitMinutes = { viewModel.setDailyLimitMinutes(it) },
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
                        bottomContentPadding = bottomPadding,
                    )
                }
            }
        }

        pendingParentalAction?.let { action ->
            ParentalGateDialog(
                title = parentalGateTitle,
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
