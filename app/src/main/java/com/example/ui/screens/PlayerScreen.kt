package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.util.Rational
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.upstream.DefaultAllocator
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.car.CarKeys
import com.example.data.AppSettings
import com.example.data.AspectMode
import com.example.data.ChannelEntity
import com.example.data.RecordingProgress
import com.example.data.SnrtChannels
import com.example.player.LivePreviewStore
import com.example.player.PlayerHolder
import com.example.player.VideoQualityHelper
import com.example.player.VideoQualityOption
import com.example.service.KeepAliveService
import com.example.ui.components.AppIcons
import com.example.ui.components.CarAutoChannelRow
import com.example.ui.components.CarAutoFloatingCircleButton
import com.example.ui.components.CarAutoFloatingPanel
import com.example.ui.components.CarAutoHairlineDivider
import com.example.ui.components.CarAutoListScrollbar
import com.example.ui.components.PlayerQualityDialog
import com.example.ui.theme.BroadcastBlue
import com.example.ui.theme.CinemaSurface
import com.example.ui.theme.CinemaSurfaceElevated
import com.example.ui.theme.CinemaSurfaceVariant
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.RecordingRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

private val RemoteRed = Color(0xFFFF6B6B)
private val RemoteGreen = Color(0xFF5CE07D)
private val RemoteYellow = Color(0xFFFFD93D)
private val RemoteBlue = Color(0xFF60A5FA)
private val TopHudScrim = Brush.verticalGradient(colors = listOf(Color(0xC8000000), Color.Transparent))
private val BottomHudScrim = Brush.verticalGradient(colors = listOf(Color.Transparent, Color(0xCC000000)))
private val LabelTextShadow = Shadow(color = Color(0xEE000000), offset = Offset(0f, 2f), blurRadius = 6f)

