package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppColors
import kotlin.math.roundToInt

val CarAutoPanelShape = RoundedCornerShape(24.dp)

private val CarAutoBadgePalette = listOf(
    Color(0xFFE5A93C), // Amber (like Waze badge)
    Color(0xFF2B7CE9), // Google Blue
    Color(0xFF24A16B), // Emerald
    Color(0xFF7E57C2), // Violet
    Color(0xFFD9534F), // Coral Red
    Color(0xFF0097A7), // Teal
    Color(0xFFEF6C00), // Deep Orange
    Color(0xFF5C6BC0)  // Indigo
)

fun carAutoBadgeColor(index: Int): Color =
    CarAutoBadgePalette[(index.coerceAtLeast(0)) % CarAutoBadgePalette.size]

/**
 * Fait défiler en douceur une LazyColumn lorsque l'élément sélectionné à la molette
 * approche du bord haut/bas, tout en gardant la ligne suivante visible pour le focus.
 */
suspend fun LazyListState.ensureItemVisibleForRotary(index: Int, edgePaddingPx: Int = 56) {
    val info = layoutInfo
    val visible = info.visibleItemsInfo.firstOrNull { it.index == index }
    if (visible == null) {
        animateScrollToItem(index)
        return
    }
    val topBound = info.viewportStartOffset + edgePaddingPx
    val bottomBound = info.viewportEndOffset - edgePaddingPx
    val itemTop = visible.offset
    val itemBottom = visible.offset + visible.size
    when {
        itemTop < topBound -> animateScrollBy((itemTop - topBound).toFloat())
        itemBottom > bottomBound -> animateScrollBy((itemBottom - bottomBound).toFloat())
    }
}

/**
 * Fait défiler en douceur une LazyVerticalGrid lorsque la tuile focalisée approche des bords.
 */
suspend fun LazyGridState.ensureItemVisibleForRotary(index: Int, edgePaddingPx: Int = 56) {
    val info = layoutInfo
    val visible = info.visibleItemsInfo.firstOrNull { it.index == index }
    if (visible == null) {
        animateScrollToItem(index)
        return
    }
    val topBound = info.viewportStartOffset + edgePaddingPx
    val bottomBound = info.viewportEndOffset - edgePaddingPx
    val itemTop = visible.offset.y
    val itemBottom = visible.offset.y + visible.size.height
    when {
        itemTop < topBound -> animateScrollBy((itemTop - topBound).toFloat())
        itemBottom > bottomBound -> animateScrollBy((itemBottom - bottomBound).toFloat())
    }
}

/**
 * Fait défiler en douceur une LazyColumn lorsque l'élément sélectionné à la molette
 * approche du bord haut/bas, tout en gardant la ligne suivante visible pour le focus.
 */
suspend fun LazyListState.ensureItemVisibleForRotary(index: Int, edgePaddingPx: Int = 56) {
    val info = layoutInfo
    val visible = info.visibleItemsInfo.firstOrNull { it.index == index }
    if (visible == null) {
        animateScrollToItem(index)
        return
    }
    val topBound = info.viewportStartOffset + edgePaddingPx
    val bottomBound = info.viewportEndOffset - edgePaddingPx
    val itemTop = visible.offset
    val itemBottom = visible.offset + visible.size
    when {
        itemTop < topBound -> animateScrollBy((itemTop - topBound).toFloat())
        itemBottom > bottomBound -> animateScrollBy((itemBottom - bottomBound).toFloat())
    }
}

/**
 * Fait défiler en douceur une LazyVerticalGrid lorsque la tuile focalisée approche des bords.
 */
suspend fun LazyGridState.ensureItemVisibleForRotary(index: Int, edgePaddingPx: Int = 56) {
    val info = layoutInfo
    val visible = info.visibleItemsInfo.firstOrNull { it.index == index }
    if (visible == null) {
        animateScrollToItem(index)
        return
    }
    val topBound = info.viewportStartOffset + edgePaddingPx
    val bottomBound = info.viewportEndOffset - edgePaddingPx
    val itemTop = visible.offset.y
    val itemBottom = visible.offset.y + visible.size.height
    when {
        itemTop < topBound -> animateScrollBy((itemTop - topBound).toFloat())
        itemBottom > bottomBound -> animateScrollBy((itemBottom - bottomBound).toFloat())
    }
}

