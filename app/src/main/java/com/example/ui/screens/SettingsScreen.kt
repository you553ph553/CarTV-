package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.car.CarKeys
import com.example.data.AppSettings
import com.example.data.AspectMode
import com.example.data.BufferPreset
import com.example.data.GitHubUpdateManager
import com.example.data.ThemeMode
import com.example.data.UpdateUiState
import com.example.ui.components.AppIcons
import com.example.ui.components.CarAutoCheckboxRow
import com.example.ui.components.CarAutoFloatingCircleButton
import com.example.ui.components.CarAutoFloatingPanel
import com.example.ui.components.CarAutoHairlineDivider
import com.example.ui.components.CarAutoListScrollbar
import com.example.ui.components.CarAutoSectionHeader
import com.example.ui.components.CarAutoValueRow
import com.example.ui.components.TopTab
import com.example.ui.components.TvSideNavScaffold
import com.example.ui.components.ensureItemVisibleForRotary
import com.example.ui.theme.LocalAppColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val OVERLAY_TIMEOUT_OPTIONS = listOf(2, 4, 6, 7, 10)
private val ThemePillShape = RoundedCornerShape(14.dp)

@Composable
fun SettingsScreen(
    settings: AppSettings,
    updateState: UpdateUiState,
    feedbackMessage: String?,
    onClearFeedback: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateChannels: () -> Unit = {},
    onNavigateFavorites: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onResumeLastChange: (Boolean) -> Unit,
    onBgAudioEnabledChange: (Boolean) -> Unit,
    onShowLogosChange: (Boolean) -> Unit,
    onBufferPresetChange: (BufferPreset) -> Unit,
    onClearRecents: () -> Unit,
    onAspectModeChange: (AspectMode) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onAutoPlayNextChange: (Boolean) -> Unit,
    onOverlayTimeoutChange: (Int) -> Unit,
    onUserAgentChange: (String) -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit = onCheckUpdates,
    isBusy: Boolean = false,
    onAddUrl: (url: String, customName: String?) -> Unit = { _, _ -> },
    onAddFileUri: (uri: Uri) -> Unit = {}
) {
    val palette = LocalAppColors.current
    val bgBrush = remember(palette.backgroundTop, palette.background) {
        Brush.verticalGradient(colors = listOf(palette.backgroundTop, palette.background))
    }
    val snackbarHostState = remember { SnackbarHostState() }
    var showAddUrlDialog by rememberSaveable { mutableStateOf(false) }
    var showUserAgentDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    val railFocusRequester = remember { FocusRequester() }
    val firstSettingFocusRequester = remember { FocusRequester() }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onAddFileUri(uri)
        }
    }

    LaunchedEffect(feedbackMessage) {
        if (!feedbackMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(feedbackMessage)
            onClearFeedback()
        }
    }

    LaunchedEffect(Unit) {
        delay(60L)
        runCatching { firstSettingFocusRequester.requestFocus() }
    }

    Scaffold(
        containerColor = palette.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        TvSideNavScaffold(
            activeTab = TopTab.SETTINGS,
            onNavigateHome = onNavigateHome,
            onNavigateChannels = onNavigateChannels,
            onNavigateFavorites = onNavigateFavorites,
            onNavigateSettings = {},
            railFocusRequester = railFocusRequester,
            contentFocusRequester = firstSettingFocusRequester,
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .padding(innerPadding)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1280.dp)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                val useSplitLayout = maxWidth >= 720.dp
                val listState = rememberLazyListState()

                if (useSplitLayout) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left calm info column matching Android Auto split view
                        Column(
                            modifier = Modifier
                                .weight(0.85f)
                                .fillMaxHeight()
                                .padding(vertical = 8.dp, horizontal = 8.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, palette.outlineSubtle.copy(alpha = 0.45f)),
                                    shadowElevation = 4.dp,
                                    modifier = Modifier.size(68.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_liveiptv_hd_foreground),
                                        contentDescription = stringResource(R.string.iptv_app_name),
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(5.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = stringResource(R.string.iptv_app_name),
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = stringResource(R.string.iptv_settings_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Compact bottom status pills (like Android Auto Maps pills)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.surface.copy(alpha = 0.92f),
                                    border = BorderStroke(1.dp, palette.outlineSubtle.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = "v${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.liveEmerald,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.surface.copy(alpha = 0.92f),
                                    border = BorderStroke(1.dp, palette.outlineSubtle.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = settings.aspectMode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        // Right floating Android Auto Settings Card (Google Maps "Route options" style)
                        CarAutoFloatingPanel(
                            title = stringResource(R.string.nav_settings),
                            onBack = onNavigateHome,
                            backTestTag = "settings_back_button",
                            modifier = Modifier
                                .weight(1.35f)
                                .fillMaxHeight()
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                SettingsListContent(
                                    listState = listState,
                                    settings = settings,
                                    updateState = updateState,
                                    isBusy = isBusy,
                                    onOpenAddUrlDialog = { showAddUrlDialog = true },
                                    onOpenFilePicker = { filePickerLauncher.launch(arrayOf("*/*")) },
                                    onThemeModeChange = onThemeModeChange,
                                    onResumeLastChange = onResumeLastChange,
                                    onBgAudioEnabledChange = onBgAudioEnabledChange,
                                    onShowLogosChange = onShowLogosChange,
                                    onBufferPresetChange = onBufferPresetChange,
                                    onRequestClearHistory = { showClearHistoryDialog = true },
                                    onAspectModeChange = onAspectModeChange,
                                    onKeepScreenOnChange = onKeepScreenOnChange,
                                    onAutoPlayNextChange = onAutoPlayNextChange,
                                    onOverlayTimeoutChange = onOverlayTimeoutChange,
                                    onOpenUserAgentDialog = { showUserAgentDialog = true },
                                    onClickCheckUpdates = onCheckUpdates,
                                    firstFocusRequester = firstSettingFocusRequester,
                                    leftFocusRequester = railFocusRequester,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(end = 10.dp)
                                )
                                CarAutoListScrollbar(
                                    listState = listState,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 4.dp)
                                )
                            }
                        }

                        // Far-right floating circular Android Auto quick buttons (matches reference image)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            CarAutoFloatingCircleButton(
                                icon = Icons.Rounded.Contrast,
                                contentDescription = "Changer de thème",
                                onClick = {
                                    val modes = ThemeMode.entries
                                    val next = modes[(modes.indexOf(settings.themeMode) + 1) % modes.size]
                                    onThemeModeChange(next)
                                },
                                testTag = "settings_quick_theme_button"
                            )
                            CarAutoFloatingCircleButton(
                                icon = AppIcons.SystemUpdate,
                                contentDescription = "Vérifier les mises à jour",
                                tint = palette.broadcastBlue,
                                onClick = onCheckUpdates,
                                testTag = "settings_quick_update_button"
                            )
                        }
                    }
                } else {
                    // Compact screens: single full-width floating Android Auto Settings card
                    CarAutoFloatingPanel(
                        title = stringResource(R.string.nav_settings),
                        subtitle = "${stringResource(R.string.iptv_app_name)} • v${BuildConfig.VERSION_NAME}",
                        onBack = onNavigateHome,
                        backTestTag = "settings_back_button",
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            SettingsListContent(
                                listState = listState,
                                settings = settings,
                                updateState = updateState,
                                isBusy = isBusy,
                                onOpenAddUrlDialog = { showAddUrlDialog = true },
                                onOpenFilePicker = { filePickerLauncher.launch(arrayOf("*/*")) },
                                onThemeModeChange = onThemeModeChange,
                                onResumeLastChange = onResumeLastChange,
                                onBgAudioEnabledChange = onBgAudioEnabledChange,
                                onShowLogosChange = onShowLogosChange,
                                onBufferPresetChange = onBufferPresetChange,
                                onRequestClearHistory = { showClearHistoryDialog = true },
                                onAspectModeChange = onAspectModeChange,
                                onKeepScreenOnChange = onKeepScreenOnChange,
                                onAutoPlayNextChange = onAutoPlayNextChange,
                                onOverlayTimeoutChange = onOverlayTimeoutChange,
                                onOpenUserAgentDialog = { showUserAgentDialog = true },
                                onClickCheckUpdates = onCheckUpdates,
                                firstFocusRequester = firstSettingFocusRequester,
                                leftFocusRequester = railFocusRequester,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(end = 10.dp)
                            )
                            CarAutoListScrollbar(
                                listState = listState,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddUrlDialog) {
        SettingsAddUrlDialog(
            onDismiss = { showAddUrlDialog = false },
            onConfirm = { url, name ->
                showAddUrlDialog = false
                onAddUrl(url, name)
            }
        )
    }

    if (showUserAgentDialog) {
        var uaText by remember(settings.customUserAgent) { mutableStateOf(settings.customUserAgent) }
        AlertDialog(
            onDismissRequest = { showUserAgentDialog = false },
            title = { Text("User-Agent réseau") },
            text = {
                OutlinedTextField(
                    value = uaText,
                    onValueChange = { uaText = it },
                    label = { Text("User-Agent") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUserAgentChange(uaText)
                        showUserAgentDialog = false
                    }
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showUserAgentDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Effacer l'historique ?") },
            text = {
                Text("Supprime la liste « Récemment regardées » et la reprise automatique de la dernière chaîne.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearHistoryDialog = false
                        onClearRecents()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.recordingRed),
                    modifier = Modifier.testTag("confirm_clear_history_button")
                ) {
                    Text("Effacer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun SettingsListContent(
    listState: androidx.compose.foundation.lazy.LazyListState,
    settings: AppSettings,
    updateState: UpdateUiState,
    isBusy: Boolean,
    onOpenAddUrlDialog: () -> Unit,
    onOpenFilePicker: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onResumeLastChange: (Boolean) -> Unit,
    onBgAudioEnabledChange: (Boolean) -> Unit,
    onShowLogosChange: (Boolean) -> Unit,
    onBufferPresetChange: (BufferPreset) -> Unit,
    onRequestClearHistory: () -> Unit,
    onAspectModeChange: (AspectMode) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onAutoPlayNextChange: (Boolean) -> Unit,
    onOverlayTimeoutChange: (Int) -> Unit,
    onOpenUserAgentDialog: () -> Unit,
    onClickCheckUpdates: () -> Unit,
    firstFocusRequester: FocusRequester,
    leftFocusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppColors.current
    val scrollScope = rememberCoroutineScope()
    val debugOverlayEnabled by CarKeys.debugOverlayEnabled.collectAsStateWithLifecycle()
    val busyItemOffset = if (isBusy) 1 else 0
    val scrollTo: (Int) -> Unit = { idx ->
        scrollScope.launch { listState.ensureItemVisibleForRotary(idx) }
    }
    val updateValueText = when (updateState) {
        is UpdateUiState.Available -> "Maj ${updateState.release.tagName}"
        UpdateUiState.Checking -> "Vérification…"
        is UpdateUiState.Downloading -> "${(updateState.progress * 100).toInt()}%"
        is UpdateUiState.ReadyToInstall -> "Installer"
        is UpdateUiState.Error -> "Réessayer"
        else -> "Vérifier"
    }
    val updateValueColor = when (updateState) {
        is UpdateUiState.Available,
        is UpdateUiState.ReadyToInstall -> palette.liveEmerald
        is UpdateUiState.Error -> palette.recordingRed
        else -> palette.broadcastBlue
    }
    val updateDescription = when (updateState) {
        is UpdateUiState.Error -> "${updateState.title} — ${updateState.message}"
        else -> "Dépôt • ${GitHubUpdateManager.DEFAULT_GITHUB_REPO}"
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 18.dp),
        modifier = modifier
    ) {
        // Core Android Auto checkbox options right at the top (Google Maps "Route options" style)
        item(key = "header_playback") {
            CarAutoSectionHeader(title = "Lecture")
        }

        item(key = "resume_last") {
            CarAutoCheckboxRow(
                title = "Reprendre la dernière chaîne",
                checked = settings.resumeLast,
                testTag = "setting_resume_last",
                onFocused = { scrollTo(1) },
                modifier = Modifier
                    .focusRequester(firstFocusRequester)
                    .focusProperties { left = leftFocusRequester },
                onToggle = { onResumeLastChange(!settings.resumeLast) }
            )
        }

        item(key = "bg_audio") {
            CarAutoCheckboxRow(
                title = "Audio en arrière-plan",
                checked = settings.bgAudioEnabled,
                testTag = "setting_bg_audio",
                onFocused = { scrollTo(2) },
                modifier = Modifier.focusProperties { left = leftFocusRequester },
                onToggle = { onBgAudioEnabledChange(!settings.bgAudioEnabled) }
            )
        }

        item(key = "show_logos") {
            CarAutoCheckboxRow(
                title = "Afficher les logos des chaînes",
                checked = settings.showLogos,
                testTag = "setting_show_logos",
                onFocused = { scrollTo(3) },
                modifier = Modifier.focusProperties { left = leftFocusRequester },
                onToggle = { onShowLogosChange(!settings.showLogos) }
            )
        }

        item(key = "keep_screen_on") {
            CarAutoCheckboxRow(
                title = "Garder l'écran allumé",
                checked = settings.keepScreenOn,
                testTag = "setting_keep_screen_on",
                onFocused = { scrollTo(4) },
                modifier = Modifier.focusProperties { left = leftFocusRequester },
                onToggle = { onKeepScreenOnChange(!settings.keepScreenOn) }
            )
        }

        item(key = "auto_next") {
            CarAutoCheckboxRow(
                title = "Chaîne suivante si erreur",
                checked = settings.autoPlayNextOnError,
                testTag = "setting_auto_next",
                onFocused = { scrollTo(5) },
                modifier = Modifier.focusProperties { left = leftFocusRequester },
                onToggle = { onAutoPlayNextChange(!settings.autoPlayNextOnError) }
            )
        }

        item(key = "aspect_mode") {
            CarAutoValueRow(
                title = "Format vidéo",
                valueText = settings.aspectMode.label,
                leadingIcon = AppIcons.GridView,
                showChevron = true,
                testTag = "setting_aspect_mode",
                onFocused = { scrollTo(6) },
                modifier = Modifier.focusProperties { left = leftFocusRequester },
                onClick = {
                    val modes = AspectMode.entries
                    val next = modes[(modes.indexOf(settings.aspectMode) + 1) % modes.size]
                    onAspectModeChange(next)
                }
            )
        }

        item(key = "buffer") {
            CarAutoValueRow(
                title = "Mémoire tampon",
                valueText = settings.bufferPreset.label,
                leadingIcon = AppIcons.PlaylistPlay,
                showChevron = true,
                testTag = "setting_buffer",
                onFocused = { scrollTo(7) },
                modifier = Modifier.focusProperties { left = leftFocusRequester },
                onClick = {
                    val presets = BufferPreset.entries
                    val next = presets[(presets.indexOf(settings.bufferPreset) + 1) % presets.size]
                    onBufferPresetChange(next)
                }
            )
        }

        item(key = "overlay_timeout") {
            CarAutoValueRow(
                title = "Masquage des contrôles",
                valueText = "${settings.overlayTimeoutSeconds} s",
                leadingIcon = AppIcons.ViewList,
                showChevron = true,
                testTag = "setting_overlay_timeout",
                onFocused = { scrollTo(8) },
                modifier = Modifier.focusProperties { left = leftFocusRequester },
                onClick = {
                    val idx = OVERLAY_TIMEOUT_OPTIONS.indexOf(settings.overlayTimeoutSeconds)
                    val next = OVERLAY_TIMEOUT_OPTIONS[(idx + 1) % OVERLAY_TIMEOUT_OPTIONS.size]
                    onOverlayTimeoutChange(next)
                }
            )
        }

        // Theme selector
        item(key = "header_appearance") {
            CarAutoSectionHeader(title = "Apparence")
        }

        item(key = "theme_mode") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        var isFocused by remember { mutableStateOf(false) }
                        val isSelected = mode == settings.themeMode
                        val bgColor = when {
                            isFocused -> palette.focusBorder
                            isSelected -> palette.broadcastBlue
                            palette.isDark -> Color.White.copy(alpha = 0.08f)
                            else -> Color.Black.copy(alpha = 0.06f)
                        }
                        val labelColor = when {
                            isFocused -> palette.onFocusPill
                            isSelected -> Color.White
                            else -> palette.textPrimary
                        }
                        val tag = when (mode) {
                            ThemeMode.DARK -> "theme_mode_dark"
                            ThemeMode.LIGHT -> "theme_mode_light"
                            ThemeMode.SYSTEM -> "theme_mode_system"
                        }

                        Surface(
                            shape = ThemePillShape,
                            color = bgColor,
                            border = if (isFocused) BorderStroke(2.dp, palette.focusBorder) else null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .onFocusChanged { isFocused = it.isFocused }
                                .clip(ThemePillShape)
                                .clickable { onSelectModeSafe(onThemeModeChange, mode) }
                                .testTag(tag)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected || isFocused) FontWeight.Bold else FontWeight.Medium,
                                    color = labelColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            CarAutoHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
        }

        // Playlists section
        item(key = "header_playlists") {
            CarAutoSectionHeader(title = "Listes de chaînes")
        }

        if (isBusy) {
            item(key = "playlists_busy") {
                LinearProgressIndicator(
                    color = palette.broadcastBlue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }

        item(key = "add_m3u_url") {
            CarAutoValueRow(
                title = stringResource(R.string.add_m3u_url),
                description = "Ajouter depuis un lien internet",
                valueText = "Ajouter",
                valueColor = palette.broadcastBlue,
                leadingIcon = AppIcons.AddLink,
                enabled = !isBusy,
                showChevron = true,
                onFocused = { scrollTo(12 + busyItemOffset) },
                modifier = Modifier.focusProperties { left = leftFocusRequester },
                testTag = "add_url_button",
                onClick = onOpenAddUrlDialog
            )
        }

        item(key = "add_m3u_file") {
            CarAutoValueRow(
                title = stringResource(R.string.add_m3u_file),
                description = "Sélectionner un fichier local",
                valueText = "Importer",
                valueColor = palette.liveEmerald,
                leadingIcon = AppIcons.FolderOpen,
                enabled = !isBusy,
                showChevron = true,
                onFocused = { scrollTo(13 + busyItemOffset) },
                modifier = Modifier.focusProperties { left = leftFocusRequester },
                testTag = "add_file_button",
                onClick = onOpenFilePicker
            )
        }

        // Updates & System
        item(key = "header_updates") {
            CarAutoSectionHeader(title = "Version & Système")
        }

        item(key = "car_input_debug") {
            CarAutoCheckboxRow(
                title = "Mode debug commandes voiture",
                description = "Affiche à l'écran chaque événement molette, DPAD et touche reçu",
                checked = debugOverlayEnabled,
                onFocused = { scrollTo(15 + busyItemOffset) },
                modifier = Modifier.focusProperties { left = leftFocusRequester },
                testTag = "setting_car_input_debug",
                onToggle = { CarKeys.setDebugOverlayEnabled(!debugOverlayEnabled) }
            )
        }

        item(key = "github_update_check") {
            CarAutoValueRow(
                title = "CarTV+ v${BuildConfig.VERSION_NAME}",
                description = updateDescription,
                valueText = updateValueText,
                valueColor = updateValueColor,
                leadingIcon = AppIcons.SystemUpdate,
                showChevron = true,
                onFocused = { scrollTo(16 + busyItemOffset) },
                modifier = Modifier.focusProperties { left = leftFocusRequester },
                testTag = "setting_check_updates",
                onClick = onClickCheckUpdates
            )
        }

        item(key = "user_agent") {
            CarAutoValueRow(
                title = "User-Agent réseau",
                valueText = settings.customUserAgent,
                leadingIcon = AppIcons.Public,
                showChevron = true,
                onFocused = { scrollTo(17 + busyItemOffset) },
                modifier = Modifier.focusProperties { left = leftFocusRequester },
                testTag = "setting_user_agent",
                onClick = onOpenUserAgentDialog
            )
        }

        item(key = "clear_history") {
            CarAutoValueRow(
                title = "Effacer l'historique",
                valueText = "Effacer",
                valueColor = palette.recordingRed,
                leadingIcon = AppIcons.DeleteOutline,
                showDivider = false,
                onFocused = { scrollTo(18 + busyItemOffset) },
                modifier = Modifier.focusProperties { left = leftFocusRequester },
                testTag = "setting_clear_history",
                onClick = onRequestClearHistory
            )
        }
    }
}

private fun onSelectModeSafe(onThemeModeChange: (ThemeMode) -> Unit, mode: ThemeMode) {
    onThemeModeChange(mode)
}

@Composable
private fun SettingsAddUrlDialog(
    onDismiss: () -> Unit,
    onConfirm: (url: String, customName: String?) -> Unit
) {
    var url by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajouter une liste de chaînes") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Adresse de la liste") },
                    placeholder = { Text("https://exemple.com/liste.m3u") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("url_input")
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nom (optionnel)") },
                    placeholder = { Text("Ma liste TV") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (url.isNotBlank()) onConfirm(url, name.ifBlank { null })
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_name_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(url, name.ifBlank { null }) },
                enabled = url.isNotBlank(),
                modifier = Modifier.testTag("confirm_add_url_button")
            ) {
                Text(stringResource(R.string.action_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
