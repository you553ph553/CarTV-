package com.kododake.aabrowser

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.R
import com.example.ui.theme.AABrowserTheme
import com.kododake.aabrowser.bookmarks.BookmarkUrlFormatter
import com.kododake.aabrowser.car.CarCommand
import com.kododake.aabrowser.car.CarCommandTarget
import com.kododake.aabrowser.car.CarKeys
import com.kododake.aabrowser.data.BrowserPreferences
import com.kododake.aabrowser.data.SavedBookmark
import com.kododake.aabrowser.data.SiteIconCache
import com.kododake.aabrowser.data.StartPageShortcut
import com.kododake.aabrowser.model.AppThemeMode
import com.kododake.aabrowser.model.UserAgentProfile
import com.kododake.aabrowser.ui.QRUtils
import com.kododake.aabrowser.web.BrowserCallbacks
import com.kododake.aabrowser.web.SpeechRecognitionBridge
import com.kododake.aabrowser.web.SslErrorHandlerHelper
import com.kododake.aabrowser.web.configureWebView
import com.kododake.aabrowser.web.releaseCompletely
import com.kododake.aabrowser.web.updateDesktopMode
import com.kododake.aabrowser.web.updateDrmL3Enforcer
import com.kododake.aabrowser.web.updateUserAgentProfile
import kotlin.math.roundToInt

private data class BrowserTabState(
    val id: Long,
    val url: String = "",
    val title: String = "Nouvel onglet"
)

private data class CleartextPrompt(
    val uri: Uri,
    val allowOnce: () -> Unit,
    val allowHost: () -> Unit,
    val cancel: () -> Unit
)

class MainActivity : AppCompatActivity(), CarCommandTarget {

    private var activeWebView: WebView? = null
    private var incomingUrl by mutableStateOf<String?>(null)
    private var fullscreenExitAction: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        incomingUrl = extractIncomingUrl(intent)

