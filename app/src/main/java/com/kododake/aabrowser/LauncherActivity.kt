package com.kododake.aabrowser

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AppTypography
import com.kododake.aabrowser.car.CarCommand
import com.kododake.aabrowser.car.CarCommandTarget
import com.kododake.aabrowser.car.CarKeys

/** Écran de démarrage : choisir AABrowser ou LiveIPTV, pilotable au volant. */
class LauncherActivity : ComponentActivity(), CarCommandTarget {

    private var selectedIndex by mutableIntStateOf(0)
    private var lastButton by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF38BDF8),
                    secondary = Color(0xFFFB7185),
                    background = Color(0xFF070C16),
                    surface = Color(0xFF111A2B),
                    onBackground = Color(0xFFF1F5F9),
                    onSurface = Color(0xFFF1F5F9),
                    surfaceVariant = Color(0xFF1B273D),
                    onSurfaceVariant = Color(0xFF94A3B8)
                ),
                typography = AppTypography
            ) {
                ChooserScreen(
                    selectedIndex = selectedIndex,
                    lastButton = lastButton,
                    onSelect = { index -> selectedIndex = index },
                    onOpenBrowser = {
                        selectedIndex = 0
                        startActivity(Intent(this, MainActivity::class.java))
                    },
                    onOpenIptv = {
                        selectedIndex = 1
                        startActivity(Intent(this, com.example.MainActivity::class.java))
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        CarKeys.onButtonReceived = { name -> lastButton = name }
    }

    override fun onPause() {
        CarKeys.onButtonReceived = null
        super.onPause()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean =
        CarKeys.onKey(event) || super.dispatchKeyEvent(event)

    override fun onCarCommand(command: CarCommand): Boolean {
        when (command) {
            CarCommand.NEXT, CarCommand.PREVIOUS -> {
                selectedIndex = if (selectedIndex == 0) 1 else 0
            }
            CarCommand.SELECT -> {
                val target = if (selectedIndex == 0) {
                    MainActivity::class.java
                } else {
                    com.example.MainActivity::class.java
                }
                startActivity(Intent(this, target))
            }
            CarCommand.BACK -> finish()
        }
        return true
    }
}

@Composable
private fun ChooserScreen(
    selectedIndex: Int,
    lastButton: String?,
    onSelect: (Int) -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenIptv: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070C16))
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_backdrop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.55f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xB3070C16),
                            Color(0xCC09101D),
                            Color(0xF5070C16)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 880.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0284C7), Color(0xFF0EA5E9))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsCar,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.chooser_title),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color(0x331E293B),
                    border = BorderStroke(1.dp, Color(0x4438BDF8))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "v3.5 + 5.7",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                }
            }

            // Center Launcher Cards
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 880.dp)
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val isWide = maxWidth >= 560.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LauncherTileCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chooser_browser_card"),
                            title = stringResource(R.string.chooser_browser),
                            subtitle = stringResource(R.string.chooser_browser_desc),
                            badge = "Web · Audio · QR",
                            accent = Color(0xFF38BDF8),
                            iconRes = R.drawable.ic_launcher_artwork,
                            fallbackIcon = Icons.Rounded.Language,
                            selected = selectedIndex == 0,
                            onClick = onOpenBrowser
                        )
                        LauncherTileCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chooser_iptv_card"),
                            title = stringResource(R.string.chooser_iptv),
                            subtitle = stringResource(R.string.chooser_iptv_desc),
                            badge = "SNRT · M3U · PiP",
                            accent = Color(0xFFFB7185),
                            iconRes = R.drawable.ic_iptv_artwork,
                            fallbackIcon = Icons.Rounded.LiveTv,
                            selected = selectedIndex == 1,
                            onClick = onOpenIptv
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LauncherTileCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chooser_browser_card"),
                            title = stringResource(R.string.chooser_browser),
                            subtitle = stringResource(R.string.chooser_browser_desc),
                            badge = "Web · Audio · QR",
                            accent = Color(0xFF38BDF8),
                            iconRes = R.drawable.ic_launcher_artwork,
                            fallbackIcon = Icons.Rounded.Language,
                            selected = selectedIndex == 0,
                            onClick = onOpenBrowser
                        )
                        LauncherTileCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chooser_iptv_card"),
                            title = stringResource(R.string.chooser_iptv),
                            subtitle = stringResource(R.string.chooser_iptv_desc),
                            badge = "SNRT · M3U · PiP",
                            accent = Color(0xFFFB7185),
                            iconRes = R.drawable.ic_iptv_artwork,
                            fallbackIcon = Icons.Rounded.LiveTv,
                            selected = selectedIndex == 1,
                            onClick = onOpenIptv
                        )
                    }
                }
            }

            // Bottom Steering Wheel Diagnostic Hint
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xCC111A2B),
                border = BorderStroke(
                    1.dp,
                    if (lastButton != null) Color(0x8838BDF8) else Color(0x33334155)
                ),
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = if (lastButton != null) Color(0xFF38BDF8) else Color(0xFF64748B),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (lastButton != null) {
                            stringResource(R.string.chooser_last_button, lastButton)
                        } else {
                            stringResource(R.string.chooser_hint)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (lastButton != null) Color(0xFFE0F2FE) else Color(0xFF94A3B8),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun LauncherTileCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    badge: String,
    accent: Color,
    iconRes: Int,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(if (selected) 1.02f else 1f, label = "tile_scale")
    val borderColor by animateColorAsState(
        if (selected) accent else Color(0x33475569),
        label = "tile_border"
    )
    val bgColor by animateColorAsState(
        if (selected) Color(0xE6152238) else Color(0xCC0E1626),
        label = "tile_bg"
    )

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 2.5.dp else 1.dp, borderColor),
        shadowElevation = if (selected) 14.dp else 4.dp,
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(28.dp))
            .focusable()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .border(2.dp, accent.copy(alpha = if (selected) 0.85f else 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = title,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 23.sp
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF94A3B8),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(14.dp))
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accent
                    )
                }
            }
        }
    }
}
