package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ChannelEntity
import com.example.ui.ChannelsScreenState
import com.example.ui.IptvViewModel
import androidx.compose.runtime.snapshotFlow
import com.example.ui.components.AppIcons
import com.example.ui.components.CarAutoChannelRow
import com.example.ui.components.CarAutoFloatingPanel
import com.example.ui.components.CarAutoHairlineDivider
import com.example.ui.components.CarAutoListScrollbar
import com.example.ui.components.CarAutoValueRow
import com.example.ui.components.LeanbackChannelCard
import com.example.ui.components.TopTab
import com.example.ui.components.TvSideNavScaffold
import com.example.ui.components.ensureItemVisibleForRotary
import com.example.ui.theme.BroadcastBlue
import com.example.ui.theme.BroadcastBlueDeep
import com.example.ui.theme.CinemaBackground
import com.example.ui.theme.CinemaBackgroundTop
import com.example.ui.theme.CinemaSurface
import com.example.ui.theme.CinemaSurfaceElevated
import com.example.ui.theme.CinemaSurfaceVariant
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.OnFocusPillColor
import com.example.ui.theme.RecordingRed
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ChannelCardShape = RoundedCornerShape(16.dp)

@Composable
fun ChannelsScreen(
    state: ChannelsScreenState,
    showLogos: Boolean,
    isBusy: Boolean,
    feedbackMessage: String?,
    onClearFeedback: () -> Unit,
    onBack: () -> Unit,
    showTopNav: Boolean = state.favoritesOnly,
    onNavigateHome: () -> Unit = onBack,
    onNavigateChannels: () -> Unit = {},
    onNavigateFavorites: () -> Unit = {},
    onNavigateSettings: () -> Unit = {},
    onSearchChange: (String) -> Unit,
    onSelectGroup: (String?) -> Unit,
    onLoadMore: () -> Unit = {},
    onRefresh: () -> Unit,
    onOpenChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    updateBadgeTag: String? = null,
    onClickUpdateBadge: () -> Unit = onNavigateSettings
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var channelOptionsTarget by remember { mutableStateOf<ChannelEntity?>(null) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var isGridView by rememberSaveable { mutableStateOf(false) }
    var focusedChannel by remember { mutableStateOf<ChannelEntity?>(null) }
    var focusedIndex by remember { mutableStateOf(1) }
    var hasAutoFocusedGrid by remember { mutableStateOf(false) }

    val gridFirstFocusRequester = remember { FocusRequester() }
    val sidebarFocusRequester = remember { FocusRequester() }
    val railFocusRequester = remember { FocusRequester() }
    val topSearchFocusRequester = remember { FocusRequester() }
    var isTwoPaneActive by remember { mutableStateOf(false) }

    LaunchedEffect(feedbackMessage) {
        if (!feedbackMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(feedbackMessage)
            onClearFeedback()
        }
    }

    LaunchedEffect(state.channels) {
        val currentFocused = focusedChannel
        if (currentFocused == null || state.channels.none { it.id == currentFocused.id }) {
            focusedChannel = state.channels.firstOrNull()
            focusedIndex = 1
        } else {
            val idx = state.channels.indexOfFirst { it.id == currentFocused.id }
            if (idx >= 0) focusedIndex = idx + 1
        }
        if (state.channels.isNotEmpty() && !hasAutoFocusedGrid) {
            hasAutoFocusedGrid = true
            delay(50L)
            runCatching { gridFirstFocusRequester.requestFocus() }
        }
    }

    val bgTop = CinemaBackgroundTop
    val bgBottom = CinemaBackground
    val bgBrush = remember(bgTop, bgBottom) { Brush.verticalGradient(colors = listOf(bgTop, bgBottom)) }

    Scaffold(
        containerColor = bgBottom,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        val mainContent: @Composable () -> Unit = {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1360.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                val palette = LocalAppColors.current
                val isCompactLayout = maxWidth < 640.dp
                val useTwoPane = !state.favoritesOnly && maxWidth >= 680.dp
                LaunchedEffect(useTwoPane) { isTwoPaneActive = useTwoPane }
                val showSpotlight = !isCompactLayout && isGridView && state.channels.isNotEmpty()
                val headerTitle = if (state.favoritesOnly) {
                    stringResource(R.string.nav_favorites)
                } else {
                    state.playlist?.name ?: "Chaînes"
                }
                val headerCountLabel = if (state.filteredCount == state.totalCount) {
                    "${state.totalCount} chaînes"
                } else {
                    "${state.filteredCount} / ${state.totalCount} chaînes"
                }
                val headerSubtitle = if (state.searchQuery.isNotBlank()) {
                    "Recherche : « ${state.searchQuery} »"
                } else if (state.favoritesOnly) {
                    "$headerCountLabel • Favoris"
                } else {
                    headerCountLabel
                }

                val panelTrailingActions: @Composable () -> Unit = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.searchQuery.isNotBlank()) {
                            IconButton(
                                onClick = { onSearchChange("") },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Effacer la recherche",
                                    tint = palette.broadcastBlue
                                )
                            }
                        }
                        IconButton(
                            onClick = { isGridView = !isGridView },
                            modifier = Modifier
                                .size(48.dp)
                                .focusProperties { down = gridFirstFocusRequester }
                                .testTag("toggle_channels_layout_button")
                        ) {
                            Icon(
                                imageVector = if (isGridView) AppIcons.ViewList else AppIcons.GridView,
                                contentDescription = if (isGridView) "Affichage en liste" else "Affichage en grille",
                                tint = palette.broadcastBlue
                            )
                        }
                        if (!state.favoritesOnly) {
                            IconButton(
                                onClick = onRefresh,
                                enabled = !isBusy,
                                modifier = Modifier
                                    .size(48.dp)
                                    .focusProperties { down = gridFirstFocusRequester }
                                    .testTag("refresh_channels_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.refresh_button),
                                    tint = palette.broadcastBlue
                                )
                            }
                        }
                        IconButton(
                            onClick = { showSearchDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .focusRequester(topSearchFocusRequester)
                                .focusProperties { down = gridFirstFocusRequester }
                                .testTag("channel_search_trigger")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Rechercher",
                                tint = palette.textPrimary
                            )
                        }
                    }
                }

                if (useTwoPane) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val groupListState = rememberLazyListState()
                        val groupScrollScope = rememberCoroutineScope()
                        // Left floating Android Auto categories card
                        CarAutoFloatingPanel(
                            title = "Catégories",
                            subtitle = "${state.groups.size + 1} groupes",
                            modifier = Modifier
                                .width(260.dp)
                                .fillMaxHeight()
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                LazyColumn(
                                    state = groupListState,
                                    contentPadding = PaddingValues(bottom = 12.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(end = 8.dp)
                                        .focusGroup()
                                ) {
                                    item(key = "grp_all") {
                                        GroupSidebarItem(
                                            name = stringResource(R.string.all_groups),
                                            count = state.totalCount,
                                            selected = state.selectedGroup == null,
                                            showDivider = state.groups.isNotEmpty(),
                                            modifier = Modifier
                                                .focusRequester(sidebarFocusRequester)
                                                .focusProperties {
                                                    if (showTopNav) left = railFocusRequester
                                                    if (state.channels.isNotEmpty()) right = gridFirstFocusRequester
                                                },
                                            onFocused = {
                                                groupScrollScope.launch {
                                                    groupListState.ensureItemVisibleForRotary(0)
                                                }
                                            },
                                            onClick = { onSelectGroup(null) }
                                        )
                                    }
                                    itemsIndexed(
                                        state.groups,
                                        key = { _, it -> if (it.isFavoritesCategory) IptvViewModel.GROUP_FAVORITES else it.name }
                                    ) { idx, grp ->
                                        val key = if (grp.isFavoritesCategory) IptvViewModel.GROUP_FAVORITES else grp.name
                                        GroupSidebarItem(
                                            name = grp.name,
                                            count = grp.count,
                                            selected = state.selectedGroup == key,
                                            showDivider = idx < state.groups.lastIndex,
                                            modifier = Modifier.focusProperties {
                                                if (showTopNav) left = railFocusRequester
                                                if (state.channels.isNotEmpty()) right = gridFirstFocusRequester
                                            },
                                            onFocused = {
                                                groupScrollScope.launch {
                                                    groupListState.ensureItemVisibleForRotary(idx + 1)
                                                }
                                            },
                                            onClick = { onSelectGroup(key) }
                                        )
                                    }
                                }
                                CarAutoListScrollbar(
                                    listState = groupListState,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 4.dp)
                                )
                            }
                        }

                        // Right floating Android Auto channels card
                        CarAutoFloatingPanel(
                            title = state.selectedGroup?.let {
                                if (it == IptvViewModel.GROUP_FAVORITES) "Favoris" else it
                            } ?: headerTitle,
                            subtitle = headerSubtitle,
                            onBack = if (!showTopNav) onBack else null,
                            backTestTag = "channels_back_button",
                            trailingActions = panelTrailingActions,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            if (isBusy) {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = palette.broadcastBlue
                                )
                            }
                            if (showSpotlight) {
                                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    LeanbackSpotlightBanner(
                                        channelNumber = focusedIndex,
                                        channel = focusedChannel ?: state.channels.firstOrNull(),
                                        showLogos = showLogos
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .then(if (isGridView) Modifier.padding(horizontal = 12.dp, vertical = 8.dp) else Modifier)
                            ) {
                                ChannelsBody(
                                    channels = state.channels,
                                    hasMore = state.hasMore,
                                    showLogos = showLogos,
                                    isGridView = isGridView,
                                    isCompact = false,
                                    emptyMessage = "Aucune chaîne ne correspond à votre recherche.",
                                    firstFocusRequester = gridFirstFocusRequester,
                                    leftFocusRequester = sidebarFocusRequester,
                                    upFocusRequester = topSearchFocusRequester,
                                    onLoadMore = onLoadMore,
                                    onChannelFocused = { idx, ch ->
                                        focusedIndex = idx
                                        focusedChannel = ch
                                    },
                                    onOpenChannel = onOpenChannel,
                                    onLongClickChannel = { channelOptionsTarget = it },
                                    onQuickFavorite = onToggleFavorite
                                )
                            }
                        }
                    }
                } else {
                    // Favorites or compact/narrow screen: single floating Android Auto panel
                    CarAutoFloatingPanel(
                        title = headerTitle,
                        subtitle = headerSubtitle,
                        onBack = if (!showTopNav) onBack else null,
                        backTestTag = "channels_back_button",
                        trailingActions = panelTrailingActions,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (isBusy) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = palette.broadcastBlue
                            )
                        }
                        if (!state.favoritesOnly) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = state.selectedGroup == null,
                                    onClick = { onSelectGroup(null) },
                                    label = { Text("${stringResource(R.string.all_groups)} (${state.totalCount})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.broadcastBlue.copy(alpha = if (palette.isDark) 0.28f else 0.16f),
                                        selectedLabelColor = palette.broadcastBlue
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                                state.groups.forEach { grp ->
                                    val key = if (grp.isFavoritesCategory) IptvViewModel.GROUP_FAVORITES else grp.name
                                    FilterChip(
                                        selected = state.selectedGroup == key,
                                        onClick = { onSelectGroup(key) },
                                        label = { Text("${grp.name} (${grp.count})") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.broadcastBlue.copy(alpha = if (palette.isDark) 0.28f else 0.16f),
                                            selectedLabelColor = palette.broadcastBlue
                                        ),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                        if (showSpotlight) {
                            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                LeanbackSpotlightBanner(
                                    channelNumber = focusedIndex,
                                    channel = focusedChannel ?: state.channels.firstOrNull(),
                                    showLogos = showLogos
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .then(if (isGridView) Modifier.padding(horizontal = 12.dp, vertical = 8.dp) else Modifier)
                        ) {
                            ChannelsBody(
                                channels = state.channels,
                                hasMore = state.hasMore,
                                showLogos = showLogos,
                                isGridView = isGridView,
                                isCompact = isCompactLayout,
                                emptyMessage = if (state.favoritesOnly) "Aucune chaîne en favori." else "Aucune chaîne ne correspond à votre recherche.",
                                firstFocusRequester = gridFirstFocusRequester,
                                leftFocusRequester = if (showTopNav) railFocusRequester else null,
                                upFocusRequester = topSearchFocusRequester,
                                onLoadMore = onLoadMore,
                                onChannelFocused = { idx, ch ->
                                    focusedIndex = idx
                                    focusedChannel = ch
                                },
                                onOpenChannel = onOpenChannel,
                                onLongClickChannel = { channelOptionsTarget = it },
                                onQuickFavorite = onToggleFavorite
                            )
                        }
                    }
                }
            }
        }
        if (showTopNav) {
            TvSideNavScaffold(
                activeTab = if (state.favoritesOnly) TopTab.FAVORITES else TopTab.CHANNELS,
                onNavigateHome = onNavigateHome,
                onNavigateChannels = onNavigateChannels,
                onNavigateFavorites = onNavigateFavorites,
                onNavigateSettings = onNavigateSettings,
                updateBadgeTag = updateBadgeTag,
                onClickUpdateBadge = onClickUpdateBadge,
                railFocusRequester = railFocusRequester,
                contentFocusRequester = when {
                    isTwoPaneActive -> sidebarFocusRequester
                    state.channels.isNotEmpty() -> gridFirstFocusRequester
                    else -> null
                },
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgBrush)
                    .padding(innerPadding)
            ) {
                mainContent()
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgBrush)
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                mainContent()
            }
        }
    }

    if (showSearchDialog) {
        var draftQuery by remember(state.searchQuery) { mutableStateOf(state.searchQuery) }
        val searchFieldFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            delay(50L)
            runCatching { searchFieldFocus.requestFocus() }
        }
        Dialog(
            onDismissRequest = { showSearchDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val palette = LocalAppColors.current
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
                    subtitle = "${state.filteredCount} résultat(s)",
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
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        OutlinedTextField(
                            value = draftQuery,
                            onValueChange = {
                                draftQuery = it
                                onSearchChange(it)
                            },
                            placeholder = { Text(stringResource(R.string.search_channel_hint)) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (draftQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            draftQuery = ""
                                            onSearchChange("")
                                        }
                                    ) {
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
                                .testTag("channel_search_input")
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
                        if (draftQuery.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    onSearchChange("")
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
                            Text("Afficher (${state.filteredCount})", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    channelOptionsTarget?.let { target ->
        Dialog(
            onDismissRequest = { channelOptionsTarget = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val palette = LocalAppColors.current
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x66000000))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { channelOptionsTarget = null }
                    )
                    .padding(horizontal = 24.dp, vertical = 18.dp)
            ) {
                CarAutoFloatingPanel(
                    title = target.name,
                    subtitle = target.groupTitle,
                    onBack = { channelOptionsTarget = null },
                    onClose = { channelOptionsTarget = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    CarAutoValueRow(
                        title = "Lire en plein écran",
                        leadingIcon = Icons.Rounded.PlayArrow,
                        valueColor = palette.broadcastBlue,
                        showChevron = true,
                        onClick = {
                            channelOptionsTarget = null
                            onOpenChannel(target)
                        }
                    )
                    CarAutoValueRow(
                        title = if (target.isFavorite) "Retirer des favoris" else "Ajouter aux favoris",
                        leadingIcon = if (target.isFavorite) Icons.Rounded.Star else AppIcons.StarOutline,
                        valueColor = FavoriteGold,
                        showDivider = false,
                        onClick = {
                            channelOptionsTarget = null
                            onToggleFavorite(target)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LeanbackHeaderPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    val palette = LocalAppColors.current
    val focusedBorder = remember(palette.focusBorder) { BorderStroke(2.dp, palette.focusBorder) }
    val unfocusedBorder = remember(palette.outlineSubtle) { BorderStroke(1.dp, palette.outlineSubtle) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (isFocused) TextPrimary else CinemaSurfaceElevated,
        border = if (isFocused) focusedBorder else unfocusedBorder,
        modifier = modifier
            .height(48.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isFocused) OnFocusPillColor else BroadcastBlue,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (isFocused) OnFocusPillColor else TextPrimary
            )
        }
    }
}

/**
 * Purely informational Leanback Spotlight Banner at the top of the grid:
 * updates live with D-pad focus without stealing focus away from the grid.
 */
@Composable
private fun LeanbackSpotlightBanner(
    channelNumber: Int,
    channel: ChannelEntity?,
    showLogos: Boolean
) {
    if (channel == null) return
    val palette = LocalAppColors.current
    val spotlightBrush = remember(palette.heroStart, palette.heroEnd) {
        Brush.horizontalGradient(colors = listOf(palette.heroStart, palette.heroEnd))
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.16f),
                    palette.broadcastBlue.copy(alpha = 0.25f)
                )
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(spotlightBrush)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(110.dp, 64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x88080F1D))
            ) {
                ChannelThumbBox(
                    logoUrl = if (showLogos) channel.logoUrl else null,
                    channelName = if (showLogos) channel.name else null,
                    channelGroup = if (showLogos) channel.groupTitle else null,
                    tvgId = if (showLogos) channel.tvgId else null,
                    containerColor = Color.Transparent,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0x2834D399)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(Color(0xFF34D399), CircleShape)
                            )
                            Text(
                                text = "CH %02d  •  %s".format(channelNumber, channel.groupTitle.uppercase()),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF34D399),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (channel.isFavorite) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Favori",
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    SpotlightKeyHint(key = "OK", action = "Lire")
                    SpotlightKeyHint(key = "Menu", action = "Options")
                    SpotlightKeyHint(key = "Jaune", action = "Favori")
                }
            }
        }
    }
}

