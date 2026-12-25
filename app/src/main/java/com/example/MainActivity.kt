package com.example

import com.example.R
import android.content.res.Configuration
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.GitHubUpdateManager
import com.example.car.CarCommand
import com.example.car.CarCommandTarget
import com.example.car.CarKeys
import com.example.data.IptvRepository
import com.example.data.UpdateUiState
import com.example.ui.ChannelsScreenState
import com.example.ui.IptvViewModel
import com.example.ui.StartupTarget
import com.example.ui.components.OtaUpdateDialog
import com.example.ui.navigation.ChannelsRoute
import com.example.ui.navigation.FavoritesRoute
import com.example.ui.navigation.PlayerRoute
import com.example.ui.navigation.PlaylistsRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.SnrtRoute
import com.example.ui.navigation.VenolieRoute
import com.example.ui.screens.ChannelsScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SnrtScreen
import com.example.ui.screens.VenoliePlayerScreen
import com.example.ui.theme.LiveIptvTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity(), CarCommandTarget {

    override fun isPlayerActive(): Boolean = activeKeyEventHandler != null

    /** Dans le lecteur : suivant/précédent changent de chaîne, lecture/pause répond immédiatement.
     *  Dans les menus : les commandes autoradio/volant déplacent et valident le focus Compose. */
    override fun onCarCommand(command: CarCommand): Boolean {
        if (command == CarCommand.BACK) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        val handler = activeKeyEventHandler
        if (handler != null) {
            val code = when (command) {
                CarCommand.NEXT -> KeyEvent.KEYCODE_CHANNEL_UP
                CarCommand.PREVIOUS -> KeyEvent.KEYCODE_CHANNEL_DOWN
                CarCommand.PLAY -> KeyEvent.KEYCODE_MEDIA_PLAY
                CarCommand.PAUSE -> KeyEvent.KEYCODE_MEDIA_PAUSE
                else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
            }
            val handled = handler(KeyEvent(KeyEvent.ACTION_DOWN, code))
            if (handled) {
                handler(KeyEvent(KeyEvent.ACTION_UP, code))
                return true
            }
        }
        return activeMenuCommandHandler?.invoke(command) ?: false
    }

    override fun onCarSelectQueueItem(queueId: Long): Boolean {
        return activeQueueSelectHandler?.invoke(queueId) ?: false
    }

    private var isInPipState by mutableStateOf(false)
    private var activeKeyEventHandler: ((KeyEvent) -> Boolean)? = null
    private var activeMenuCommandHandler: ((CarCommand) -> Boolean)? = null
    private var activeQueueSelectHandler: ((Long) -> Boolean)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val sharedViewModel: IptvViewModel = viewModel()
            val rootSettings by sharedViewModel.settings.collectAsStateWithLifecycle()
            LiveIptvTheme(themeMode = rootSettings.themeMode) {
                LiveIptvNavHost(
                    isInPipMode = isInPipState,
                    onRegisterKeyHandler = { handler -> activeKeyEventHandler = handler },
                    onRegisterMenuCommandHandler = { handler -> activeMenuCommandHandler = handler },
                    onRegisterQueueSelectHandler = { handler -> activeQueueSelectHandler = handler },
                    viewModel = sharedViewModel
                )
            }
        }
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (CarKeys.onGenericMotionEvent(event)) return true
        return super.onGenericMotionEvent(event)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (CarKeys.onKey(event)) return true
        val handler = activeKeyEventHandler
        if (handler != null) {
            if (handler(event)) return true
        } else {
            val menuCommand = when (event.keyCode) {
                KeyEvent.KEYCODE_CHANNEL_UP -> CarCommand.NEXT
                KeyEvent.KEYCODE_CHANNEL_DOWN -> CarCommand.PREVIOUS
                else -> null
            }
            if (menuCommand != null) {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    if (!onCarCommand(menuCommand)) {
                        CarKeys.dispatchExternalCommand(menuCommand)
                    }
                }
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipState = isInPictureInPictureMode
    }
}