/**
 * Surface flottante standard Android Auto (inspirée de Waze « Around you » et Google Maps « Route options ») :
 * coins très arrondis (24dp), fond mat très lisible jour/nuit, en-tête avec retour (←), titre net et fermer (×).
 */
@Composable
fun CarAutoFloatingPanel(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    backTestTag: String? = null,
    closeTestTag: String? = null,
    containerColor: Color? = null,
    contentColor: Color? = null,
    trailingActions: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalAppColors.current
    val resolvedBg = containerColor ?: if (palette.isDark) {
        Color(0xF02B3036)
    } else {
        Color(0xF5F1F3F6)
    }
    val resolvedFg = contentColor ?: palette.textPrimary
    val dividerColor = if (palette.isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.Black.copy(alpha = 0.12f)
    }
    val borderColor = if (palette.isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }

    Surface(
        shape = CarAutoPanelShape,
        color = resolvedBg,
        contentColor = resolvedFg,
        shadowElevation = if (palette.isDark) 10.dp else 12.dp,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Standard Android Auto header bar (← Title   Actions ×)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .then(if (backTestTag != null) Modifier.testTag(backTestTag) else Modifier)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Retour",
                            tint = resolvedFg
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = resolvedFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                trailingActions()

                if (onClose != null) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .then(if (closeTestTag != null) Modifier.testTag(closeTestTag) else Modifier)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Fermer",
                            tint = resolvedFg
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }
            }

            HorizontalDivider(thickness = 1.dp, color = dividerColor)
            content()
        }
    }
}

/**
 * Barre de défilement verticale minimaliste typique Android Auto (collée au bord droit du panneau).
 */
@Composable
fun CarAutoListScrollbar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    thumbWidth: Dp = 5.dp
) {
    val palette = LocalAppColors.current
    val thumbColor = if (palette.isDark) {
        Color.White.copy(alpha = 0.42f)
    } else {
        Color.Black.copy(alpha = 0.36f)
    }

    val scrollInfo by remember(listState) {
        derivedStateOf {
            val layout = listState.layoutInfo
            val total = layout.totalItemsCount
            val visible = layout.visibleItemsInfo.size
            if (total <= 0 || visible <= 0 || visible >= total) {
                null
            } else {
                val first = layout.visibleItemsInfo.first()
                val firstFraction = (first.index + (-first.offset / first.size.coerceAtLeast(1).toFloat())) / total.toFloat()
                val thumbFraction = (visible.toFloat() / total.toFloat()).coerceIn(0.14f, 0.75f)
                firstFraction.coerceIn(0f, 1f - thumbFraction) to thumbFraction
            }
        }
    }

    val info = scrollInfo ?: return
    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(thumbWidth)
            .padding(vertical = 8.dp)
    ) {
        val trackHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val thumbHeightPx = (trackHeightPx * info.second).coerceAtLeast(28f)
        val maxOffsetPx = (trackHeightPx - thumbHeightPx).coerceAtLeast(0f)
        val offsetY = (info.first / (1f - info.second).coerceAtLeast(0.01f) * maxOffsetPx).roundToInt()

        Box(
            modifier = Modifier
                .offset { IntOffset(0, offsetY) }
                .fillMaxWidth()
                .height(with(androidx.compose.ui.platform.LocalDensity.current) { thumbHeightPx.toDp() })
                .clip(RoundedCornerShape(999.dp))
                .background(thumbColor)
        )
    }
}

/**
 * Titre de section discret à l'intérieur d'un panneau Android Auto.
 */
@Composable
fun CarAutoSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp,
            color = palette.broadcastBlue,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp)
        )
    }
}

@Composable
fun CarAutoHairlineDivider(modifier: Modifier = Modifier) {
    val palette = LocalAppColors.current
    HorizontalDivider(
        thickness = 1.dp,
        color = if (palette.isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.10f),
        modifier = modifier
    )
}