@Composable
private fun SpotlightKeyHint(key: String, action: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(5.dp),
            color = Color(0x2EFFFFFF)
        ) {
            Text(
                text = key,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
            )
        }
        Text(
            text = action,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFCAD6EA)
        )
    }
}

@Composable
private fun GroupSidebarItem(
    name: String,
    count: Int,
    selected: Boolean,
    showDivider: Boolean = true,
    modifier: Modifier = Modifier,
    onFocused: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val palette = LocalAppColors.current
    var isFocused by remember { mutableStateOf(false) }

    val bg = when {
        isFocused -> palette.broadcastBlue.copy(alpha = if (palette.isDark) 0.34f else 0.22f)
        selected -> palette.broadcastBlue.copy(alpha = if (palette.isDark) 0.16f else 0.11f)
        else -> Color.Transparent
    }
    val textColor = when {
        isFocused || selected -> palette.broadcastBlue
        else -> palette.textPrimary
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .background(bg)
                    .then(if (isFocused) Modifier.border(3.dp, palette.focusBorder) else Modifier)
                    .onFocusChanged {
                        isFocused = it.isFocused
                        if (it.isFocused) onFocused?.invoke()
                    }
                    .clickable(onClick = onClick)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(22.dp)
                            .clip(CircleShape)
                            .background(palette.broadcastBlue)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected || isFocused) palette.broadcastBlue else palette.textSecondary
                )
            }
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(5.dp)
                        .height(38.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(palette.focusBorder)
                )
            }
        }
        if (showDivider) {
            CarAutoHairlineDivider(modifier = Modifier.padding(horizontal = 14.dp))
        }
    }
}