private fun findHttpStatusCode(error: Throwable?): Int? {
    var cursor: Throwable? = error
    var depth = 0
    while (cursor != null && depth < 10) {
        if (cursor is HttpDataSource.InvalidResponseCodeException) {
            return cursor.responseCode
        }
        cursor = cursor.cause
        depth++
    }
    return null
}

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    channels: List<ChannelEntity>,
    initialChannelId: Long,
    favoriteChannelIds: Set<Long>,
    settings: AppSettings,
    feedbackMessage: String?,
    onClearFeedback: () -> Unit,
    isInPipMode: Boolean,
    onRegisterKeyHandler: (((KeyEvent) -> Boolean)?) -> Unit,
    onRegisterQueueSelectHandler: (((Long) -> Boolean)?) -> Unit = {},
    onMarkWatched: (Long) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val rootFocusRequester = remember { FocusRequester() }
    val topBackFocusRequester = remember { FocusRequester() }
    val qualityFocusRequester = remember { FocusRequester() }
    val favFocusRequester = remember { FocusRequester() }
    val listFocusRequester = remember { FocusRequester() }

    var activeChannelId by remember(initialChannelId) { mutableLongStateOf(initialChannelId) }
    var prevChannelId by remember(initialChannelId) { mutableLongStateOf(-1L) }
    var showOverlay by remember { mutableStateOf(false) }
    var showZapHud by remember { mutableStateOf(true) }
    var zapHudTick by remember { mutableIntStateOf(0) }
    var showChannelPicker by remember { mutableStateOf(false) }
    var showQualityDialog by remember { mutableStateOf(false) }
    var wasQualityDialogOpen by remember { mutableStateOf(false) }
    var availableQualities by remember { mutableStateOf<List<VideoQualityOption>>(emptyList()) }
    var selectedQualityHeight by remember { mutableStateOf<Int?>(null) }
    var currentVideoWidth by remember { mutableIntStateOf(0) }
    var currentVideoHeight by remember { mutableIntStateOf(0) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var infoBannerOverride by remember { mutableStateOf<Pair<String, String?>?>(null) }
    var reconnectCount by remember { mutableIntStateOf(0) }
    var reconnectTrigger by remember { mutableIntStateOf(0) }
    var retryCounter by remember { mutableIntStateOf(0) }
    var isResolvingSnrtToken by remember { mutableStateOf(false) }
    var forceSnrtTokenRefresh by remember { mutableStateOf(false) }
    var snrtTokenRetryCount by remember { mutableIntStateOf(0) }
    var lastManifestHttpCode by remember { mutableStateOf<Int?>(null) }
    var digitsBuffer by remember { mutableStateOf("") }
    var lastZapTime by remember { mutableLongStateOf(0L) }
    var childNavigationActive by remember { mutableStateOf(false) }
    var overlayInteractionTick by remember { mutableIntStateOf(0) }
    var ignoreNextOkKeyUp by remember { mutableStateOf(false) }
    var forceBgAudioOnStop by remember { mutableStateOf(false) }
    var toastText by remember { mutableStateOf<String?>(null) }
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }
    var isPlayerReady by remember { mutableStateOf(false) }

    val currentIndex = remember(channels, activeChannelId) {
        val idx = channels.indexOfFirst { it.id == activeChannelId }
        if (idx >= 0) idx else 0
    }
    val currentChannel = channels.getOrNull(currentIndex)
    val isCurrentFavorite = currentChannel != null && favoriteChannelIds.contains(currentChannel.id)

    fun captureCurrentFrame(force: Boolean = false) {
        val ch = currentChannel ?: return
        if (!isPlayerReady || playbackError != null) return
        LivePreviewStore.captureFromPlayerView(
            context = context,
            playerView = playerViewRef,
            channelId = ch.id,
            channelName = ch.name,
            videoWidth = currentVideoWidth,
            videoHeight = currentVideoHeight,
            force = force
        )
    }

    LaunchedEffect(feedbackMessage) {
        if (!feedbackMessage.isNullOrBlank()) {
            toastText = feedbackMessage
            onClearFeedback()
        }
    }

    LaunchedEffect(toastText) {
        if (toastText != null) {
            delay(2600L)
            toastText = null
        }
    }

    fun exitPlayer() {
        captureCurrentFrame(force = true)
        childNavigationActive = true
        PlayerHolder.release(context)
        onBack()
    }

    BackHandler {
        when {
            showQualityDialog -> showQualityDialog = false
            showChannelPicker -> showChannelPicker = false
            showOverlay -> showOverlay = false
            else -> exitPlayer()
        }
    }

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    val initialChannel = remember(channels, initialChannelId) {
        channels.firstOrNull { it.id == initialChannelId } ?: channels.firstOrNull()
    }
    val exoPlayer = remember(settings.bufferPreset) {
        PlayerHolder.getOrCreate(
            context = context,
            bufferPreset = settings.bufferPreset,
            userAgent = initialChannel?.userAgent ?: settings.customUserAgent,
            referrer = initialChannel?.referrer
        )
    }

    fun goToIndex(target: Int) {
        if (channels.isEmpty()) return
        val normalized = ((target % channels.size) + channels.size) % channels.size
        val nextChannel = channels.getOrNull(normalized) ?: return
        if (nextChannel.id != activeChannelId) {
            captureCurrentFrame(force = true)
            prevChannelId = activeChannelId
            activeChannelId = nextChannel.id
            isPlayerReady = false
        }
        reconnectCount = 0
        snrtTokenRetryCount = 0
        forceSnrtTokenRefresh = false
        lastManifestHttpCode = null
        playbackError = null
        infoBannerOverride = null
        PlayerHolder.clearPauseFlags()
    }

    fun zap(delta: Int) {
        if (channels.size < 2) return
        val now = SystemClock.uptimeMillis()
        if (now - lastZapTime < 180L) return
        lastZapTime = now
        goToIndex(currentIndex + delta)
        if (!showOverlay) {
            showZapHud = true
            zapHudTick++
        }
    }

    fun onDigitPressed(digit: Int) {
        if (channels.size < 2) return
        val nextDigits = if (digitsBuffer.length >= 4) digit.toString() else digitsBuffer + digit.toString()
        digitsBuffer = nextDigits
        val num = nextDigits.toIntOrNull()
        val preview = if (num != null) channels.getOrNull(num - 1)?.name else null
        infoBannerOverride = "Chaîne $nextDigits" to (preview ?: "Numéro inconnu")
        showOverlay = true
    }

    // PiP and recording removed from UI menus.

    // Keep latest actions for Activity-level dispatchKeyEvent so CH+/CH- & 4 colored keys
    // ALWAYS execute immediately even without pressing OK first or when PlayerView is present.
    val latestHandler by rememberUpdatedState<(KeyEvent) -> Boolean> { event ->
        val keyCode = event.keyCode
        val isOkKey = keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
            keyCode == KeyEvent.KEYCODE_ENTER ||
            keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER

        if (event.action == KeyEvent.ACTION_UP && ignoreNextOkKeyUp && isOkKey) {
            ignoreNextOkKeyUp = false
            return@rememberUpdatedState true
        }

        if (event.action != KeyEvent.ACTION_DOWN) {
            return@rememberUpdatedState false
        }
        val isFirst = event.repeatCount == 0

        // Steering-wheel / media-track controls MUST work even in PiP or background audio!
        when (keyCode) {
            KeyEvent.KEYCODE_CHANNEL_UP,
            KeyEvent.KEYCODE_PAGE_UP -> {
                if (!showChannelPicker && !showQualityDialog) {
                    zap(1)
                    return@rememberUpdatedState true
                }
            }
            KeyEvent.KEYCODE_CHANNEL_DOWN,
            KeyEvent.KEYCODE_PAGE_DOWN -> {
                if (!showChannelPicker && !showQualityDialog) {
                    zap(-1)
                    return@rememberUpdatedState true
                }
            }
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                if (isFirst) {
                    val play = when (keyCode) {
                        KeyEvent.KEYCODE_MEDIA_PLAY -> true
                        KeyEvent.KEYCODE_MEDIA_PAUSE -> false
                        else -> !exoPlayer.playWhenReady
                    }
                    if (play) {
                        PlayerHolder.clearPauseFlags()
                    } else {
                        PlayerHolder.pausedByUser = true
                        PlayerHolder.keepAlive = false
                        forceBgAudioOnStop = false
                        KeepAliveService.update(
                            context = context,
                            isRecording = KeepAliveService.isRecordingActive,
                            isBgAudio = false
                        )
                    }
                    exoPlayer.playWhenReady = play
                    CarKeys.updatePlaybackState(isPlaying = play, isBuffering = false)
                    infoBannerOverride = (if (play) "Lecture" else "Pause") to currentChannel?.name
                    if (!isInPipMode) {
                        showOverlay = true
                        overlayInteractionTick++
                    }
                }
                return@rememberUpdatedState true
            }
        }

        if (isInPipMode || showChannelPicker || showQualityDialog) {
            return@rememberUpdatedState false
        }

        when (keyCode) {
            KeyEvent.KEYCODE_LAST_CHANNEL -> {
                if (isFirst && prevChannelId > 0L) {
                    val idx = channels.indexOfFirst { it.id == prevChannelId }
                    if (idx >= 0) goToIndex(idx)
                }
                return@rememberUpdatedState true
            }

            // Remote shortcuts matching the 3 overlay actions:
            // Rouge = Qualité, Jaune = Favoris, Bleu = Liste
            KeyEvent.KEYCODE_PROG_RED -> {
                if (isFirst && currentChannel != null) {
                    showQualityDialog = true
                    overlayInteractionTick++
                }
                return@rememberUpdatedState true
            }
            KeyEvent.KEYCODE_PROG_YELLOW -> {
                if (isFirst && currentChannel != null) {
                    onToggleFavorite(currentChannel)
                    overlayInteractionTick++
                }
                return@rememberUpdatedState true
            }
            KeyEvent.KEYCODE_PROG_BLUE -> {
                if (isFirst) {
                    showOverlay = false
                    showChannelPicker = true
                }
                return@rememberUpdatedState true
            }
        }

        // Numeric channel entry (0..9)
        if (keyCode in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9) {
            if (isFirst) onDigitPressed(keyCode - KeyEvent.KEYCODE_0)
            return@rememberUpdatedState true
        }
        if (keyCode in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9) {
            if (isFirst) onDigitPressed(keyCode - KeyEvent.KEYCODE_NUMPAD_0)
            return@rememberUpdatedState true
        }

        // Arrows & OK: D-pad Up/Down zap channels directly when overlay is hidden
        // (acts as CH+/CH- for remotes without dedicated channel buttons).
        if (!showOverlay) {
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> {
                    zap(1)
                    return@rememberUpdatedState true
                }
                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    zap(-1)
                    return@rememberUpdatedState true
                }
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_NUMPAD_ENTER,
                KeyEvent.KEYCODE_MENU,
                KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    if (isFirst) {
                        if (isOkKey) ignoreNextOkKeyUp = true
                        showZapHud = false
                        showOverlay = true
                    }
                    return@rememberUpdatedState true
                }
            }
        } else {
            when (keyCode) {
                KeyEvent.KEYCODE_MENU -> {
                    showOverlay = false
                    return@rememberUpdatedState true
                }
                KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_DPAD_UP,
                KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                    overlayInteractionTick++
                }
            }
        }
        false
    }

    val channelNames = remember(channels) { channels.map { it.name } }
    val latestQueueSelect by rememberUpdatedState<(Long) -> Boolean> { queueId ->
        val idx = queueId.toInt()
        if (idx in channels.indices) {
            goToIndex(idx)
            true
        } else {
            false
        }
    }

    DisposableEffect(Unit) {
        onRegisterKeyHandler { event -> latestHandler(event) }
        onRegisterQueueSelectHandler { id -> latestQueueSelect(id) }
        onDispose {
            onRegisterKeyHandler(null)
            onRegisterQueueSelectHandler(null)
            if (!KeepAliveService.isBgAudioActive && !isInPipMode) {
                CarKeys.clearNowPlaying()
            }
        }
    }

    // Mirror active channel as a simulated music track for Škoda MaxiDOT / Swing 3 / steering-wheel.
    LaunchedEffect(currentChannel?.id, currentIndex, channelNames) {
        val ch = currentChannel ?: return@LaunchedEffect
        CarKeys.updateNowPlaying(
            title = ch.name,
            group = ch.groupTitle,
            index = currentIndex,
            total = channels.size,
            isPlaying = exoPlayer.playWhenReady,
            isBuffering = exoPlayer.playbackState == Player.STATE_BUFFERING,
            queueNames = channelNames
        )
    }

    // Apply digit buffer after 1.5s
    LaunchedEffect(digitsBuffer) {
        if (digitsBuffer.isNotEmpty()) {
            delay(1500L)
            val num = digitsBuffer.toIntOrNull()
            digitsBuffer = ""
            if (num != null && num in 1..channels.size) {
                goToIndex(num - 1)
            } else {
                infoBannerOverride = null
            }
        }
    }

    // Auto-reconnect up to 3 times on PlaybackException
    LaunchedEffect(reconnectTrigger) {
        if (reconnectTrigger > 0 && currentChannel != null) {
            delay(2000L)
            infoBannerOverride = null
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    val latestChannelForMetadata by rememberUpdatedState(currentChannel)
    val latestIndexForMetadata by rememberUpdatedState(currentIndex)
    val latestNamesForMetadata by rememberUpdatedState(channelNames)
    val latestTotalForMetadata by rememberUpdatedState(channels.size)

    DisposableEffect(exoPlayer, settings.bgAudioEnabled, settings.autoPlayNextOnError) {
        val syncTracks: (Tracks) -> Unit = { tracks ->
            val extracted = VideoQualityHelper.extractQualities(tracks)
            availableQualities = extracted
            val active = extracted.firstOrNull { it.isSelected }
            if (active != null) {
                if (active.width > 0) currentVideoWidth = active.width
                if (active.height > 0) currentVideoHeight = active.height
            }
        }
        syncTracks(exoPlayer.currentTracks)
        val initialSize = exoPlayer.videoSize
        if (initialSize.width > 0 && initialSize.height > 0) {
            currentVideoWidth = initialSize.width
            currentVideoHeight = initialSize.height
        }

        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isPlayerReady = playbackState == Player.STATE_READY
                if (playbackState == Player.STATE_READY) {
                    playbackError = null
                    infoBannerOverride = null
                    reconnectCount = 0
                    latestChannelForMetadata?.let { ch ->
                        CarKeys.updateNowPlaying(
                            title = ch.name,
                            group = ch.groupTitle,
                            index = latestIndexForMetadata,
                            total = latestTotalForMetadata,
                            isPlaying = exoPlayer.playWhenReady,
                            isBuffering = false,
                            queueNames = latestNamesForMetadata
                        )
                    }
                } else {
                    CarKeys.updatePlaybackState(
                        isPlaying = exoPlayer.playWhenReady && playbackState != Player.STATE_ENDED,
                        isBuffering = playbackState == Player.STATE_BUFFERING
                    )
                }
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS) {
                    forceBgAudioOnStop = false
                    infoBannerOverride = "En pause — autre audio actif" to currentChannel?.name
                }
                CarKeys.updatePlaybackState(
                    isPlaying = playWhenReady,
                    isBuffering = exoPlayer.playbackState == Player.STATE_BUFFERING
                )
            }

            override fun onTracksChanged(tracks: Tracks) {
                syncTracks(tracks)
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    currentVideoWidth = videoSize.width
                    currentVideoHeight = videoSize.height
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val activeCh = currentChannel
                val httpCode = findHttpStatusCode(error) ?: lastManifestHttpCode
                val isAuthError = httpCode == 401 || httpCode == 403
                val isSnrt = activeCh != null && SnrtChannels.isSnrtStreamUrl(activeCh.streamUrl)

                if (isSnrt && isAuthError && snrtTokenRetryCount < 2 && activeCh != null) {
                    snrtTokenRetryCount++
                    SnrtChannels.logW(
                        "[STEP 3/3] HTTP $httpCode on ${activeCh.name} — invalidating token and retrying ($snrtTokenRetryCount/2)"
                    )
                    SnrtChannels.invalidateToken(activeCh.streamUrl)
                    forceSnrtTokenRefresh = true
                    retryCounter++
                    return
                }

                if (reconnectCount < 3) {
                    reconnectCount++
                    if (isSnrt && isAuthError && activeCh != null) {
                        SnrtChannels.invalidateToken(activeCh.streamUrl)
                        forceSnrtTokenRefresh = true
                        retryCounter++
                    } else {
                        reconnectTrigger++
                    }
                } else if (settings.autoPlayNextOnError && channels.size > 1) {
                    zap(1)
                } else {
                    infoBannerOverride = null
                    playbackError = when {
                        isSnrt && (httpCode == 401 || httpCode == 403) ->
                            "Accès temporairement refusé. Réessayez dans un instant."
                        httpCode != null ->
                            "Chaîne temporairement indisponible ($httpCode)"
                        else ->
                            "Lecture impossible pour le moment."
                    }
                }
            }
        }
        exoPlayer.addListener(listener)

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    childNavigationActive = false
                    forceBgAudioOnStop = false
                    PlayerHolder.setVideoTrackEnabled(true)
                    KeepAliveService.update(
                        context = context,
                        isRecording = KeepAliveService.isRecordingActive,
                        isBgAudio = false
                    )
                    val activity = context as? Activity
                    val inPip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                        (activity?.isInPictureInPictureMode == true)
                    val otherAudioActive = PlayerHolder.isOtherAudioPlaying(context)
                    if (exoPlayer.playbackState != Player.STATE_IDLE &&
                        !PlayerHolder.pausedByUser &&
                        !inPip &&
                        !otherAudioActive
                    ) {
                        PlayerHolder.clearPauseFlags()
                        exoPlayer.playWhenReady = true
                    } else if (PlayerHolder.pausedByAudioFocusLoss || (otherAudioActive && !exoPlayer.playWhenReady)) {
                        infoBannerOverride = "En pause — autre audio actif" to currentChannel?.name
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    captureCurrentFrame(force = true)
                    val activity = context as? Activity
                    val inPip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                        (activity?.isInPictureInPictureMode == true)
                    val shouldKeepBgAudio = (settings.bgAudioEnabled || forceBgAudioOnStop) &&
                        exoPlayer.playWhenReady &&
                        !PlayerHolder.pausedByAudioFocusLoss &&
                        !PlayerHolder.pausedByUser
                    when {
                        inPip && activity?.isFinishing == true -> {
                            PlayerHolder.release(context)
                        }
                        inPip -> {
                            if (PlayerHolder.pausedByAudioFocusLoss || !exoPlayer.playWhenReady) {
                                exoPlayer.pause()
                                PlayerHolder.keepAlive = false
                            }
                        }
                        childNavigationActive -> {
                            exoPlayer.pause()
                        }
                        shouldKeepBgAudio -> {
                            PlayerHolder.keepAlive = true
                            PlayerHolder.setVideoTrackEnabled(false)
                            KeepAliveService.update(
                                context = context,
                                isRecording = KeepAliveService.isRecordingActive,
                                isBgAudio = true
                            )
                        }
                        else -> {
                            PlayerHolder.keepAlive = false
                            forceBgAudioOnStop = false
                            exoPlayer.pause()
                            KeepAliveService.update(
                                context = context,
                                isRecording = KeepAliveService.isRecordingActive,
                                isBgAudio = false
                            )
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            exoPlayer.removeListener(listener)
        }
    }

    // Reset manual quality override when switching to a different channel
    LaunchedEffect(currentChannel?.id) {
        showQualityDialog = false
        availableQualities = emptyList()
        selectedQualityHeight = null
        currentVideoWidth = 0
        currentVideoHeight = 0
        isPlayerReady = false
        VideoQualityHelper.applyQuality(exoPlayer, null)
    }

    LaunchedEffect(currentChannel?.id, isPlayerReady, currentVideoWidth, currentVideoHeight) {
        if (!isPlayerReady || playbackError != null || currentVideoWidth <= 0 || currentVideoHeight <= 0) {
            return@LaunchedEffect
        }
        val intervalsMs = longArrayOf(1_200L, 2_500L, 6_000L)
        for (waitMs in intervalsMs) {
            delay(waitMs)
            if (exoPlayer.playWhenReady && playbackError == null) {
                captureCurrentFrame(force = true)
            }
        }
        while (true) {
            delay(12_000L)
            if (exoPlayer.playWhenReady && playbackError == null) {
                captureCurrentFrame(force = false)
            }
        }
    }

    LaunchedEffect(currentChannel?.id, retryCounter, settings.customUserAgent) {
        val ch = currentChannel ?: return@LaunchedEffect
        playbackError = null
        infoBannerOverride = null
        reconnectCount = 0
        lastManifestHttpCode = null
        if (!showOverlay) {
            showZapHud = true
            zapHudTick++
        }
        onMarkWatched(ch.id)

        if (SnrtChannels.isSnrtStreamUrl(ch.streamUrl)) {
            isResolvingSnrtToken = true
            val shouldForce = forceSnrtTokenRefresh
            forceSnrtTokenRefresh = false
            val snrtChannel = SnrtChannels.findChannelForEntity(ch)
            val resolvedResult = SnrtChannels.resolveStreamUrl(snrtChannel, forceRefresh = shouldForce)
            isResolvingSnrtToken = false

            val resolved = resolvedResult.getOrElse { err ->
                SnrtChannels.logE("Impossible de résoudre le flux SNRT ${ch.name}: ${err.message}")
                playbackError = err.message ?: "Impossible d'obtenir le jeton d'accès SNRT."
                return@LaunchedEffect
            }

            val factory = PlayerHolder.createSnrtMediaSourceFactory(
                tokenQueryString = SnrtChannels.extractTokenQueryString(resolved.url),
                onManifestHttpStatus = { _, code ->
                    lastManifestHttpCode = code
                }
            )
            val mediaSource = factory.createMediaSource(MediaItem.fromUri(resolved.url))
            exoPlayer.setMediaSource(mediaSource)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        } else {
            isResolvingSnrtToken = false
            val factory = PlayerHolder.createMediaSourceFactory(
                userAgent = ch.userAgent ?: settings.customUserAgent,
                referrer = ch.referrer
            )
            val mediaSource = factory.createMediaSource(MediaItem.fromUri(ch.streamUrl))
            exoPlayer.setMediaSource(mediaSource)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    // Auto-hide non-interactive top zap HUD after 3 seconds
    LaunchedEffect(showZapHud, zapHudTick, showOverlay) {
        if (showZapHud && !showOverlay) {
            delay(3000L)
            showZapHud = false
        }
    }

    // Clear transient info HUD after 4 seconds
    LaunchedEffect(infoBannerOverride) {
        if (infoBannerOverride != null) {
            delay(4000L)
            infoBannerOverride = null
        }
    }

    // Place focus on the first bottom button ONLY when the overlay opens (never on D-pad ticks!)
    LaunchedEffect(showOverlay, showChannelPicker, showQualityDialog) {
        if (showQualityDialog) {
            wasQualityDialogOpen = true
        } else if (wasQualityDialogOpen) {
            wasQualityDialogOpen = false
            if (showOverlay && !showChannelPicker) {
                delay(40L)
                runCatching { qualityFocusRequester.requestFocus() }
            }
        } else if (showOverlay && !showChannelPicker) {
            delay(40L)
            runCatching { qualityFocusRequester.requestFocus() }
        } else if (!showOverlay && !showChannelPicker) {
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    // Auto-hide overlay after configured timeout (reset timer on interaction without moving focus)
    LaunchedEffect(
        activeChannelId,
        showOverlay,
        showChannelPicker,
        showQualityDialog,
        overlayInteractionTick,
        settings.overlayTimeoutSeconds
    ) {
        if (showOverlay && !showChannelPicker && !showQualityDialog) {
            delay(settings.overlayTimeoutSeconds * 1000L)
            showOverlay = false
        }
    }

    LaunchedEffect(Unit) {
        runCatching { rootFocusRequester.requestFocus() }
    }

    val resizeMode = when (settings.aspectMode) {
        AspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        AspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        AspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .focusable(enabled = !showOverlay && !showChannelPicker && !showQualityDialog)
            .pointerInput(Unit) {
                detectTapGestures {
                    if (!showChannelPicker && !showQualityDialog) {
                        showOverlay = !showOverlay
                    }
                }
            }
    ) {
        AndroidView(
            factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(R.layout.view_exo_texture_player, null, false) as PlayerView).apply {
                    player = exoPlayer
                    this.resizeMode = resizeMode
                    setKeepContentOnPlayerReset(true)
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    useController = false
                    isFocusable = false
                    isFocusableInTouchMode = false
                    descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    keepScreenOn = settings.keepScreenOn
                }.also { playerViewRef = it }
            },
            update = { view ->
                playerViewRef = view
                if (view.player !== exoPlayer) view.player = exoPlayer
                view.resizeMode = resizeMode
                view.keepScreenOn = settings.keepScreenOn
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("exo_player_view")
        )

        // Top Channel Info Overlay
        AnimatedVisibility(
            visible = !isInPipMode && (showOverlay || showZapHud || infoBannerOverride != null) && currentChannel != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            val primaryTitle = infoBannerOverride?.first
                ?: currentChannel?.let { "${currentIndex + 1}. ${it.name}" }.orEmpty()
            val subTitle = infoBannerOverride?.second
                ?: currentChannel?.groupTitle.orEmpty()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TopHudScrim)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    IconButton(
                        onClick = { exitPlayer() },
                        modifier = Modifier
                            .size(48.dp)
                            .focusRequester(topBackFocusRequester)
                            .focusProperties {
                                down = qualityFocusRequester
                            }
                            .testTag("player_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = primaryTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("player_channel_title")
                        )
                        Text(
                            text = subTitle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color(0xFFCCCCCC),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (channels.size > 1) {
                        IconButton(
                            onClick = { zap(-1) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("prev_channel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = stringResource(R.string.prev_channel),
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = { zap(1) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("next_channel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.next_channel),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Small floating feedback toast pill (e.g., favorite added/removed, recording status)
        AnimatedVisibility(
            visible = !isInPipMode && toastText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 112.dp, start = 24.dp, end = 24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xDD1A1D24),
                border = BorderStroke(1.dp, Color(0x55FFFFFF)),
                modifier = Modifier.testTag("player_feedback_toast")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = toastText.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
            }
        }

        // Bottom 3 Android Auto-style frameless buttons:
        // Qualité (écrou) | Favoris | Liste
        AnimatedVisibility(
            visible = !isInPipMode && showOverlay && currentChannel != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BottomHudScrim)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.focusGroup()
                ) {
                    val ch = currentChannel ?: return@Row
                    val selectedQh = selectedQualityHeight
                    val qualityLabel = when {
                        selectedQh != null ->
                            VideoQualityHelper.formatShortBadge(selectedQh)
                        currentVideoHeight > 0 ->
                            VideoQualityHelper.formatShortBadge(currentVideoHeight)
                        else -> stringResource(R.string.player_quality_button)
                    }

                    // 1. Écrou = Qualité de la chaîne (remplace Enregistrer)
                    TransparentColoredButton(
                        icon = Icons.Rounded.Settings,
                        label = qualityLabel,
                        remoteColor = BroadcastBlue,
                        testTag = "overlay_quality_button",
                        modifier = Modifier
                            .focusRequester(qualityFocusRequester)
                            .focusProperties {
                                left = listFocusRequester
                                right = favFocusRequester
                                up = topBackFocusRequester
                                down = qualityFocusRequester
                            },
                        onClick = {
                            showQualityDialog = true
                            overlayInteractionTick++
                        }
                    )

                    // 2. Jaune = Favoris
                    TransparentColoredButton(
                        icon = if (isCurrentFavorite) Icons.Rounded.Star else AppIcons.StarOutline,
                        label = if (isCurrentFavorite) "Retirer" else stringResource(R.string.nav_favorites),
                        remoteColor = RemoteYellow,
                        testTag = "overlay_fav_button",
                        modifier = Modifier
                            .focusRequester(favFocusRequester)
                            .focusProperties {
                                left = qualityFocusRequester
                                right = listFocusRequester
                                up = topBackFocusRequester
                                down = favFocusRequester
                            },
                        onClick = {
                            onToggleFavorite(ch)
                            overlayInteractionTick++
                        }
                    )

                    // 3. Bleu = Liste
                    TransparentColoredButton(
                        icon = Icons.AutoMirrored.Rounded.List,
                        label = stringResource(R.string.overlay_list),
                        remoteColor = RemoteBlue,
                        testTag = "overlay_list_button",
                        modifier = Modifier
                            .focusRequester(listFocusRequester)
                            .focusProperties {
                                left = favFocusRequester
                                right = qualityFocusRequester
                                up = topBackFocusRequester
                                down = listFocusRequester
                            },
                        onClick = {
                            showOverlay = false
                            showChannelPicker = true
                        }
                    )
                }
            }
        }

        // Loading circle only (no message) while resolving SNRT stream token
        if (isResolvingSnrtToken && playbackError == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("player_snrt_loading"),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = BroadcastBlue,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        // Playback error overlay (Android Auto floating card)
        if (playbackError != null) {
            val palette = LocalAppColors.current
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x88000000)),
                contentAlignment = Alignment.Center
            ) {
                CarAutoFloatingPanel(
                    title = "Erreur de lecture",
                    subtitle = currentChannel?.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 460.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = playbackError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                    CarAutoHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        if (channels.size > 1) {
                            FilledTonalButton(
                                onClick = { zap(1) },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("player_error_next_button")
                            ) {
                                Text(stringResource(R.string.next_channel))
                            }
                        }
                        Button(
                            onClick = {
                                reconnectCount = 0
                                snrtTokenRetryCount = 0
                                currentChannel?.let {
                                    if (SnrtChannels.isSnrtStreamUrl(it.streamUrl)) {
                                        SnrtChannels.invalidateToken(it.streamUrl)
                                        forceSnrtTokenRefresh = true
                                    }
                                }
                                retryCounter++
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BroadcastBlue,
                                contentColor = palette.onPrimaryAction
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("player_retry_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_retry), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (showQualityDialog) {
        PlayerQualityDialog(
            qualities = availableQualities,
            selectedQualityHeight = selectedQualityHeight,
            currentVideoWidth = currentVideoWidth,
            currentVideoHeight = currentVideoHeight,
            onSelectQuality = { option ->
                VideoQualityHelper.applyQuality(exoPlayer, option)
                selectedQualityHeight = option?.height
                showQualityDialog = false
                overlayInteractionTick++
                toastText = if (option != null) {
                    "Qualité : ${option.label}"
                } else {
                    "Qualité : Auto"
                }
            },
            onDismiss = {
                showQualityDialog = false
                overlayInteractionTick++
            }
        )
    }

    if (showChannelPicker) {
        LeanbackPlayerChannelGridOverlay(
            channels = channels,
            favoriteChannelIds = favoriteChannelIds,
            currentChannelId = activeChannelId,
            showLogos = settings.showLogos,
            onToggleFavorite = onToggleFavorite,
            onSelectChannel = { realIdx ->
                goToIndex(realIdx)
                showChannelPicker = false
            },
            onDismiss = { showChannelPicker = false }
        )
    }
}

@Composable
private fun LeanbackPlayerChannelGridOverlay(
    channels: List<ChannelEntity>,
    favoriteChannelIds: Set<Long>,
    currentChannelId: Long,
    showLogos: Boolean,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onSelectChannel: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppColors.current
    var pickerQuery by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf<String?>(null) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var filteredChannels by remember { mutableStateOf<List<IndexedValue<ChannelEntity>>>(emptyList()) }
    var hasFocusedInitialTile by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val firstTileFocus = remember { FocusRequester() }
    val firstChipFocus = remember { FocusRequester() }
    val topSearchFocus = remember { FocusRequester() }

    val availableGroups = remember(channels) {
        channels.asSequence()
            .map { it.groupTitle }
            .distinct()
            .sortedBy { it.lowercase() }
            .take(30)
            .toList()
    }

    LaunchedEffect(channels, pickerQuery, selectedGroup) {
        if (pickerQuery.isNotBlank()) delay(100L)
        filteredChannels = withContext(Dispatchers.Default) {
            val q = pickerQuery.trim()
            channels.asSequence()
                .withIndex()
                .filter { (_, ch) ->
                    val groupOk = when (selectedGroup) {
                        null -> true
                        "__FAV__" -> favoriteChannelIds.contains(ch.id)
                        else -> ch.groupTitle == selectedGroup
                    }
                    val queryOk = q.isEmpty() ||
                        ch.name.contains(q, ignoreCase = true) ||
                        ch.groupTitle.contains(q, ignoreCase = true)
                    groupOk && queryOk
                }
                .take(240)
                .toList()
        }
    }

    LaunchedEffect(filteredChannels) {
        if (!hasFocusedInitialTile && filteredChannels.isNotEmpty()) {
            hasFocusedInitialTile = true
            val activePos = filteredChannels.indexOfFirst { it.value.id == currentChannelId }
            if (activePos >= 0) {
                listState.scrollToItem(activePos)
            }
            delay(50L)
            runCatching { firstTileFocus.requestFocus() }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("player_leanback_grid_overlay")
    ) {
        val isWide = maxWidth >= 640.dp
        val panelModifier = if (isWide) {
            Modifier
                .fillMaxWidth(0.46f)
                .widthIn(min = 320.dp, max = 440.dp)
                .fillMaxHeight()
        } else {
            Modifier
                .fillMaxWidth()
                .padding(end = 60.dp)
                .fillMaxHeight()
        }

        // Left floating Android Auto card (Waze "Around you" pattern over live video)
        CarAutoFloatingPanel(
            title = "Chaînes (${filteredChannels.size})",
            subtitle = when {
                pickerQuery.isNotBlank() -> "Recherche : « $pickerQuery »"
                selectedGroup == "__FAV__" -> "Favoris"
                selectedGroup != null -> selectedGroup
                else -> "En direct"
            },
            onBack = onDismiss,
            onClose = onDismiss,
            modifier = panelModifier
                .align(Alignment.CenterStart)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (pickerQuery.isNotBlank()) {
                    Surface(
                        onClick = { pickerQuery = "" },
                        shape = RoundedCornerShape(999.dp),
                        color = palette.broadcastBlue.copy(alpha = if (palette.isDark) 0.24f else 0.14f),
                        border = BorderStroke(1.dp, palette.broadcastBlue),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Effacer",
                                tint = palette.broadcastBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = pickerQuery,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
                FilterChip(
                    selected = selectedGroup == null,
                    onClick = { selectedGroup = null },
                    label = { Text("Toutes") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.broadcastBlue.copy(alpha = if (palette.isDark) 0.28f else 0.16f),
                        selectedLabelColor = palette.broadcastBlue
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .focusRequester(firstChipFocus)
                        .focusProperties {
                            right = topSearchFocus
                            if (filteredChannels.isNotEmpty()) down = firstTileFocus
                        }
                )
                FilterChip(
                    selected = selectedGroup == "__FAV__",
                    onClick = { selectedGroup = "__FAV__" },
                    label = { Text("Favoris") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FavoriteGold.copy(alpha = 0.22f),
                        selectedLabelColor = FavoriteGold
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .focusProperties {
                            if (filteredChannels.isNotEmpty()) down = firstTileFocus
                        }
                )
                availableGroups.forEach { grp ->
                    FilterChip(
                        selected = selectedGroup == grp,
                        onClick = { selectedGroup = grp },
                        label = { Text(grp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.broadcastBlue.copy(alpha = if (palette.isDark) 0.28f else 0.16f),
                            selectedLabelColor = palette.broadcastBlue
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .focusProperties {
                                if (filteredChannels.isNotEmpty()) down = firstTileFocus
                            }
                    )
                }
            }

            if (filteredChannels.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Aucune chaîne trouvée.",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textSecondary
                    )
                }
            } else {
                val hasPlayingInList = remember(filteredChannels, currentChannelId) {
                    filteredChannels.any { it.value.id == currentChannelId }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = 10.dp)
                            .focusGroup()
                    ) {
                        itemsIndexed(filteredChannels, key = { _, item -> item.value.id }) { pos, item ->
                            val realIdx = item.index
                            val ch = item.value
                            val isPlaying = ch.id == currentChannelId
                            val isFav = favoriteChannelIds.contains(ch.id)
                            val isAnchorTile = isPlaying || (pos == 0 && !hasPlayingInList)

                            CarAutoChannelRow(
                                number = realIdx + 1,
                                name = ch.name,
                                group = ch.groupTitle,
                                isPlaying = isPlaying,
                                showDivider = pos < filteredChannels.lastIndex,
                                modifier = Modifier
                                    .then(if (isAnchorTile) Modifier.focusRequester(firstTileFocus) else Modifier)
                                    .focusProperties {
                                        if (pos == 0) up = firstChipFocus
                                        right = topSearchFocus
                                    },
                                onClick = { onSelectChannel(realIdx) },
                                trailingContent = {
                                    IconButton(
                                        onClick = { onToggleFavorite(ch) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = if (isFav) "Retirer des favoris" else "Ajouter aux favoris",
                                            tint = if (isFav) FavoriteGold else palette.textSecondary.copy(alpha = 0.45f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            )
                        }
                    }

                    CarAutoListScrollbar(
                        listState = listState,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 4.dp)
                    )
                }
            }
        }

        // Floating circular quick action button on the far right (Android Auto standard)
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 4.dp, bottom = 8.dp)
        ) {
            CarAutoFloatingCircleButton(
                icon = Icons.Rounded.Search,
                contentDescription = "Rechercher une chaîne",
                testTag = "player_grid_search_trigger",
                onClick = { showSearchDialog = true },
                modifier = Modifier.focusRequester(topSearchFocus)
            )
            if (pickerQuery.isNotBlank()) {
                CarAutoFloatingCircleButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Effacer la recherche",
                    tint = palette.broadcastBlue,
                    onClick = { pickerQuery = "" }
                )
            }
        }
    }

    if (showSearchDialog) {
        val searchFieldFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            delay(50L)
            runCatching { searchFieldFocus.requestFocus() }
        }
        Dialog(
            onDismissRequest = { showSearchDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x66000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { showSearchDialog = false }
                    )
                    .padding(horizontal = 24.dp, vertical = 18.dp)
            ) {
                CarAutoFloatingPanel(
                    title = "Rechercher une chaîne",
                    subtitle = "${filteredChannels.size} résultat(s)",
                    onBack = { showSearchDialog = false },
                    onClose = { showSearchDialog = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        OutlinedTextField(
                            value = pickerQuery,
                            onValueChange = { pickerQuery = it },
                            placeholder = { Text(stringResource(R.string.search_channel_hint)) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (pickerQuery.isNotEmpty()) {
                                    IconButton(onClick = { pickerQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Effacer")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { showSearchDialog = false }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFieldFocus)
                        )
                    }
                    CarAutoHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (pickerQuery.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    pickerQuery = ""
                                    showSearchDialog = false
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Réinitialiser", color = palette.textSecondary)
                            }
                        }
                        Button(
                            onClick = { showSearchDialog = false },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Afficher (${filteredChannels.size})", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransparentColoredButton(
    icon: ImageVector,
    label: String,
    remoteColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.07f else 1f,
        animationSpec = tween(durationMillis = 100),
        label = "remoteBtnScale"
    )
    val circleBg = if (isFocused) Color.White else Color(0xEC2B3036)
    val iconTint = if (isFocused) Color(0xFF1F2429) else remoteColor

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = circleBg,
            shadowElevation = 6.dp,
            border = BorderStroke(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) remoteColor else Color.White.copy(alpha = 0.22f)
            ),
            modifier = Modifier
                .size(54.dp)
                .onFocusChanged { isFocused = it.isFocused }
                .testTag(testTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(shadow = LabelTextShadow),
            color = if (isFocused) Color.White else Color.White.copy(alpha = 0.92f),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
fun RecordingPlayerScreen(
    title: String,
    filePath: String,
    settings: AppSettings,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val exoPlayer = remember {
        val loadControl = DefaultLoadControl.Builder()
            .setAllocator(DefaultAllocator(true, C.DEFAULT_BUFFER_SEGMENT_SIZE))
            .setBufferDurationsMs(1500, 6000, 600, 1200)
            .setTargetBufferBytes(6 * 1024 * 1024)
            .setPrioritizeTimeOverSizeThresholds(false)
            .setBackBuffer(0, false)
            .build()
        ExoPlayer.Builder(context)
            .setRenderersFactory(PlayerHolder.createRenderersFactory(context))
            .setLoadControl(loadControl)
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(android.net.Uri.fromFile(File(filePath))))
                prepare()
                playWhenReady = true
            }
    }

    DisposableEffect(Unit) {
        onDispose { exoPlayer.release() }
    }

    val resizeMode = when (settings.aspectMode) {
        AspectMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        AspectMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        AspectMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    this.resizeMode = resizeMode
                    useController = true
                    keepScreenOn = settings.keepScreenOn
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xAA000000),
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
