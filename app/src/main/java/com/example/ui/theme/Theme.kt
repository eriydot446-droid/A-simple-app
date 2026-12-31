package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.data.AppThemeMode
import com.example.data.ThemeAccent

private val HydrogenShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

private val NoOpHapticFeedback = object : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
}

@Composable
fun HydrogenTheme(
    themeMode: AppThemeMode = AppThemeMode.IVORY,
    themeAccent: ThemeAccent = ThemeAccent.CHAMPAGNE,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.IVORY -> false
        AppThemeMode.OBSIDIAN -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = buildHydrogenPalette(isDark = useDark, accent = themeAccent)
    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.background,
            primaryContainer = palette.mist,
            onPrimaryContainer = palette.ink,
            secondary = palette.deepAccent,
            onSecondary = palette.background,
            secondaryContainer = palette.card,
            onSecondaryContainer = palette.ink,
            tertiary = palette.highlight,
            onTertiary = palette.background,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.mist,
            onSurfaceVariant = palette.inkMuted,
            outline = palette.deepAccent,
            outlineVariant = palette.divider,
            surfaceContainerLowest = palette.background,
            surfaceContainerLow = palette.surface,
            surfaceContainer = palette.card,
            surfaceContainerHigh = palette.mist
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.card,
            primaryContainer = palette.highlight,
            onPrimaryContainer = palette.ink,
            secondary = palette.deepAccent,
            onSecondary = palette.card,
            secondaryContainer = palette.surface,
            onSecondaryContainer = palette.ink,
            tertiary = palette.highlight,
            onTertiary = palette.ink,
            background = palette.background,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.mist,
            onSurfaceVariant = palette.inkSecondary,
            outline = palette.primary,
            outlineVariant = palette.divider,
            surfaceContainerLowest = palette.card,
            surfaceContainerLow = palette.background,
            surfaceContainer = palette.surface,
            surfaceContainerHigh = palette.mist
        )
    }

    val systemHaptics = LocalHapticFeedback.current
    val effectiveHaptics = remember(hapticsEnabled, systemHaptics) {
        if (hapticsEnabled) systemHaptics else NoOpHapticFeedback
    }

    CompositionLocalProvider(
        LocalHydrogenPalette provides palette,
        LocalHapticFeedback provides effectiveHaptics
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = HydrogenShapes,
            content = content
        )
    }
}