@Composable
private fun ChannelsBody(
    channels: List<ChannelEntity>,
    hasMore: Boolean,
    showLogos: Boolean,
    isGridView: Boolean,
    isCompact: Boolean,
    emptyMessage: String,
    firstFocusRequester: FocusRequester,
    leftFocusRequester: FocusRequester?,
    upFocusRequester: FocusRequester?,
    onLoadMore: () -> Unit,
    onChannelFocused: (Int, ChannelEntity) -> Unit,
    onOpenChannel: (ChannelEntity) -> Unit,
    onLongClickChannel: (ChannelEntity) -> Unit,
    onQuickFavorite: (ChannelEntity) -> Unit
) {
    if (channels.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = AppIcons.Tv,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(46.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = emptyMessage,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextSecondary
                )
            }
        }
        return
    }

    val scrollScope = rememberCoroutineScope()
    if (isGridView) {
        val gridState = rememberLazyGridState()
        LaunchedEffect(gridState, channels.size, hasMore) {
            if (!hasMore) return@LaunchedEffect
            snapshotFlow {
                val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= (channels.size - 24).coerceAtLeast(0)
            }.collect { shouldLoad ->
                if (shouldLoad) onLoadMore()
            }
        }
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val columnCount = if (isCompact) {
                2
            } else {
                (maxWidth / 192.dp).toInt().coerceIn(2, 5)
            }

            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(columnCount),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .focusGroup()
                    .testTag("leanback_channels_grid")
            ) {
                itemsIndexed(channels, key = { _, ch -> ch.id }) { index, channel ->
                    val isFirstRow = index < columnCount
                    val isFirstCol = index % columnCount == 0

                    LeanbackChannelCard(
                        channelNumber = index + 1,
                        channel = channel,
                        showLogos = showLogos,
                        modifier = Modifier
                            .then(if (index == 0) Modifier.focusRequester(firstFocusRequester) else Modifier)
                            .focusProperties {
                                if (isFirstCol && leftFocusRequester != null) {
                                    left = leftFocusRequester
                                }
                                if (isFirstRow && upFocusRequester != null) {
                                    up = upFocusRequester
                                }
                            },
                        onFocused = {
                            onChannelFocused(index + 1, channel)
                            scrollScope.launch { gridState.ensureItemVisibleForRotary(index) }
                        },
                        onClick = { onOpenChannel(channel) },
                        onLongClick = { onLongClickChannel(channel) },
                        onQuickFavorite = { onQuickFavorite(channel) }
                    )
                }
            }
        }
    } else {
        val listState = rememberLazyListState()
        LaunchedEffect(listState, channels.size, hasMore) {
            if (!hasMore) return@LaunchedEffect
            snapshotFlow {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= (channels.size - 20).coerceAtLeast(0)
            }.collect { shouldLoad ->
                if (shouldLoad) onLoadMore()
            }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = 18.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = 10.dp)
                    .focusGroup()
            ) {
                itemsIndexed(channels, key = { _, ch -> ch.id }) { index, channel ->
                    ChannelRowCard(
                        index = index + 1,
                        channel = channel,
                        showLogos = showLogos,
                        showDivider = index < channels.lastIndex,
                        modifier = Modifier
                            .then(if (index == 0) Modifier.focusRequester(firstFocusRequester) else Modifier)
                            .focusProperties {
                                if (leftFocusRequester != null) left = leftFocusRequester
                                if (index == 0 && upFocusRequester != null) up = upFocusRequester
                            },
                        onFocused = {
                            onChannelFocused(index + 1, channel)
                            scrollScope.launch { listState.ensureItemVisibleForRotary(index) }
                        },
                        onClick = { onOpenChannel(channel) },
                        onLongClick = { onLongClickChannel(channel) },
                        onQuickFavorite = { onQuickFavorite(channel) }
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

@Composable
private fun ChannelRowCard(
    index: Int,
    channel: ChannelEntity,
    showLogos: Boolean,
    showDivider: Boolean = true,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onQuickFavorite: () -> Unit
) {
    val palette = LocalAppColors.current

    CarAutoChannelRow(
        number = index,
        name = channel.name,
        group = channel.groupTitle,
        showDivider = showDivider,
        onFocused = onFocused,
        onClick = onClick,
        testTag = "channel_card_${channel.id}",
        modifier = modifier,
        leadingContent = if (showLogos) {
            {
                ChannelThumbBox(
                    logoUrl = channel.logoUrl,
                    channelName = channel.name,
                    channelGroup = channel.groupTitle,
                    tvgId = channel.tvgId,
                    modifier = Modifier.size(64.dp, 40.dp)
                )
            }
        } else {
            null
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onQuickFavorite,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = if (channel.isFavorite) "Retirer des favoris" else "Ajouter aux favoris",
                        tint = if (channel.isFavorite) FavoriteGold else palette.textSecondary.copy(alpha = 0.42f),
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onLongClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Options pour ${channel.name}",
                        tint = palette.textSecondary
                    )
                }
            }
        }
    )
}