        setContent {
            var themeMode by remember { mutableStateOf(BrowserPreferences.getThemeMode(this)) }
            AABrowserTheme(themeMode = themeMode) {
                AABrowserScreen(
                    themeMode = themeMode,
                    onThemeModeChange = { next ->
                        themeMode = next
                        BrowserPreferences.setThemeMode(this, next)
                    },
                    incomingUrl = incomingUrl,
                    onIncomingUrlConsumed = { incomingUrl = null },
                    onWebViewReady = { activeWebView = it },
                    onFullscreenExitChanged = { fullscreenExitAction = it },
                    onSwitchToIptv = {
                        startActivity(Intent(this, com.example.MainActivity::class.java))
                    },
                    onExitBrowser = { finish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingUrl = extractIncomingUrl(intent)
    }

    private fun extractIncomingUrl(intent: Intent?): String? {
        val data = intent?.data ?: return null
        val scheme = data.scheme?.lowercase() ?: return null
        return if (scheme == "http" || scheme == "https") data.toString() else null
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        CarKeys.onKey(event) || super.dispatchKeyEvent(event)

    override fun onCarCommand(command: CarCommand): Boolean {
        val wv = activeWebView
        return when (command) {
            CarCommand.BACK -> {
                when {
                    fullscreenExitAction != null -> {
                        fullscreenExitAction?.invoke()
                        true
                    }
                    wv != null && wv.canGoBack() -> {
                        wv.goBack()
                        true
                    }
                    else -> {
                        finish()
                        true
                    }
                }
            }
            else -> false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AABrowserScreen(
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    incomingUrl: String?,
    onIncomingUrlConsumed: () -> Unit,
    onWebViewReady: (WebView?) -> Unit,
    onFullscreenExitChanged: ((() -> Unit)?) -> Unit,
    onSwitchToIptv: () -> Unit,
    onExitBrowser: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val colorScheme = MaterialTheme.colorScheme

    val tabs = remember {
        val saved = BrowserPreferences.getOpenTabs(context)
        val initial = if (saved.isNotEmpty()) {
            saved.mapIndexed { idx, url ->
                BrowserTabState(
                    id = idx.toLong() + 1L,
                    url = url,
                    title = BookmarkUrlFormatter.displayTitleForUrl(url)
                )
            }
        } else {
            val home = BrowserPreferences.getHomePage(context)
            listOf(
                BrowserTabState(
                    id = 1L,
                    url = home,
                    title = if (home.isBlank()) "Accueil" else BookmarkUrlFormatter.displayTitleForUrl(home)
                )
            )
        }
        mutableStateListOf<BrowserTabState>().apply { addAll(initial) }
    }
    var nextTabId by remember { mutableIntStateOf(tabs.size + 1) }
    var activeTabId by remember { mutableStateOf(tabs.first().id) }
    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()

    var addressText by remember(activeTabId) { mutableStateOf(activeTab.url) }
    var pageProgress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }

    var bookmarks by remember { mutableStateOf(BrowserPreferences.getBookmarks(context)) }
    val shortcuts = remember { BrowserPreferences.getStartPageShortcuts(context) }
    var desktopMode by remember { mutableStateOf(BrowserPreferences.isDesktopMode(context)) }
    var drmL3Enabled by remember { mutableStateOf(BrowserPreferences.isDrmL3EnforcerEnabled(context)) }
    var scalePercent by remember { mutableIntStateOf(BrowserPreferences.getGlobalScalePercent(context)) }
    var uaProfile by remember { mutableStateOf(BrowserPreferences.getUserAgentProfile(context)) }
    var homePage by remember { mutableStateOf(BrowserPreferences.getHomePage(context)) }

    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showTabsSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var cleartextPrompt by remember { mutableStateOf<CleartextPrompt?>(null) }
    var fullscreenView by remember { mutableStateOf<View?>(null) }
    var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    var pendingAudioPermissionRequest by remember { mutableStateOf<PermissionRequest?>(null) }
    var pendingGeoOrigin by remember { mutableStateOf<String?>(null) }
    var pendingGeoCallback by remember { mutableStateOf<GeolocationPermissions.Callback?>(null) }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var speechBridgeRef by remember { mutableStateOf<SpeechRecognitionBridge?>(null) }

    fun persistTabs() {
        BrowserPreferences.setOpenTabs(context, tabs.map { it.url }.filter { it.isNotBlank() })
    }

    fun updateActiveTab(url: String? = null, title: String? = null) {
        val idx = tabs.indexOfFirst { it.id == activeTabId }
        if (idx >= 0) {
            val old = tabs[idx]
            val newUrl = url ?: old.url
            val newTitle = when {
                !title.isNullOrBlank() -> title
                url != null && url.isNotBlank() -> BookmarkUrlFormatter.displayTitleForUrl(url)
                url != null -> "Accueil"
                else -> old.title
            }
            tabs[idx] = old.copy(url = newUrl, title = newTitle)
            if (url != null) {
                BrowserPreferences.setLastUrl(context, url)
                persistTabs()
            }
        }
    }

    fun navigateTo(rawInput: String) {
        val normalized = BrowserPreferences.normalizeUrl(rawInput)
        if (normalized.isBlank()) return
        focusManager.clearFocus()
        addressText = normalized
        updateActiveTab(url = normalized)
        webViewRef?.loadUrl(normalized)
    }

    fun exitFullscreen() {
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
        fullscreenView = null
        onFullscreenExitChanged(null)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val req = pendingAudioPermissionRequest
        pendingAudioPermissionRequest = null
        if (req != null) {
            if (granted) req.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
            else req.deny()
        } else {
            speechBridgeRef?.onPermissionResult(granted)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.any { it }
        pendingGeoCallback?.invoke(pendingGeoOrigin, granted, false)
        pendingGeoOrigin = null
        pendingGeoCallback = null
    }

    LaunchedEffect(incomingUrl) {
        if (!incomingUrl.isNullOrBlank()) {
            navigateTo(incomingUrl)
            onIncomingUrlConsumed()
        }
    }

    LaunchedEffect(showQrDialog, activeTab.url) {
        if (showQrDialog && activeTab.url.isNotBlank()) {
            qrBitmap = QRUtils.generateQrCodeAsync(activeTab.url, 512)
        }
    }

    BackHandler {
        when {
            fullscreenView != null -> exitFullscreen()
            showSettingsSheet -> showSettingsSheet = false
            showBookmarksSheet -> showBookmarksSheet = false
            showTabsSheet -> showTabsSheet = false
            showQrDialog -> showQrDialog = false
            webViewRef?.canGoBack() == true -> webViewRef?.goBack()
            activeTab.url.isNotBlank() -> {
                addressText = ""
                updateActiveTab(url = "", title = "Accueil")
            }
            else -> onExitBrowser()
        }
    }

    val currentIsBookmarked = remember(activeTab.url, bookmarks) {
        bookmarks.any { it.url.equals(activeTab.url, ignoreCase = true) }
    }
    val isHttps = activeTab.url.startsWith("https://", ignoreCase = true)
    val isShowingStartPage = activeTab.url.isBlank()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .safeDrawingPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Expressive Material You Floating Pill Omnibox Shelf
            Surface(
                color = colorScheme.surfaceContainer,
                tonalElevation = 2.dp
            ) {
                Column {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val isCompactBar = maxWidth < 640.dp

                        val omniboxField: @Composable (Modifier) -> Unit = { pillModifier ->
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.surfaceContainerHighest,
                                modifier = pillModifier.height(48.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = when {
                                            activeTab.url.isBlank() -> Icons.Rounded.Search
                                            isHttps -> Icons.Rounded.Lock
                                            else -> Icons.Rounded.Warning
                                        },
                                        contentDescription = if (activeTab.url.isBlank()) {
                                            stringResource(R.string.menu_address_label)
                                        } else stringResource(
                                            if (isHttps) R.string.secure_connection else R.string.insecure_connection
                                        ),
                                        tint = when {
                                            activeTab.url.isBlank() -> colorScheme.onSurfaceVariant
                                            isHttps -> colorScheme.primary
                                            else -> colorScheme.error
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    BasicTextField(
                                        value = addressText,
                                        onValueChange = { addressText = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = colorScheme.onSurface,
                                            fontSize = 14.sp
                                        ),
                                        cursorBrush = SolidColor(colorScheme.primary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                        keyboardActions = KeyboardActions(onGo = { navigateTo(addressText) }),
                                        decorationBox = { inner ->
                                            if (addressText.isEmpty()) {
                                                Text(
                                                    text = stringResource(R.string.menu_address_label),
                                                    color = colorScheme.onSurfaceVariant,
                                                    fontSize = 14.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            inner()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("browser_address_input")
                                    )
                                    if (addressText.isNotEmpty()) {
                                        IconButton(
                                            onClick = { addressText = "" },
                                            modifier = Modifier.testTag("browser_clear_address")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = stringResource(R.string.menu_clear_address),
                                                tint = colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val backButton: @Composable () -> Unit = {
                            IconButton(
                                onClick = {
                                    if (webViewRef?.canGoBack() == true) webViewRef?.goBack()
                                    else if (activeTab.url.isNotBlank()) {
                                        addressText = ""
                                        updateActiveTab(url = "", title = "Accueil")
                                    } else onExitBrowser()
                                },
                                modifier = Modifier.testTag("browser_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.menu_back),
                                    tint = colorScheme.onSurface
                                )
                            }
                        }

                        val forwardButton: @Composable () -> Unit = {
                            IconButton(
                                onClick = { webViewRef?.goForward() },
                                enabled = canGoForward,
                                modifier = Modifier.testTag("browser_forward_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Suivant",
                                    tint = if (canGoForward) colorScheme.onSurface
                                    else colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                )
                            }
                        }

                        val homeButton: @Composable () -> Unit = {
                            IconButton(
                                onClick = {
                                    addressText = homePage
                                    updateActiveTab(
                                        url = homePage,
                                        title = if (homePage.isBlank()) "Accueil" else BookmarkUrlFormatter.displayTitleForUrl(homePage)
                                    )
                                    if (homePage.isNotBlank()) webViewRef?.loadUrl(homePage)
                                },
                                modifier = Modifier.testTag("browser_home_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Home,
                                    contentDescription = stringResource(R.string.nav_home),
                                    tint = colorScheme.onSurface
                                )
                            }
                        }

                        val pageActions: @Composable () -> Unit = {
                            if (!isShowingStartPage) {
                                IconButton(
                                    onClick = { webViewRef?.reload() },
                                    modifier = Modifier.testTag("browser_refresh_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = stringResource(R.string.action_refresh),
                                        tint = colorScheme.onSurface
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val url = activeTab.url
                                        if (currentIsBookmarked) {
                                            BrowserPreferences.removeBookmark(context, url)
                                            Toast.makeText(context, R.string.bookmark_removed, Toast.LENGTH_SHORT).show()
                                        } else {
                                            BrowserPreferences.addBookmark(context, url, activeTab.title)
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.bookmark_added, BookmarkUrlFormatter.displayTitleForUrl(url)),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        bookmarks = BrowserPreferences.getBookmarks(context)
                                    },
                                    modifier = Modifier.testTag("browser_bookmark_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (currentIsBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = stringResource(R.string.nav_favorites),
                                        tint = if (currentIsBookmarked) colorScheme.primary else colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        val tabsButton: @Composable () -> Unit = {
                            FilledTonalIconButton(
                                onClick = { showTabsSheet = true },
                                modifier = Modifier.testTag("browser_tabs_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tab,
                                    contentDescription = "Onglets (${tabs.size})"
                                )
                            }
                        }

                        val bookmarksButton: @Composable () -> Unit = {
                            IconButton(
                                onClick = { showBookmarksSheet = true },
                                modifier = Modifier.testTag("browser_bookmarks_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmark,
                                    contentDescription = stringResource(R.string.nav_favorites),
                                    tint = colorScheme.onSurface
                                )
                            }
                        }

                        val settingsButton: @Composable () -> Unit = {
                            IconButton(
                                onClick = { showSettingsSheet = true },
                                modifier = Modifier.testTag("browser_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = stringResource(R.string.nav_settings),
                                    tint = colorScheme.onSurface
                                )
                            }
                        }

                        val iptvButton: @Composable () -> Unit = {
                            FilledTonalIconButton(
                                onClick = onSwitchToIptv,
                                modifier = Modifier.testTag("browser_switch_iptv_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LiveTv,
                                    contentDescription = stringResource(R.string.chooser_iptv),
                                    tint = colorScheme.primary
                                )
                            }
                        }

                        if (isCompactBar) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    backButton()
                                    omniboxField(Modifier.weight(1f))
                                    iptvButton()
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    forwardButton()
                                    homeButton()
                                    pageActions()
                                    tabsButton()
                                    bookmarksButton()
                                    settingsButton()
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                backButton()
                                forwardButton()
                                homeButton()
                                omniboxField(
                                    Modifier
                                        .weight(1f)
                                        .padding(horizontal = 4.dp)
                                )
                                pageActions()
                                tabsButton()
                                bookmarksButton()
                                settingsButton()
                                iptvButton()
                            }
                        }
                    }

                    if (pageProgress in 1..99) {
                        LinearProgressIndicator(
                            progress = { pageProgress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(4.dp),
                            color = colorScheme.primary,
                            trackColor = colorScheme.primaryContainer.copy(alpha = 0.4f),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }

            // Content area: Start Page or WebView
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            val callbacks = BrowserCallbacks(
                                onUrlChange = { url ->
                                    if (!url.startsWith("file:///android_asset/error.html")) {
                                        addressText = url
                                        updateActiveTab(url = url)
                                    }
                                    canGoBack = this.canGoBack()
                                    canGoForward = this.canGoForward()
                                },
                                onTitleChange = { title ->
                                    if (!title.isNullOrBlank()) updateActiveTab(title = title)
                                },
                                onFaviconReceived = { pageUrl, icon ->
                                    SiteIconCache.cacheIcon(ctx, pageUrl, icon)
                                },
                                onProgressChange = { progress ->
                                    pageProgress = progress
                                    canGoBack = this.canGoBack()
                                    canGoForward = this.canGoForward()
                                },
                                onShowDownloadPrompt = { uri ->
                                    runCatching {
                                        ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                                    }.onFailure {
                                        Toast.makeText(ctx, R.string.error_open_external, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onCleartextNavigationRequested = { uri, allowOnce, allowHost, cancel ->
                                    cleartextPrompt = CleartextPrompt(uri, allowOnce, allowHost, cancel)
                                },
                                onEnterFullscreen = { view, callback ->
                                    fullscreenView = view
                                    fullscreenCallback = callback
                                    onFullscreenExitChanged { exitFullscreen() }
                                },
                                onExitFullscreen = { exitFullscreen() },
                                onPermissionRequest = { req ->
                                    val granted = ContextCompat.checkSelfPermission(
                                        ctx,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        req.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
                                    } else {
                                        pendingAudioPermissionRequest = req
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                onGeolocationPermissionRequest = { origin, callback ->
                                    val fineGranted = ContextCompat.checkSelfPermission(
                                        ctx,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    val coarseGranted = ContextCompat.checkSelfPermission(
                                        ctx,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (fineGranted || coarseGranted) {
                                        callback?.invoke(origin, true, false)
                                    } else {
                                        pendingGeoOrigin = origin
                                        pendingGeoCallback = callback
                                        locationPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                }
                            )
                            configureWebView(
                                webView = this,
                                callbacks = callbacks,
                                useDesktopMode = desktopMode,
                                userAgentProfile = uaProfile,
                                enableDrmL3Enforcer = drmL3Enabled
                            )
                            val bridge = SpeechRecognitionBridge(this) {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                            speechBridgeRef = bridge
                            if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                                WebViewCompat.addWebMessageListener(
                                    this,
                                    SpeechRecognitionBridge.BRIDGE_OBJECT_NAME,
                                    setOf("*")
                                ) { _, message, sourceOrigin, isMainFrame, _ ->
                                    bridge.handleWebMessage(message, sourceOrigin, isMainFrame, this.url)
                                }
                            }
                            webViewRef = this
                            onWebViewReady(this)
                            if (activeTab.url.isNotBlank()) {
                                loadUrl(activeTab.url)
                            }
                        }
                    },
                    onRelease = { wv ->
                        speechBridgeRef?.destroy()
                        speechBridgeRef = null
                        onWebViewReady(null)
                        webViewRef = null
                        wv.releaseCompletely()
                    }
                )

                if (isShowingStartPage) {
                    MaterialYouStartPageOverlay(
                        shortcuts = shortcuts,
                        onOpenUrl = { navigateTo(it) },
                        onOpenBookmarks = { showBookmarksSheet = true },
                        onOpenTabs = { showTabsSheet = true },
                        onOpenIptv = onSwitchToIptv
                    )
                }
            }
        }

        // Fullscreen video overlay
        fullscreenView?.let { fsView ->
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        (fsView.parent as? ViewGroup)?.removeView(fsView)
                        addView(
                            fsView,
                            FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                }
            )
        }
    }

    // Cleartext HTTP confirmation dialog
    cleartextPrompt?.let { prompt ->
        AlertDialog(
            onDismissRequest = {
                prompt.cancel()
                cleartextPrompt = null
            },
            title = { Text(stringResource(R.string.cleartext_connection_title)) },
            text = {
                Text(stringResource(R.string.cleartext_connection_message, prompt.uri.host ?: prompt.uri.toString()))
            },
            confirmButton = {
                Button(onClick = {
                    prompt.allowHost()
                    cleartextPrompt = null
                }) { Text(stringResource(R.string.cleartext_allow_host)) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        prompt.cancel()
                        cleartextPrompt = null
                    }) { Text(stringResource(R.string.action_cancel)) }
                    TextButton(onClick = {
                        prompt.allowOnce()
                        cleartextPrompt = null
                    }) { Text(stringResource(R.string.cleartext_allow_once)) }
                }
            }
        )
    }

    // QR Code share dialog
    if (showQrDialog && activeTab.url.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text("Partager par QR Code") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    qrBitmap?.let { bmp ->
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = Color.White,
                            tonalElevation = 2.dp
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "QR code de la page",
                                modifier = Modifier
                                    .size(220.dp)
                                    .padding(12.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = activeTab.url,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            confirmButton = {
                FilledTonalButton(onClick = { showQrDialog = false }) { Text("Fermer") }
            }
        )
    }

    // Expressive Tabs Bottom Sheet
    if (showTabsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTabsSheet = false },
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Onglets (${tabs.size})", style = MaterialTheme.typography.titleLarge)
                    Button(
                        onClick = {
                            val id = nextTabId++.toLong()
                            tabs.add(BrowserTabState(id = id, url = "", title = "Accueil"))
                            activeTabId = id
                            addressText = ""
                            showTabsSheet = false
                        },
                        shape = CircleShape,
                        modifier = Modifier.testTag("browser_new_tab_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Nouveau")
                    }
                }
                Spacer(Modifier.height(14.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(tabs, key = { it.id }) { tab ->
                        val isCurrent = tab.id == activeTabId
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (isCurrent) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
                            border = if (isCurrent) BorderStroke(1.5.dp, colorScheme.primary) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable {
                                    activeTabId = tab.id
                                    addressText = tab.url
                                    if (tab.url.isNotBlank()) webViewRef?.loadUrl(tab.url)
                                    showTabsSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        tab.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isCurrent) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        tab.url.ifBlank { "Page de démarrage" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isCurrent) colorScheme.onPrimaryContainer.copy(alpha = 0.78f) else colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (tabs.size > 1) {
                                    IconButton(onClick = {
                                        val idx = tabs.indexOfFirst { it.id == tab.id }
                                        if (idx >= 0) {
                                            tabs.removeAt(idx)
                                            if (activeTabId == tab.id) {
                                                val fallback = tabs.last()
                                                activeTabId = fallback.id
                                                addressText = fallback.url
                                                if (fallback.url.isNotBlank()) webViewRef?.loadUrl(fallback.url)
                                            }
                                            persistTabs()
                                        }
                                    }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Fermer l'onglet")
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // Expressive Bookmarks Bottom Sheet
    if (showBookmarksSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBookmarksSheet = false },
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = colorScheme.surfaceContainerLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(stringResource(R.string.nav_favorites), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(14.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(bookmarks, key = { it.url }) { bm: SavedBookmark ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable {
                                    navigateTo(bm.url)
                                    showBookmarksSheet = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bookmark,
                                        contentDescription = null,
                                        tint = colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bm.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(bm.url, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = {
                                    BrowserPreferences.removeBookmark(context, bm.url)
                                    bookmarks = BrowserPreferences.getBookmarks(context)
                                }) {
                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_delete))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // Expressive Settings Bottom Sheet (Material You Theme Switcher + Controls)
    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            containerColor = colorScheme.surfaceContainerLow
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("Paramètres AABrowser", style = MaterialTheme.typography.titleLarge)
                }

                // Dynamic Material You Theme Selector
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Palette, contentDescription = null, tint = colorScheme.primary)
                                Spacer(Modifier.width(10.dp))
                                Text("Apparence Material You", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            }
                            Spacer(Modifier.height(12.dp))
                            val options = listOf(
                                AppThemeMode.AUTO to "Système",
                                AppThemeMode.LIGHT to "Clair",
                                AppThemeMode.DARK to "Sombre"
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                options.forEachIndexed { index, (mode, label) ->
                                    SegmentedButton(
                                        selected = themeMode == mode,
                                        onClick = { onThemeModeChange(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                                        icon = {
                                            when (mode) {
                                                AppThemeMode.LIGHT -> Icon(Icons.Rounded.LightMode, null, Modifier.size(16.dp))
                                                AppThemeMode.DARK -> Icon(Icons.Rounded.DarkMode, null, Modifier.size(16.dp))
                                                AppThemeMode.AUTO -> SegmentedButtonDefaults.Icon(active = themeMode == mode)
                                            }
                                        }
                                    ) {
                                        Text(label, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                // Desktop & DRM Toggles
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.DesktopWindows, contentDescription = null, tint = colorScheme.primary)
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text("Mode ordinateur", style = MaterialTheme.typography.titleSmall)
                                        Text("Afficher la version bureau des sites", style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                                    }
                                }
                                Switch(
                                    checked = desktopMode,
                                    onCheckedChange = {
                                        desktopMode = it
                                        BrowserPreferences.setDesktopMode(context, it)
                                        webViewRef?.updateDesktopMode(it, uaProfile)
                                    }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.Security, contentDescription = null, tint = colorScheme.primary)
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text("DRM Widevine L3", style = MaterialTheme.typography.titleSmall)
                                        Text("Améliore la lecture vidéo protégée", style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                                    }
                                }
                                Switch(
                                    checked = drmL3Enabled,
                                    onCheckedChange = {
                                        drmL3Enabled = it
                                        BrowserPreferences.setDrmL3EnforcerEnabled(context, it)
                                        webViewRef?.updateDrmL3Enforcer(it)
                                    }
                                )
                            }
                        }
                    }
                }

                // Scale & User Agent
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Échelle de texte (bureau) : $scalePercent %", style = MaterialTheme.typography.titleSmall)
                            Slider(
                                value = scalePercent.toFloat(),
                                onValueChange = { scalePercent = it.roundToInt() },
                                valueRange = 75f..160f,
                                onValueChangeFinished = {
                                    BrowserPreferences.setGlobalScalePercent(context, scalePercent)
                                    webViewRef?.updateUserAgentProfile(uaProfile, desktopMode)
                                }
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("Profil User-Agent", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    UserAgentProfile.ANDROID_CHROME,
                                    UserAgentProfile.FIREFOX,
                                    UserAgentProfile.EDGE,
                                    UserAgentProfile.SAFARI
                                ).forEach { profile ->
                                    FilterChip(
                                        selected = uaProfile == profile,
                                        onClick = {
                                            uaProfile = profile
                                            BrowserPreferences.setUserAgentProfile(context, profile)
                                            webViewRef?.updateUserAgentProfile(profile, desktopMode)
                                        },
                                        shape = CircleShape,
                                        label = { Text(stringResource(profile.titleRes).substringBefore(' '), maxLines = 1) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Home page & QR Code
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            OutlinedTextField(
                                value = homePage,
                                onValueChange = { homePage = it },
                                label = { Text("Page d'accueil (vide = raccourcis)") },
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    shape = CircleShape,
                                    onClick = {
                                        val normalized = if (homePage.isBlank()) "" else BrowserPreferences.normalizeUrl(homePage)
                                        homePage = normalized
                                        BrowserPreferences.setHomePage(context, normalized)
                                        Toast.makeText(context, R.string.home_page_set, Toast.LENGTH_SHORT).show()
                                    }
                                ) { Text(stringResource(R.string.action_save)) }
                                if (!isShowingStartPage) {
                                    FilledTonalButton(
                                        shape = CircleShape,
                                        onClick = {
                                            showSettingsSheet = false
                                            showQrDialog = true
                                        }
                                    ) {
                                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("QR Code")
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            BrowserPreferences.clearAllowedCleartextHosts(context)
                            SslErrorHandlerHelper.clearAllowedSslHosts()
                            Toast.makeText(context, "Exceptions HTTP/SSL effacées", Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Text("Réinitialiser les exceptions HTTP / SSL")
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun MaterialYouStartPageOverlay(
    shortcuts: List<StartPageShortcut>,
    onOpenUrl: (String) -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenIptv: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val badgeColors = listOf(
        colorScheme.primaryContainer to colorScheme.onPrimaryContainer,
        colorScheme.secondaryContainer to colorScheme.onSecondaryContainer,
        colorScheme.tertiaryContainer to colorScheme.onTertiaryContainer
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = "AABrowser",
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = colorScheme.onBackground
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Accès rapide Material You optimisé voiture",
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(22.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 20.dp),
            modifier = Modifier
                .widthIn(max = 840.dp)
                .weight(1f)
        ) {
            itemsIndexed(shortcuts, key = { _, it -> it.slot }) { index, shortcut ->
                val (bg, fg) = badgeColors[index % badgeColors.size]
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colorScheme.surfaceContainerHigh,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(118.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .clickable { onOpenUrl(shortcut.url) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(bg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = shortcut.title.take(1).uppercase(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = fg
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = shortcut.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Expressive Floating Pill Dock
        Surface(
            shape = CircleShape,
            color = colorScheme.surfaceContainerHigh,
            tonalElevation = 4.dp,
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(onClick = onOpenBookmarks, shape = CircleShape) {
                    Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Favoris")
                }
                FilledTonalButton(onClick = onOpenTabs, shape = CircleShape) {
                    Icon(Icons.Rounded.Tab, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Onglets")
                }
                Button(onClick = onOpenIptv, shape = CircleShape) {
                    Icon(Icons.Rounded.LiveTv, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("LiveIPTV")
                }
            }
        }
    }
}
