package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.player.VideoQualityHelper
import com.example.player.VideoQualityOption
import com.example.ui.theme.LocalAppColors
import kotlinx.coroutines.delay

@Composable
fun PlayerQualityDialog(
    qualities: List<VideoQualityOption>,
    selectedQualityHeight: Int?,
    currentVideoWidth: Int,
    currentVideoHeight: Int,
    onSelectQuality: (VideoQualityOption?) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAppColors.current
    val activeOptionFocus = remember { FocusRequester() }
    val closeFocus = remember { FocusRequester() }
    val hasMultiple = qualities.size > 1
    val listState = rememberLazyListState()

    LaunchedEffect(hasMultiple, selectedQualityHeight) {
        delay(50L)
        val target = if (hasMultiple) activeOptionFocus else closeFocus
        runCatching { target.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .testTag("player_quality_dialog"),
        contentAlignment = Alignment.Center
    ) {
        CarAutoFloatingPanel(
            title = stringResource(R.string.player_quality_title),
            subtitle = if (currentVideoHeight > 0) {
                VideoQualityHelper.formatHeightLabel(currentVideoHeight)
            } else {
                null
            },
            onBack = onDismiss,
            onClose = onDismiss,
            backTestTag = "player_quality_back_icon",
            closeTestTag = "player_quality_close_icon",
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 440.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .focusGroup()
        ) {
            if (!hasMultiple) {
                val detected = qualities.firstOrNull()
                val resolvedWidth = detected?.width?.takeIf { it > 0 } ?: currentVideoWidth
                val resolvedHeight = detected?.height?.takeIf { it > 0 } ?: currentVideoHeight
                val title = if (resolvedHeight > 0) {
                    "${stringResource(R.string.player_quality_single_title)} • ${VideoQualityHelper.formatHeightLabel(resolvedHeight)}"
                } else {
                    stringResource(R.string.player_quality_single_title)
                }
                val subtitle = when {
                    detected != null -> "${detected.details}\n${stringResource(R.string.player_quality_single_desc)}"
                    resolvedHeight > 0 && resolvedWidth > 0 ->
                        "${resolvedWidth}×${resolvedHeight}\n${stringResource(R.string.player_quality_single_desc)}"
                    else -> stringResource(R.string.player_quality_loading_desc)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }

                CarAutoHairlineDivider(modifier = Modifier.padding(horizontal = 16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.broadcastBlue,
                            contentColor = palette.onPrimaryAction
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .focusRequester(closeFocus)
                            .testTag("player_quality_close_button")
                    ) {
                        Text(
                            text = stringResource(R.string.player_quality_close),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                val autoSubtitle = if (selectedQualityHeight == null && currentVideoHeight > 0) {
                    "${VideoQualityHelper.formatShortBadge(currentVideoHeight)} actif • ${stringResource(R.string.player_quality_auto_desc)}"
                } else {
                    stringResource(R.string.player_quality_auto_desc)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                ) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp)
                    ) {
                        item(key = "quality_auto") {
                            CarAutoRadioRow(
                                title = stringResource(R.string.player_quality_auto),
                                description = autoSubtitle,
                                selected = selectedQualityHeight == null,
                                testTag = "quality_option_auto",
                                showDivider = qualities.isNotEmpty(),
                                modifier = if (selectedQualityHeight == null) {
                                    Modifier.focusRequester(activeOptionFocus)
                                } else {
                                    Modifier
                                },
                                onClick = { onSelectQuality(null) }
                            )
                        }

                        itemsIndexed(qualities, key = { _, option -> option.height }) { idx, option ->
                            val isSelected = selectedQualityHeight == option.height
                            CarAutoRadioRow(
                                title = option.label,
                                description = option.details,
                                selected = isSelected,
                                testTag = "quality_option_${option.height}p",
                                showDivider = idx < qualities.lastIndex,
                                modifier = if (isSelected) {
                                    Modifier.focusRequester(activeOptionFocus)
                                } else {
                                    Modifier
                                },
                                onClick = { onSelectQuality(option) }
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
    }
}