/**
 * Ligne d'option à grande case à cocher inspirée de Google Maps « Route options » sur Android Auto.
 * Lisible à bout de bras, tactile confortable (>= 64dp) et mise en évidence claire à la molette.
 */
@Composable
fun CarAutoCheckboxRow(
    title: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    onFocused: (() -> Unit)? = null,
    testTag: String? = null,
    showDivider: Boolean = true
) {
    val palette = LocalAppColors.current
    var isFocused by remember { mutableStateOf(false) }
    val rowBg = when {
        isFocused -> palette.broadcastBlue.copy(alpha = if (palette.isDark) 0.32f else 0.20f)
        else -> Color.Transparent
    }
    val boxBorderColor = when {
        checked -> palette.broadcastBlue
        isFocused -> palette.focusBorder
        palette.isDark -> Color.White.copy(alpha = 0.58f)
        else -> Color.Black.copy(alpha = 0.50f)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .background(rowBg)
                    .then(
                        if (isFocused) {
                            Modifier.border(3.dp, palette.focusBorder)
                        } else {
                            Modifier
                        }
                    )
                    .onFocusChanged {
                        isFocused = it.isFocused
                        if (it.isFocused) onFocused?.invoke()
                    }
                    .clickable(
                        role = Role.Checkbox,
                        onClick = onToggle
                    )
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (checked) palette.broadcastBlue else Color.Transparent)
                    .border(2.dp, boxBorderColor, RoundedCornerShape(6.dp))
            ) {
                if (checked) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(18.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!description.isNullOrBlank()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                }
            }
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(5.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(palette.focusBorder)
                )
                }
            }
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(5.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(palette.focusBorder)
                )
                }
            }
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(5.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(palette.focusBorder)
                )
                }
            }
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(5.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(palette.focusBorder)
                )
            }
        }
        if (showDivider) {
            CarAutoHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}

/**
 * Ligne d'action / valeur standard Android Auto avec séparateur fin et chevron ou badge à droite.
 */
@Composable
fun CarAutoValueRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    valueText: String? = null,
    valueColor: Color = LocalAppColors.current.broadcastBlue,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    showChevron: Boolean = false,
    onFocused: (() -> Unit)? = null,
    testTag: String? = null,
    showDivider: Boolean = true
) {
    val palette = LocalAppColors.current
    var isFocused by remember { mutableStateOf(false) }
    val rowBg = if (isFocused) {
        palette.broadcastBlue.copy(alpha = if (palette.isDark) 0.32f else 0.20f)
    } else {
        Color.Transparent
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .background(rowBg)
                    .then(if (isFocused) Modifier.border(3.dp, palette.focusBorder) else Modifier)
                    .onFocusChanged {
                        isFocused = it.isFocused
                        if (it.isFocused) onFocused?.invoke()
                    }
                    .clickable(enabled = enabled, onClick = onClick)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (enabled) valueColor else palette.textSecondary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(18.dp))
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) palette.textPrimary else palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!description.isNullOrBlank()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!valueText.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 156.dp)
                )
            }
            if (showChevron) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(22.dp)
                )
                }
            }
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(5.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(palette.focusBorder)
                )
            }
        }
        if (showDivider) {
            CarAutoHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}

/**
 * Ligne de chaîne inspirée de Waze « Around you » sur Android Auto :
 * pastille circulaire numérotée en couleur, nom de chaîne net, point vert « En direct » + catégorie,
 * séparateur fin et surbrillance très claire pour la molette Škoda Swing 3.
 */
