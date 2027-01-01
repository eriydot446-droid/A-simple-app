package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.data.AppThemeMode
import com.example.data.ThemeAccent

val LocalLitePerformance = staticCompositionLocalOf { false }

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
    dynamicAccentArgb: Int? = null,
    customAccentArgb: Int? = null,
    matchAlbumArt: Boolean = false,
    litePerformanceMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val isOled = themeMode == AppThemeMode.OLED
    val useDark = when (themeMode) {
        AppThemeMode.IVORY -> false
        AppThemeMode.OBSIDIAN, AppThemeMode.OLED -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val target = buildHydrogenPalette(
        isDark = useDark,
        accent = themeAccent,
        isOled = isOled,
        dynamicAccentArgb = dynamicAccentArgb,
        customAccentArgb = customAccentArgb,
        matchAlbumArt = matchAlbumArt
    )
    val morphSpec = tween<androidx.compose.ui.graphics.Color>(durationMillis = 440, easing = FastOutSlowInEasing)
    val bg by animateColorAsState(target.background, morphSpec, label = "theme_bg")
    val surface by animateColorAsState(target.surface, morphSpec, label = "theme_surface")
    val card by animateColorAsState(target.card, morphSpec, label = "theme_card")
    val mist by animateColorAsState(target.mist, morphSpec, label = "theme_mist")
    val primary by animateColorAsState(target.primary, morphSpec, label = "theme_primary")
    val highlight by animateColorAsState(target.highlight, morphSpec, label = "theme_highlight")
    val deepAccent by animateColorAsState(target.deepAccent, morphSpec, label = "theme_deep")
    val ink by animateColorAsState(target.ink, morphSpec, label = "theme_ink")
    val inkSecondary by animateColorAsState(target.inkSecondary, morphSpec, label = "theme_ink_sec")
    val inkMuted by animateColorAsState(target.inkMuted, morphSpec, label = "theme_ink_muted")
    val divider by animateColorAsState(target.divider, morphSpec, label = "theme_divider")
    val glassFillTop by animateColorAsState(target.glassFillTop, morphSpec, label = "theme_gf_top")
    val glassFillBottom by animateColorAsState(target.glassFillBottom, morphSpec, label = "theme_gf_bot")
    val glassBorderTop by animateColorAsState(target.glassBorderTop, morphSpec, label = "theme_gb_top")
    val glassBorderMid by animateColorAsState(target.glassBorderMid, morphSpec, label = "theme_gb_mid")
    val glassBorderBottom by animateColorAsState(target.glassBorderBottom, morphSpec, label = "theme_gb_bot")
    val shadow by animateColorAsState(target.shadow, morphSpec, label = "theme_shadow")

    val palette = HydrogenPalette(
        isDark = useDark,
        accent = themeAccent,
        background = bg,
        surface = surface,
        card = card,
        mist = mist,
        primary = primary,
        highlight = highlight,
        deepAccent = deepAccent,
        ink = ink,
        inkSecondary = inkSecondary,
        inkMuted = inkMuted,
        divider = divider,
        glassFillTop = glassFillTop,
        glassFillBottom = glassFillBottom,
        glassBorderTop = glassBorderTop,
        glassBorderMid = glassBorderMid,
        glassBorderBottom = glassBorderBottom,
        shadow = shadow
    )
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
        LocalHapticFeedback provides effectiveHaptics,
        LocalLitePerformance provides litePerformanceMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = HydrogenShapes,
            content = content
        )
    }
}
