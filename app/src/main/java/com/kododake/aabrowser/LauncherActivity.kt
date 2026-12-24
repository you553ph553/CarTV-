package com.kododake.aabrowser

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.AABrowserTheme
import com.kododake.aabrowser.car.CarCommand
import com.kododake.aabrowser.car.CarCommandTarget
import com.kododake.aabrowser.car.CarKeys
import com.kododake.aabrowser.data.BrowserPreferences

/** Écran de démarrage Material You (Android 17 Expressive) : choisir AABrowser ou LiveIPTV. */
class LauncherActivity : ComponentActivity(), CarCommandTarget {

    private var selectedIndex by mutableIntStateOf(0)
    private var lastButton by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val themeMode = BrowserPreferences.getThemeMode(this)
            AABrowserTheme(themeMode = themeMode) {
                MaterialYouChooserScreen(
                    selectedIndex = selectedIndex,
                    lastButton = lastButton,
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
private fun MaterialYouChooserScreen(
    selectedIndex: Int,
    lastButton: String?,
    onOpenBrowser: () -> Unit,
    onOpenIptv: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        // Subtle expressive Material You tonal orbs
        Box(
            modifier = Modifier
                .size(340.dp)
                .offset(x = (-90).dp, y = (-70).dp)
                .clip(CircleShape)
                .background(colorScheme.primaryContainer.copy(alpha = 0.52f))
                .blur(72.dp)
        )
        Box(
            modifier = Modifier
                .size(300.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 90.dp, y = 80.dp)
                .clip(CircleShape)
                .background(colorScheme.tertiaryContainer.copy(alpha = 0.50f))
                .blur(72.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Expressive Header Bar
            Surface(
                shape = CircleShape,
                color = colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 900.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                tint = colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.chooser_title),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.primary)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Adaptive Expressive Launcher Cards
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 900.dp)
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
                        ExpressiveLauncherCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chooser_browser_card"),
                            title = stringResource(R.string.chooser_browser),
                            subtitle = stringResource(R.string.chooser_browser_desc),
                            badge = "Web · Audio · QR",
                            iconRes = R.drawable.ic_launcher_artwork,
                            badgeIcon = Icons.Rounded.Language,
                            selected = selectedIndex == 0,
                            containerAccent = colorScheme.primaryContainer,
                            onContainerAccent = colorScheme.onPrimaryContainer,
                            accent = colorScheme.primary,
                            onClick = onOpenBrowser
                        )
                        ExpressiveLauncherCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chooser_iptv_card"),
                            title = stringResource(R.string.chooser_iptv),
                            subtitle = stringResource(R.string.chooser_iptv_desc),
                            badge = "SNRT · M3U · PiP",
                            iconRes = R.drawable.ic_iptv_artwork,
                            badgeIcon = Icons.Rounded.LiveTv,
                            selected = selectedIndex == 1,
                            containerAccent = colorScheme.tertiaryContainer,
                            onContainerAccent = colorScheme.onTertiaryContainer,
                            accent = colorScheme.tertiary,
                            onClick = onOpenIptv
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ExpressiveLauncherCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chooser_browser_card"),
                            title = stringResource(R.string.chooser_browser),
                            subtitle = stringResource(R.string.chooser_browser_desc),
                            badge = "Web · Audio · QR",
                            iconRes = R.drawable.ic_launcher_artwork,
                            badgeIcon = Icons.Rounded.Language,
                            selected = selectedIndex == 0,
                            containerAccent = colorScheme.primaryContainer,
                            onContainerAccent = colorScheme.onPrimaryContainer,
                            accent = colorScheme.primary,
                            onClick = onOpenBrowser
                        )
                        ExpressiveLauncherCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chooser_iptv_card"),
                            title = stringResource(R.string.chooser_iptv),
                            subtitle = stringResource(R.string.chooser_iptv_desc),
                            badge = "SNRT · M3U · PiP",
                            iconRes = R.drawable.ic_iptv_artwork,
                            badgeIcon = Icons.Rounded.LiveTv,
                            selected = selectedIndex == 1,
                            containerAccent = colorScheme.tertiaryContainer,
                            onContainerAccent = colorScheme.onTertiaryContainer,
                            accent = colorScheme.tertiary,
                            onClick = onOpenIptv
                        )
                    }
                }
            }

            // Bottom Steering Wheel Diagnostic Pill
            Surface(
                shape = CircleShape,
                color = if (lastButton != null) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
                tonalElevation = 1.dp,
                modifier = Modifier.widthIn(max = 700.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = if (lastButton != null) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (lastButton != null) {
                            stringResource(R.string.chooser_last_button, lastButton)
                        } else {
                            stringResource(R.string.chooser_hint)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = if (lastButton != null) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpressiveLauncherCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    badge: String,
    iconRes: Int,
    badgeIcon: ImageVector,
    selected: Boolean,
    containerAccent: Color,
    onContainerAccent: Color,
    accent: Color,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 36.dp else 28.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "card_radius"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.02f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "card_scale"
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) containerAccent else colorScheme.surfaceContainerHigh,
        label = "card_container"
    )
    val titleColor by animateColorAsState(
        targetValue = if (selected) onContainerAccent else colorScheme.onSurface,
        label = "card_title"
    )
    val subtitleColor by animateColorAsState(
        targetValue = if (selected) onContainerAccent.copy(alpha = 0.8f) else colorScheme.onSurfaceVariant,
        label = "card_subtitle"
    )

    val shape = RoundedCornerShape(cornerRadius)

    Surface(
        shape = shape,
        color = containerColor,
        tonalElevation = if (selected) 6.dp else 1.dp,
        border = if (selected) BorderStroke(2.dp, accent) else BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = modifier
            .scale(scale)
            .clip(shape)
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
                    .border(2.5.dp, if (selected) accent else colorScheme.outlineVariant.copy(alpha = 0.5f), CircleShape),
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
            Spacer(Modifier.height(18.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = subtitleColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(16.dp))
            Surface(
                shape = CircleShape,
                color = if (selected) colorScheme.surface.copy(alpha = 0.85f) else colorScheme.surfaceContainerHighest
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurface
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(15.dp).alpha(if (selected) 1f else 0.6f)
                    )
                }
            }
        }
    }
}
