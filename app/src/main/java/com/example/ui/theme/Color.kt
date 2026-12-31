package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.ThemeAccent

// Warm Ivory & Cream Canvas (Light Theme)
val WarmIvory = Color(0xFFFAF7F2)
val SoftCream = Color(0xFFF3EDE2)
val AlabasterCard = Color(0xFFFDFBF7)
val ParchmentMist = Color(0xFFEBE2D3)

// Warm Obsidian Canvas (Dark Theme)
val ObsidianBg = Color(0xFF13110E)
val ObsidianSurface = Color(0xFF1D1915)
val ObsidianCard = Color(0xFF241F1A)
val ObsidianMist = Color(0xFF2E2821)

// Champagne Gold Accents (Default)
val ChampagneGold = Color(0xFFB89352)
val LuminousChampagne = Color(0xFFDEC48E)
val PaleChampagne = Color(0xFFEAD9B4)
val AntiqueBronze = Color(0xFF8A6B34)
val GoldHairline = Color(0xFFC5A467)

// Rose Gold Accents
val RoseGoldPrimary = Color(0xFFB9766F)
val RoseGoldHighlight = Color(0xFFE6B6AF)
val RoseGoldDeep = Color(0xFF8C4E47)

// Electric Violet Accents (harmonized to user's original icon variant)
val VioletPrimary = Color(0xFF8A38F5)
val VioletHighlight = Color(0xFFC899FF)
val VioletDeep = Color(0xFF6318C7)

// Ocean Visualizer Accents
val OceanPrimary = Color(0xFF2896C9)
val OceanHighlight = Color(0xFF8BE2FF)
val OceanDeep = Color(0xFF0D4E7A)

// Charcoal Typography & Neutrals
val CharcoalInk = Color(0xFF221F1B)
val WarmSlate = Color(0xFF5C564D)
val MutedTaupe = Color(0xFF8E867B)
val SoftDivider = Color(0xFFDCD3C4)

// Video Cinema Warm Espresso Glass
val CinemaEspresso = Color(0xFF181512)
val VideoGlassFill = Color(0x991E1B17)
val VideoGlassBorder = Color(0x4DD8BE86)
val VideoIvoryText = Color(0xFFF5EFE4)
val VideoMutedText = Color(0xFFC9BFA9)

// Frosted Glass Light Tokens
val GlassIvoryFill = Color(0xB8FFFFFF)
val GlassIvoryStrong = Color(0xD9FCF9F4)
val GlassGoldBorder = Color(0x4DC5A467)
val SoftWarmShadow = Color(0x1C3A2E1E)

@Immutable
data class HydrogenPalette(
    val isDark: Boolean,
    val accent: ThemeAccent,
    val background: Color,
    val surface: Color,
    val card: Color,
    val mist: Color,
    val primary: Color,
    val highlight: Color,
    val deepAccent: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val divider: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassBorderTop: Color,
    val glassBorderMid: Color,
    val glassBorderBottom: Color,
    val shadow: Color
)

private data class AccentTriplet(
    val primary: Color,
    val highlight: Color,
    val deep: Color
)

private fun accentTriplet(accent: ThemeAccent): AccentTriplet = when (accent) {
    ThemeAccent.CHAMPAGNE -> AccentTriplet(ChampagneGold, LuminousChampagne, AntiqueBronze)
    ThemeAccent.ROSE_GOLD -> AccentTriplet(RoseGoldPrimary, RoseGoldHighlight, RoseGoldDeep)
    ThemeAccent.VIOLET -> AccentTriplet(VioletPrimary, VioletHighlight, VioletDeep)
}

fun buildHydrogenPalette(isDark: Boolean, accent: ThemeAccent): HydrogenPalette {
    val triplet = accentTriplet(accent)
    return if (isDark) {
        val bg = if (accent == ThemeAccent.VIOLET) Color(0xFF0A0712) else ObsidianBg
        val surface = if (accent == ThemeAccent.VIOLET) Color(0xFF140F20) else ObsidianSurface
        val card = if (accent == ThemeAccent.VIOLET) Color(0xFF1B152A) else ObsidianCard
        val mist = if (accent == ThemeAccent.VIOLET) Color(0xFF241B36) else ObsidianMist
        HydrogenPalette(
            isDark = true,
            accent = accent,
            background = bg,
            surface = surface,
            card = card,
            mist = mist,
            primary = triplet.highlight,
            highlight = triplet.highlight.copy(alpha = 0.92f),
            deepAccent = triplet.primary,
            ink = VideoIvoryText,
            inkSecondary = Color(0xFFCFC6B6),
            inkMuted = Color(0xFF9C9384),
            divider = if (accent == ThemeAccent.VIOLET) Color(0xFF2F2545) else Color(0xFF342D25),
            glassFillTop = card.copy(alpha = 0.82f),
            glassFillBottom = surface.copy(alpha = 0.72f),
            glassBorderTop = triplet.highlight.copy(alpha = 0.42f),
            glassBorderMid = triplet.primary.copy(alpha = 0.28f),
            glassBorderBottom = Color(0x22FFFFFF),
            shadow = Color(0x55000000)
        )
    } else {
        val bg = if (accent == ThemeAccent.VIOLET) Color(0xFFF8F6FC) else WarmIvory
        val surface = if (accent == ThemeAccent.VIOLET) Color(0xFFF0EAF8) else SoftCream
        val card = if (accent == ThemeAccent.VIOLET) Color(0xFFFDFBFF) else AlabasterCard
        val mist = if (accent == ThemeAccent.VIOLET) Color(0xFFE6DCF3) else ParchmentMist
        HydrogenPalette(
            isDark = false,
            accent = accent,
            background = bg,
            surface = surface,
            card = card,
            mist = mist,
            primary = triplet.primary,
            highlight = triplet.highlight,
            deepAccent = triplet.deep,
            ink = CharcoalInk,
            inkSecondary = WarmSlate,
            inkMuted = MutedTaupe,
            divider = if (accent == ThemeAccent.VIOLET) Color(0xFFD6CBE6) else SoftDivider,
            glassFillTop = card.copy(alpha = 0.86f),
            glassFillBottom = Color.White.copy(alpha = 0.72f),
            glassBorderTop = Color.White.copy(alpha = 0.94f),
            glassBorderMid = triplet.primary.copy(alpha = 0.30f),
            glassBorderBottom = Color.White.copy(alpha = 0.56f),
            shadow = if (accent == ThemeAccent.VIOLET) Color(0x1C2B124C) else SoftWarmShadow
        )
    }
}

val IvoryHydrogenPalette = buildHydrogenPalette(isDark = false, accent = ThemeAccent.CHAMPAGNE)
val ObsidianHydrogenPalette = buildHydrogenPalette(isDark = true, accent = ThemeAccent.CHAMPAGNE)

val LocalHydrogenPalette = staticCompositionLocalOf { IvoryHydrogenPalette }