@Composable
fun CarAutoChannelRow(
    number: Int,
    name: String,
    group: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = false,
    onFocused: (() -> Unit)? = null,
    testTag: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    showDivider: Boolean = true
) {
    val palette = LocalAppColors.current
    var isFocused by remember { mutableStateOf(false) }
    val badgeColor = carAutoBadgeColor(number - 1)
    val rowBg = when {
        isFocused -> palette.broadcastBlue.copy(alpha = if (palette.isDark) 0.34f else 0.22f)
        isPlaying -> palette.liveEmerald.copy(alpha = if (palette.isDark) 0.16f else 0.11f)
        else -> Color.Transparent
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 70.dp)
                    .background(rowBg)
                    .then(if (isFocused) Modifier.border(3.dp, palette.focusBorder) else Modifier)
                    .onFocusChanged {
                        isFocused = it.isFocused
                        if (it.isFocused) onFocused?.invoke()
                    }
                    .clickable(onClick = onClick)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            ) {
            if (leadingContent != null) {
                leadingContent()
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .background(badgeColor, CircleShape)
                        .then(
                            if (isFocused || isPlaying) {
                                Modifier.border(
                                    width = 2.dp,
                                    color = if (isFocused) palette.focusBorder else palette.liveEmerald,
                                    shape = CircleShape
                                )
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Text(
                        text = number.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isFocused || isPlaying) FontWeight.Bold else FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(
                                if (isPlaying) palette.liveEmerald else palette.liveEmerald.copy(alpha = 0.78f),
                                CircleShape
                            )
                    )
                    Text(
                        text = if (isPlaying) "En cours • $group" else "En direct • $group",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPlaying) palette.liveEmerald else palette.textSecondary,
                        fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (trailingContent != null) {
                Spacer(modifier = Modifier.width(6.dp))
                trailingContent()
            }
            }
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(5.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(palette.focusBorder)
                )
            }
            }
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(5.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(palette.focusBorder)
                )
            }
        }
        if (showDivider) {
            CarAutoHairlineDivider(modifier = Modifier.padding(start = 66.dp, end = 16.dp))
        }
    }
}

/**
 * Bouton d'action circulaire flottant (inspiré des boutons latéraux Android Auto de Google Maps / Waze).
 */
@Composable
fun CarAutoFloatingCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalAppColors.current.textPrimary,
    containerColor: Color? = null,
    testTag: String? = null
) {
    val palette = LocalAppColors.current
    var isFocused by remember { mutableStateOf(false) }
    val bg = when {
        isFocused -> palette.focusBorder
        containerColor != null -> containerColor
        palette.isDark -> Color(0xF02B3036)
        else -> Color(0xF5F5F7FA)
    }
    val iconTint = if (isFocused) palette.onFocusPill else tint

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        shadowElevation = 6.dp,
        border = BorderStroke(
            width = if (isFocused) 3.dp else 1.dp,
            color = if (isFocused) palette.focusBorder else palette.outlineSubtle.copy(alpha = 0.5f)
        ),
        modifier = modifier
            .size(52.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/**
 * Ligne de sélection unique standard Android Auto (pastille radio à gauche, séparateur fin,
 * grande zone tactile >= 64dp et surbrillance claire pour la molette Škoda Swing 3).
 */
@Composable
fun CarAutoRadioRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    onFocused: (() -> Unit)? = null,
    testTag: String? = null,
    showDivider: Boolean = true
) {
    val palette = LocalAppColors.current
    var isFocused by remember { mutableStateOf(false) }
    val rowBg = when {
        isFocused -> palette.broadcastBlue.copy(alpha = if (palette.isDark) 0.32f else 0.20f)
        selected -> palette.broadcastBlue.copy(alpha = if (palette.isDark) 0.14f else 0.09f)
        else -> Color.Transparent
    }
    val ringColor = when {
        selected -> palette.broadcastBlue
        isFocused -> palette.focusBorder
        palette.isDark -> Color.White.copy(alpha = 0.58f)
        else -> Color.Black.copy(alpha = 0.48f)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .background(rowBg)
                    .then(if (isFocused) Modifier.border(3.dp, palette.focusBorder) else Modifier)
                    .onFocusChanged {
                        isFocused = it.isFocused
                        if (it.isFocused) onFocused?.invoke()
                    }
                    .clickable(role = Role.RadioButton, onClick = onClick)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .border(2.dp, ringColor, CircleShape)
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(palette.broadcastBlue, CircleShape)
                    )
                }
            }
            Spacer(modifier = Modifier.width(18.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) palette.broadcastBlue else palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!description.isNullOrBlank()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                }
            }
            if (isFocused) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(5.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                        .background(palette.focusBorder)
                )
            }
        }
        if (showDivider) {
            CarAutoHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}

