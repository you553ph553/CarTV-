package com.example

import com.example.R
import android.content.res.Configuration
import android.os.Bundle
import android.os.SystemClock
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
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
import com.example.car.CarInputDebugEvent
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
                CarCommand.NEXT, CarCommand.DOWN, CarCommand.RIGHT -> KeyEvent.KEYCODE_CHANNEL_UP
                CarCommand.PREVIOUS, CarCommand.UP, CarCommand.LEFT -> KeyEvent.KEYCODE_CHANNEL_DOWN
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
            val debugEnabled by CarKeys.debugOverlayEnabled.collectAsStateWithLifecycle()
            val debugEvents by CarKeys.debugEvents.collectAsStateWithLifecycle()
            LiveIptvTheme(themeMode = rootSettings.themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    LiveIptvNavHost(
                        isInPipMode = isInPipState,
                        onRegisterKeyHandler = { handler -> activeKeyEventHandler = handler },
                        onRegisterMenuCommandHandler = { handler -> activeMenuCommandHandler = handler },
                        onRegisterQueueSelectHandler = { handler -> activeQueueSelectHandler = handler },
                        viewModel = sharedViewModel
                    )
                    if (debugEnabled && !isInPipState) {
                        CarInputDebugOverlay(
                            events = debugEvents,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .safeDrawingPadding()
                                .padding(top = 8.dp, end = 12.dp)
                                .zIndex(99f)
                        )
                    }
                }
            }
        }
    }

    /**
     * Intercepte les événements rotatifs / molette / joystick AVANT que les listes Compose
     * ne consomment ACTION_SCROLL pour défiler sans déplacer le focus.
     */
    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (CarKeys.onGenericMotionEvent(event)) return true
        return super.dispatchGenericMotionEvent(event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (CarKeys.onGenericMotionEvent(event)) return true
        return super.onGenericMotionEvent(event)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (CarKeys.isDispatchingSynthetic) {
            return super.dispatchKeyEvent(event)
        }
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
        val handledBySuper = super.dispatchKeyEvent(event)
        if (!handledBySuper &&
            activeKeyEventHandler == null &&
            event.action == KeyEvent.ACTION_DOWN &&
            event.repeatCount == 0 &&
            (event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                event.keyCode == KeyEvent.KEYCODE_ENTER ||
                event.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
                event.keyCode == KeyEvent.KEYCODE_BUTTON_A)
        ) {
            // Si aucun élément n'avait le focus (ex. juste après un appui tactile), réveiller le focus.
            return activeMenuCommandHandler?.invoke(CarCommand.SELECT) == true
        }
        return handledBySuper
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
        fun tryMove(
            first: FocusDirection,
            second: FocusDirection? = null,
            third: FocusDirection? = null
        ): Boolean {
            return runCatching {
                if (focusManager.moveFocus(first)) return@runCatching true
                if (second != null && focusManager.moveFocus(second)) return@runCatching true
                if (third != null && focusManager.moveFocus(third)) return@runCatching true
                false
            }.getOrDefault(false)
        }

        fun ensureActiveFocus(): Boolean {
            return runCatching {
                if (!hostView.hasFocus()) hostView.requestFocus()
                focusManager.moveFocus(FocusDirection.Enter) ||
                    focusManager.moveFocus(FocusDirection.Next) ||
                    focusManager.moveFocus(FocusDirection.Down)
            }.getOrDefault(false)
        }

        onRegisterMenuCommandHandler { command ->
            if (!hostView.isAttachedToWindow) return@onRegisterMenuCommandHandler false
            when (command) {
                CarCommand.UP ->
                    tryMove(FocusDirection.Up, FocusDirection.Previous) || ensureActiveFocus()
                CarCommand.DOWN ->
                    tryMove(FocusDirection.Down, FocusDirection.Next) || ensureActiveFocus()
                CarCommand.LEFT ->
                    tryMove(FocusDirection.Left, FocusDirection.Previous) || ensureActiveFocus()
                CarCommand.RIGHT ->
                    tryMove(FocusDirection.Right, FocusDirection.Next) || ensureActiveFocus()
                CarCommand.NEXT ->
                    tryMove(FocusDirection.Down, FocusDirection.Next, FocusDirection.Right) ||
                        ensureActiveFocus()
                CarCommand.PREVIOUS ->
                    tryMove(FocusDirection.Up, FocusDirection.Previous, FocusDirection.Left) ||
                        ensureActiveFocus()
                CarCommand.SELECT, CarCommand.PLAY, CarCommand.PAUSE -> {
                    CarKeys.runWithSyntheticGuard {
                        runCatching {
                            val now = SystemClock.uptimeMillis()
                            val down = KeyEvent(
                                now,
                                now,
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
                                now,
                                now,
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
                            (d || u) || ensureActiveFocus()
                        }.getOrDefault(false)
                    }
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
private fun CarInputDebugOverlay(
    events: List<CarInputDebugEvent>,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xD90A0F18),
        border = BorderStroke(1.dp, Color(0x664A9EFF)),
        shadowElevation = 8.dp,
        modifier = modifier
            .widthIn(min = 240.dp, max = 380.dp)
            .testTag("car_input_debug_overlay")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "DEBUG COMMANDES VOITURE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF60A5FA),
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${events.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8)
                )
            }
            if (events.isEmpty()) {
                Text(
                    text = "En attente d'événements molette/DPAD/touches…",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = Color(0xFFCBD5E1)
                )
            } else {
                events.forEach { ev ->
                    val typeColor = when (ev.type) {
                        "MOTION" -> Color(0xFF22D3EE)
                        "KEY" -> Color(0xFFFBBF24)
                        "MEDIA" -> Color(0xFF34D399)
                        "CMD" -> Color(0xFF60A5FA)
                        else -> Color(0xFFCBD5E1)
                    }
                    val shortCode = ev.code.removePrefix("KEYCODE_")
                    val line = buildString {
                        append("[")
                        append(ev.type)
                        append("|")
                        append(ev.source)
                        append("] ")
                        append(shortCode)
                        append(" ")
                        append(ev.action)
                        if (ev.value.isNotBlank()) {
                            append(" (")
                            append(ev.value)
                            append(")")
                        }
                    }
                    Text(
                        text = line,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        color = typeColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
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

@Composable
private fun CarInputDebugOverlay(
    events: List<CarInputDebugEvent>,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xD90A0F18),
        border = BorderStroke(1.dp, Color(0x664A9EFF)),
        shadowElevation = 8.dp,
        modifier = modifier
            .widthIn(min = 240.dp, max = 380.dp)
            .testTag("car_input_debug_overlay")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "DEBUG COMMANDES VOITURE",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF60A5FA),
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${events.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8)
                )
            }
            if (events.isEmpty()) {
                Text(
                    text = "En attente d'événements molette/DPAD/touches…",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = Color(0xFFCBD5E1)
                )
            } else {
                events.forEach { ev ->
                    val typeColor = when (ev.type) {
                        "MOTION" -> Color(0xFF22D3EE)
                        "KEY" -> Color(0xFFFBBF24)
                        "MEDIA" -> Color(0xFF34D399)
                        "CMD" -> Color(0xFF60A5FA)
                        else -> Color(0xFFCBD5E1)
                    }
                    val shortCode = ev.code.removePrefix("KEYCODE_")
                    val line = buildString {
                        append("[")
                        append(ev.type)
                        append("|")
                        append(ev.source)
                        append("] ")
                        append(shortCode)
                        append(" ")
                        append(ev.action)
                        if (ev.value.isNotBlank()) {
                            append(" (")
                            append(ev.value)
                            append(")")
                        }
                    }
                    Text(
                        text = line,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        color = typeColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

