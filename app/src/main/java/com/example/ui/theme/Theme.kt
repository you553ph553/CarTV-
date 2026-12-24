package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.ThemeMode
import com.kododake.aabrowser.model.AppThemeMode

private val FallbackDarkColorScheme = darkColorScheme(
    primary = Color(0xFF9FCAFF),
    onPrimary = Color(0xFF003258),
    primaryContainer = Color(0xFF00497D),
    onPrimaryContainer = Color(0xFFD1E4FF),
    secondary = Color(0xFFBBC7DB),
    onSecondary = Color(0xFF253140),
    secondaryContainer = Color(0xFF3B4858),
    onSecondaryContainer = Color(0xFFD7E3F7),
    tertiary = Color(0xFFD6BEE4),
    onTertiary = Color(0xFF3B2948),
    tertiaryContainer = Color(0xFF523F5F),
    onTertiaryContainer = Color(0xFFF2DAFF),
    background = Color(0xFF101318),
    onBackground = Color(0xFFE2E2E9),
    surface = Color(0xFF101318),
    onSurface = Color(0xFFE2E2E9),
    surfaceVariant = Color(0xFF43474E),
    onSurfaceVariant = Color(0xFFC3C7CF),
    surfaceContainerLowest = Color(0xFF0B0E13),
    surfaceContainerLow = Color(0xFF191C20),
    surfaceContainer = Color(0xFF1D2024),
    surfaceContainerHigh = Color(0xFF282A2F),
    surfaceContainerHighest = Color(0xFF33353A),
    outline = Color(0xFF8D9199),
    outlineVariant = Color(0xFF43474E),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val FallbackLightColorScheme = lightColorScheme(
    primary = Color(0xFF2F619B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD1E4FF),
    onPrimaryContainer = Color(0xFF001D36),
    secondary = Color(0xFF535F70),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD7E3F7),
    onSecondaryContainer = Color(0xFF101C2B),
    tertiary = Color(0xFF6B5778),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF2DAFF),
    onTertiaryContainer = Color(0xFF251431),
    background = Color(0xFFF8F9FF),
    onBackground = Color(0xFF191C20),
    surface = Color(0xFFF8F9FF),
    onSurface = Color(0xFF191C20),
    surfaceVariant = Color(0xFFDFE2EB),
    onSurfaceVariant = Color(0xFF43474E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F3FA),
    surfaceContainer = Color(0xFFECEDF4),
    surfaceContainerHigh = Color(0xFFE7E8EE),
    surfaceContainerHighest = Color(0xFFE1E2E8),
    outline = Color(0xFF73777F),
    outlineVariant = Color(0xFFC3C7CF),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

/** Expressive Material 3 / Material You shapes (Android 17 feel). */
val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private fun ColorScheme.toLiveIptvPalette(useDark: Boolean): LiveIptvPalette {
    val base = if (useDark) DarkPalette else LightPalette
    return base.copy(
        isDark = useDark,
        background = background,
        backgroundTop = surfaceContainerLow,
        surface = surfaceContainer,
        surfaceVariant = surfaceContainerHigh,
        surfaceElevated = surfaceContainerHighest,
        broadcastBlue = primary,
        broadcastBlueDeep = primaryContainer,
        accentIndigo = tertiary,
        favoriteGold = if (useDark) Color(0xFFFCD34D) else Color(0xFFB45309),
        recordingRed = error,
        liveEmerald = if (useDark) Color(0xFF6EE7B7) else Color(0xFF15803D),
        textPrimary = onSurface,
        textSecondary = onSurfaceVariant,
        outlineSubtle = outlineVariant,
        focusBorder = primary,
        onFocusPill = onPrimary,
        onPrimaryAction = onPrimary,
        thumbBg = surfaceContainerLowest,
        thumbIconTint = onSurfaceVariant,
        stageIdleTop = surfaceContainerHigh,
        stageIdleBottom = surfaceContainerLowest,
        stageFocusedCenter = lerp(primaryContainer, surfaceContainerHighest, 0.35f),
        stageFocusedEdge = surfaceContainerLowest,
        heroStart = lerp(surfaceContainerLowest, primaryContainer, if (useDark) 0.45f else 0.25f),
        heroEnd = lerp(surfaceContainer, secondaryContainer, if (useDark) 0.55f else 0.35f),
        heroGlow = primary,
        railTop = surfaceContainerLow,
        railBottom = surfaceContainer,
        glassBorder = outlineVariant.copy(alpha = if (useDark) 0.55f else 0.65f),
        badgeScrim = surfaceContainerLowest.copy(alpha = 0.88f),
        scrimOverlay = scrim.copy(alpha = if (useDark) 0.72f else 0.48f),
        panelInset = surfaceContainerLow,
        errorContainer = errorContainer,
        errorBorder = error.copy(alpha = 0.45f),
        warningContainer = tertiaryContainer.copy(alpha = if (useDark) 0.45f else 0.65f),
        warningText = onTertiaryContainer,
        successContainer = secondaryContainer.copy(alpha = if (useDark) 0.5f else 0.65f),
        successBorder = secondary.copy(alpha = 0.4f)
    )
}

@Composable
fun MaterialYouTheme(
    useDark: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> FallbackDarkColorScheme
        else -> FallbackLightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    val dynamicPalette = colorScheme.toLiveIptvPalette(useDark)
    CompositionLocalProvider(LocalAppColors provides dynamicPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = ExpressiveShapes,
            content = content
        )
    }
}

@Composable
fun AABrowserTheme(
    themeMode: AppThemeMode = AppThemeMode.AUTO,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.AUTO -> isSystemInDarkTheme()
    }
    MaterialYouTheme(useDark = useDark, dynamicColor = true, content = content)
}

@Composable
fun LiveIptvTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialYouTheme(useDark = useDark, dynamicColor = true, content = content)
}