@Composable
private fun LiveIptvNavHost(
    isInPipMode: Boolean,
    onRegisterKeyHandler: (((KeyEvent) -> Boolean)?) -> Unit,
    onRegisterMenuCommandHandler: (((CarCommand) -> Boolean)?) -> Unit,
    onRegisterQueueSelectHandler: (((Long) -> Boolean)?) -> Unit = {},
    viewModel: IptvViewModel = viewModel()
) {
    val startupTarget by viewModel.startupTarget.collectAsStateWithLifecycle()
    var minSplashElapsed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(1000L)
        minSplashElapsed = true
    }

    if (!minSplashElapsed || startupTarget is StartupTarget.Loading) {
        SplashBannerScreen()
        return
    }

    val navController = rememberNavController()

    val startDestination: Any = remember(startupTarget) {
        when (val target = startupTarget) {
            is StartupTarget.Player -> PlayerRoute(
                playlistId = IptvRepository.ALL_PLAYLISTS_ID,
                channelId = target.channel.id
            )
            else -> PlaylistsRoute
        }
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val globalUpdateState by viewModel.updateState.collectAsStateWithLifecycle()
    val showGlobalUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val globalSettings by viewModel.settings.collectAsStateWithLifecycle()
    val availableUpdateTag = (globalUpdateState as? UpdateUiState.Available)?.release?.tagName
    val latestUpdateState = androidx.compose.runtime.rememberUpdatedState(globalUpdateState)
    var screenKeyHandler by remember { mutableStateOf<((KeyEvent) -> Boolean)?>(null) }
    var screenQueueSelectHandler by remember { mutableStateOf<((Long) -> Boolean)?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME &&
                latestUpdateState.value is UpdateUiState.NeedsInstallPermission &&
                GitHubUpdateManager.canInstallPackages(context)
            ) {
                viewModel.retryInstallDownloadedApk(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val focusManager = LocalFocusManager.current
    val hostView = LocalView.current

    DisposableEffect(screenKeyHandler) {
        onRegisterKeyHandler(screenKeyHandler)
        onDispose { onRegisterKeyHandler(null) }
    }

    DisposableEffect(screenQueueSelectHandler) {
        onRegisterQueueSelectHandler(screenQueueSelectHandler)
        onDispose { onRegisterQueueSelectHandler(null) }
    }

    DisposableEffect(focusManager, hostView) {
        onRegisterMenuCommandHandler { command ->
            if (!hostView.isAttachedToWindow) return@onRegisterMenuCommandHandler false
            when (command) {
                CarCommand.NEXT -> {
                    runCatching {
                        focusManager.moveFocus(FocusDirection.Next) ||
                            focusManager.moveFocus(FocusDirection.Down) ||
                            focusManager.moveFocus(FocusDirection.Right)
                    }.getOrDefault(false)
                }
                CarCommand.PREVIOUS -> {
                    runCatching {
                        focusManager.moveFocus(FocusDirection.Previous) ||
                            focusManager.moveFocus(FocusDirection.Up) ||
                            focusManager.moveFocus(FocusDirection.Left)
                    }.getOrDefault(false)
                }
                CarCommand.SELECT, CarCommand.PLAY, CarCommand.PAUSE -> {
                    runCatching {
                        val down = KeyEvent(
                            0L,
                            0L,
                            KeyEvent.ACTION_DOWN,
                            KeyEvent.KEYCODE_DPAD_CENTER,
                            0,
                            0,
                            KeyCharacterMap.VIRTUAL_KEYBOARD,
                            0,
                            0,
                            InputDevice.SOURCE_DPAD
                        )
                        val up = KeyEvent(
                            0L,
                            0L,
                            KeyEvent.ACTION_UP,
                            KeyEvent.KEYCODE_DPAD_CENTER,
                            0,
                            0,
                            KeyCharacterMap.VIRTUAL_KEYBOARD,
                            0,
                            0,
                            InputDevice.SOURCE_DPAD
                        )
                        val d = hostView.dispatchKeyEvent(down)
                        val u = hostView.dispatchKeyEvent(up)
                        d || u
                    }.getOrDefault(false)
                }
                CarCommand.BACK -> false
            }
        }
        onDispose { onRegisterMenuCommandHandler(null) }
    }

    fun navigateTopTab(route: Any) {
        navController.navigate(route) {
            popUpTo<PlaylistsRoute> { inclusive = false }
            launchSingleTop = true
        }
    }

    fun navigateToChannelsGrid() {
        viewModel.resetChannelFilters()
        navigateTopTab(ChannelsRoute(playlistId = IptvRepository.ALL_PLAYLISTS_ID, showTopNav = true))
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { fadeIn(animationSpec = tween(140)) },
        exitTransition = { fadeOut(animationSpec = tween(100)) },
        popEnterTransition = { fadeIn(animationSpec = tween(140)) },
        popExitTransition = { fadeOut(animationSpec = tween(100)) }
    ) {
        composable<PlaylistsRoute> {
            val playlists by viewModel.playlists.collectAsStateWithLifecycle()
            val favoriteChannels by viewModel.favoriteChannels.collectAsStateWithLifecycle()
            val recentChannels by viewModel.recentChannels.collectAsStateWithLifecycle()
            val firstChannel by viewModel.firstChannel.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
            val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

            val snrtChannels by viewModel.snrtChannels.collectAsStateWithLifecycle()
            val marocBouquet by viewModel.marocBouquet.collectAsStateWithLifecycle()
            val allChannelCount by viewModel.allChannelCount.collectAsStateWithLifecycle()
            val homeChannelsPreview by viewModel.homeChannelsPreview.collectAsStateWithLifecycle()

            PlaylistsScreen(
                playlists = playlists,
                favoriteChannels = favoriteChannels,
                recentChannels = recentChannels,
                firstChannel = firstChannel,
                homeChannelsPreview = homeChannelsPreview,
                showLogos = settings.showLogos,
                isBusy = isBusy,
                feedbackMessage = feedbackMessage,
                onClearFeedback = viewModel::clearFeedback,
                onNavigateChannels = { navigateToChannelsGrid() },
                onNavigateFavorites = {
                    viewModel.resetChannelFilters()
                    navigateTopTab(FavoritesRoute)
                },
                onNavigateSettings = { navigateTopTab(SettingsRoute) },
                onOpenPlaylist = { playlist ->
                    viewModel.resetChannelFilters()
                    navController.navigate(ChannelsRoute(playlistId = playlist.id))
                },
                onPlayChannel = { channel ->
                    navController.navigate(
                        PlayerRoute(
                            playlistId = IptvRepository.ALL_PLAYLISTS_ID,
                            channelId = channel.id
                        )
                    )
                },
                onRefreshPlaylist = { playlist -> viewModel.refreshPlaylist(playlist.id) },
                onRenamePlaylist = { playlist, newName -> viewModel.renamePlaylist(playlist.id, newName) },
                onDeletePlaylist = { playlist -> viewModel.deletePlaylist(playlist.id) },
                updateBadgeTag = availableUpdateTag,
                onClickUpdateBadge = { viewModel.openUpdateDialog(forceCheck = false) },
                snrtChannels = snrtChannels,
                marocBouquet = marocBouquet,
                onPlayMarocEntry = { entry ->
                    if (entry.entityId != null) {
                        navController.navigate(
                            PlayerRoute(
                                playlistId = IptvRepository.ALL_PLAYLISTS_ID,
                                channelId = entry.entityId
                            )
                        )
                    } else if (entry.snrtChannel != null) {
                        viewModel.openSnrtChannel(entry.snrtChannel) { _, channelId ->
                            navController.navigate(
                                PlayerRoute(
                                    playlistId = IptvRepository.ALL_PLAYLISTS_ID,
                                    channelId = channelId
                                )
                            )
                        }
                    }
                },
                onPlaySnrtChannel = { snrtChannel ->
                    viewModel.openSnrtChannel(snrtChannel) { _, channelId ->
                        navController.navigate(
                            PlayerRoute(
                                playlistId = IptvRepository.ALL_PLAYLISTS_ID,
                                channelId = channelId
                            )
                        )
                    }
                },
                onOpenSnrtScreen = {
                    navController.navigate(SnrtRoute)
                },
                allChannelCount = allChannelCount,
                onOpenAllChannels = { navigateToChannelsGrid() },
                profileFirstName = settings.profileFirstName,
                profilePhotoUri = settings.profilePhotoUri.ifBlank { null },
                profileIsGoogleLinked = settings.profileIsGoogleLinked,
                onSaveUserProfile = viewModel::setUserProfile,
                onClearUserProfile = viewModel::clearUserProfile
            )
        }

        composable<SnrtRoute> {
            val snrtChannels by viewModel.snrtChannels.collectAsStateWithLifecycle()
            val marocBouquet by viewModel.marocBouquet.collectAsStateWithLifecycle()
            val configSource by viewModel.snrtConfigSource.collectAsStateWithLifecycle()
            val isRefreshing by viewModel.snrtRefreshing.collectAsStateWithLifecycle()
            val statusMessage by viewModel.snrtStatusMessage.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

            SnrtScreen(
                channels = snrtChannels,
                bouquetEntries = marocBouquet,
                configSource = configSource,
                isRefreshing = isRefreshing,
                showLogos = settings.showLogos,
                statusMessage = statusMessage,
                feedbackMessage = feedbackMessage,
                onClearFeedback = viewModel::clearFeedback,
                onRefreshConfig = viewModel::refreshSnrtConfig,
                onPlayMarocEntry = { entry ->
                    if (entry.entityId != null) {
                        navController.navigate(
                            PlayerRoute(
                                playlistId = IptvRepository.ALL_PLAYLISTS_ID,
                                channelId = entry.entityId
                            )
                        )
                    } else if (entry.snrtChannel != null) {
                        viewModel.openSnrtChannel(entry.snrtChannel) { _, channelId ->
                            navController.navigate(
                                PlayerRoute(
                                    playlistId = IptvRepository.ALL_PLAYLISTS_ID,
                                    channelId = channelId
                                )
                            )
                        }
                    }
                },
                onPlayChannel = { snrtChannel ->
                    viewModel.openSnrtChannel(snrtChannel) { _, channelId ->
                        navController.navigate(
                            PlayerRoute(
                                playlistId = IptvRepository.ALL_PLAYLISTS_ID,
                                channelId = channelId
                            )
                        )
                    }
                },
                onOpenVenolieAlAoula = {
                    navController.navigate(VenolieRoute)
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable<VenolieRoute> {
            VenoliePlayerScreen(
                onBack = { navController.popBackStack() },
                onRegisterKeyHandler = { handler -> screenKeyHandler = handler }
            )
        }

        composable<FavoritesRoute> {
            val state by remember {
                viewModel.observeFavoritesState()
            }.collectAsStateWithLifecycle(initialValue = ChannelsScreenState(favoritesOnly = true))
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
            val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

            ChannelsScreen(
                state = state,
                showLogos = settings.showLogos,
                isBusy = isBusy,
                feedbackMessage = feedbackMessage,
                onClearFeedback = viewModel::clearFeedback,
                onBack = {
                    if (!navController.popBackStack()) {
                        navController.navigate(PlaylistsRoute) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                showTopNav = true,
                onNavigateHome = { navigateTopTab(PlaylistsRoute) },
                onNavigateChannels = { navigateToChannelsGrid() },
                onNavigateSettings = { navigateTopTab(SettingsRoute) },
                onSearchChange = viewModel::setSearchQuery,
                onSelectGroup = viewModel::setSelectedGroup,
                onLoadMore = viewModel::loadMoreChannels,
                onRefresh = {},
                onOpenChannel = { channel ->
                    navController.navigate(
                        PlayerRoute(
                            playlistId = channel.playlistId,
                            channelId = channel.id,
                            searchQuery = state.searchQuery,
                            favoritesOnly = true
                        )
                    )
                },
                onToggleFavorite = viewModel::toggleFavorite,
                updateBadgeTag = availableUpdateTag,
                onClickUpdateBadge = { viewModel.openUpdateDialog(forceCheck = false) }
            )
        }

        composable<ChannelsRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<ChannelsRoute>()
            val state by remember(route.playlistId) {
                viewModel.observeChannelsState(route.playlistId)
            }.collectAsStateWithLifecycle(initialValue = ChannelsScreenState())
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
            val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

            ChannelsScreen(
                state = state,
                showLogos = settings.showLogos,
                isBusy = isBusy,
                feedbackMessage = feedbackMessage,
                onClearFeedback = viewModel::clearFeedback,
                onBack = { navController.popBackStack() },
                showTopNav = route.showTopNav,
                onNavigateHome = { navigateTopTab(PlaylistsRoute) },
                onNavigateFavorites = {
                    viewModel.resetChannelFilters()
                    navigateTopTab(FavoritesRoute)
                },
                onNavigateSettings = { navigateTopTab(SettingsRoute) },
                onSearchChange = viewModel::setSearchQuery,
                onSelectGroup = viewModel::setSelectedGroup,
                onLoadMore = viewModel::loadMoreChannels,
                onRefresh = {
                    if (route.playlistId <= 0L) {
                        viewModel.refreshAllPlaylists()
                    } else {
                        viewModel.refreshPlaylist(route.playlistId)
                    }
                },
                onOpenChannel = { channel ->
                    navController.navigate(
                        PlayerRoute(
                            playlistId = route.playlistId,
                            channelId = channel.id,
                            selectedGroup = state.selectedGroup,
                            searchQuery = state.searchQuery,
                            favoritesOnly = false
                        )
                    )
                },
                onToggleFavorite = viewModel::toggleFavorite,
                updateBadgeTag = availableUpdateTag,
                onClickUpdateBadge = { viewModel.openUpdateDialog(forceCheck = false) }
            )
        }

        composable<PlayerRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<PlayerRoute>()
            val seedChannel = remember(route.channelId, startupTarget) {
                (startupTarget as? StartupTarget.Player)?.channel?.takeIf { it.id == route.channelId }
            }

            var playerChannels by remember(
                route.playlistId,
                route.channelId,
                route.selectedGroup,
                route.searchQuery,
                route.favoritesOnly
            ) {
                mutableStateOf(if (seedChannel != null) listOf(seedChannel) else emptyList())
            }

            LaunchedEffect(
                route.playlistId,
                route.channelId,
                route.selectedGroup,
                route.searchQuery,
                route.favoritesOnly
            ) {
                if (playerChannels.isEmpty()) {
                    viewModel.getChannelById(route.channelId)?.let { single ->
                        playerChannels = listOf(single)
                    }
                }
                val fullList = viewModel.getFilteredChannelsForPlayer(
                    playlistId = route.playlistId,
                    selectedGroup = route.selectedGroup,
                    searchQuery = route.searchQuery,
                    favoritesOnly = route.favoritesOnly
                )
                if (fullList.isNotEmpty()) {
                    playerChannels = fullList
                }
            }

            val favoriteChannels by viewModel.favoriteChannels.collectAsStateWithLifecycle()
            val favoriteChannelIds = remember(favoriteChannels) {
                favoriteChannels.mapTo(HashSet(favoriteChannels.size)) { it.id }
            }
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

            if (playerChannels.isNotEmpty()) {
                PlayerScreen(
                    channels = playerChannels,
                    initialChannelId = route.channelId,
                    favoriteChannelIds = favoriteChannelIds,
                    settings = settings,
                    feedbackMessage = feedbackMessage,
                    onClearFeedback = viewModel::clearFeedback,
                    isInPipMode = isInPipMode,
                    onRegisterKeyHandler = { handler -> screenKeyHandler = handler },
                    onRegisterQueueSelectHandler = { handler -> screenQueueSelectHandler = handler },
                    onMarkWatched = viewModel::markChannelWatched,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onBack = {
                        if (!navController.popBackStack()) {
                            navController.navigate(PlaylistsRoute) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
        }

        composable<SettingsRoute> {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val updateState by viewModel.updateState.collectAsStateWithLifecycle()
            val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
            val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

            SettingsScreen(
                settings = settings,
                updateState = updateState,
                isBusy = isBusy,
                onAddUrl = { url, name -> viewModel.addPlaylistFromUrl(url, name) },
                onAddFileUri = { uri -> viewModel.addPlaylistFromUri(uri) },
                feedbackMessage = feedbackMessage,
                onClearFeedback = viewModel::clearFeedback,
                onNavigateHome = { navigateTopTab(PlaylistsRoute) },
                onNavigateChannels = { navigateToChannelsGrid() },
                onNavigateFavorites = {
                    viewModel.resetChannelFilters()
                    navigateTopTab(FavoritesRoute)
                },
                onResumeLastChange = viewModel::setResumeLast,
                onBgAudioEnabledChange = viewModel::setBgAudioEnabled,
                onShowLogosChange = viewModel::setShowLogos,
                onBufferPresetChange = viewModel::setBufferPreset,
                onClearRecents = viewModel::clearRecents,
                onAspectModeChange = viewModel::setAspectMode,
                onThemeModeChange = viewModel::setThemeMode,
                onKeepScreenOnChange = viewModel::setKeepScreenOn,
                onAutoPlayNextChange = viewModel::setAutoPlayNextOnError,
                onOverlayTimeoutChange = viewModel::setOverlayTimeoutSeconds,
                onUserAgentChange = viewModel::setCustomUserAgent,
                onCheckUpdates = { viewModel.openUpdateDialog(forceCheck = true) },
                onOpenUpdateDialog = { viewModel.openUpdateDialog(forceCheck = false) }
            )
        }
    }

    if (showGlobalUpdateDialog && !isInPipMode) {
        val repoSlug = GitHubUpdateManager.DEFAULT_GITHUB_REPO
        OtaUpdateDialog(
            updateState = globalUpdateState,
            githubRepo = repoSlug,
            onUpdateNow = { viewModel.downloadAndInstallUpdate(context) },
            onCheckAgain = { viewModel.checkForUpdates(silent = false) },
            onOpenInstallPermission = { viewModel.openInstallPermissionSettings(context) },
            onRetryInstall = { viewModel.retryInstallDownloadedApk(context) },
            onOpenGithub = {
                GitHubUpdateManager.openUrlInBrowser(
                    context,
                    "https://github.com/$repoSlug/releases"
                )
            },
            onDismiss = viewModel::dismissUpdateDialog
        )
    }
}

@Composable
private fun SplashBannerScreen() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .testTag("splash_screen")
    ) {
        Image(
            painter = painterResource(R.drawable.ic_liveiptv_hd_foreground),
            contentDescription = stringResource(R.string.iptv_app_name),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .widthIn(max = 280.dp)
                .aspectRatio(1f)
                .testTag("splash_banner_image")
        )
    }
}
