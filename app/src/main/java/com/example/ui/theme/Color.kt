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

// Emerald & Brass Accents
val EmeraldPrimary = Color(0xFF1F8A65)
val EmeraldHighlight = Color(0xFF6EE0B8)
val EmeraldDeep = Color(0xFF12573E)

// Sapphire & Silver Accents
val SapphirePrimary = Color(0xFF2E6CC4)
val SapphireHighlight = Color(0xFF8DBBFF)
val SapphireDeep = Color(0xFF1C4585)

// Ocean Visualizer Accents
val OceanPrimary = Color(0xFF2896C9)
val OceanHighlight = Color(0xFF8BE2FF)
val OceanDeep = Color(0xFF0D4E7A)

// Pure OLED Black Canvas
val OledBg = Color(0xFF000000)
val OledSurface = Color(0xFF0A0A0B)
val OledCard = Color(0xFF121214)
val OledMist = Color(0xFF1C1C20)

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

private fun deriveDynamicTriplet(argb: Int?): AccentTriplet {
    if (argb == null) return AccentTriplet(ChampagneGold, LuminousChampagne, AntiqueBronze)
    return deriveCustomTriplet(argb)
}

private fun deriveCustomTriplet(argb: Int): AccentTriplet {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(argb, hsv)
    val hue = hsv[0]
    val rawSat = hsv[1]
    val rawVal = hsv[2]
    // Keep neutral/grayscale picks refined instead of washing out contrast
    if (rawSat < 0.08f) {
        val primary = Color(android.graphics.Color.HSVToColor(floatArrayOf(0f, 0f, rawVal.coerceIn(0.42f, 0.72f))))
        val highlight = Color(android.graphics.Color.HSVToColor(floatArrayOf(0f, 0f, (rawVal + 0.24f).coerceIn(0.76f, 0.94f))))
        val deep = Color(android.graphics.Color.HSVToColor(floatArrayOf(0f, 0f, (rawVal - 0.18f).coerceIn(0.28f, 0.50f))))
        return AccentTriplet(primary, highlight, deep)
    }
    val sat = rawSat.coerceIn(0.22f, 0.92f)
    val primaryVal = rawVal.coerceIn(0.56f, 0.88f)
    val primary = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, primaryVal)))
    val highlight = Color(
        android.graphics.Color.HSVToColor(
            floatArrayOf(hue, (sat * 0.58f).coerceIn(0.16f, 0.62f), (primaryVal + 0.20f).coerceIn(0.84f, 0.98f))
        )
    )
    val deep = Color(
        android.graphics.Color.HSVToColor(
            floatArrayOf(hue, (sat * 1.06f).coerceIn(0.28f, 0.94f), (primaryVal * 0.68f).coerceIn(0.32f, 0.58f))
        )
    )
    return AccentTriplet(primary, highlight, deep)
}

private fun blendToward(base: Color, tint: Color, fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return Color(
        red = base.red + (tint.red - base.red) * f,
        green = base.green + (tint.green - base.green) * f,
        blue = base.blue + (tint.blue - base.blue) * f,
        alpha = base.alpha
    )
}

private fun accentTriplet(
    accent: ThemeAccent,
    dynamicAccentArgb: Int?,
    customAccentArgb: Int?,
    matchAlbumArt: Boolean
): AccentTriplet = when {
    matchAlbumArt && dynamicAccentArgb != null -> deriveCustomTriplet(dynamicAccentArgb)
    customAccentArgb != null -> deriveCustomTriplet(customAccentArgb)
    accent == ThemeAccent.CHAMPAGNE -> AccentTriplet(ChampagneGold, LuminousChampagne, AntiqueBronze)
    accent == ThemeAccent.ROSE_GOLD -> AccentTriplet(RoseGoldPrimary, RoseGoldHighlight, RoseGoldDeep)
    accent == ThemeAccent.VIOLET -> AccentTriplet(VioletPrimary, VioletHighlight, VioletDeep)
    accent == ThemeAccent.EMERALD -> AccentTriplet(EmeraldPrimary, EmeraldHighlight, EmeraldDeep)
    accent == ThemeAccent.SAPPHIRE -> AccentTriplet(SapphirePrimary, SapphireHighlight, SapphireDeep)
    else -> deriveDynamicTriplet(dynamicAccentArgb)
}

fun buildHydrogenPalette(
    isDark: Boolean,
    accent: ThemeAccent,
    isOled: Boolean = false,
    dynamicAccentArgb: Int? = null,
    customAccentArgb: Int? = null,
    matchAlbumArt: Boolean = false
): HydrogenPalette {
    val effectiveCustom = (matchAlbumArt && dynamicAccentArgb != null) || customAccentArgb != null
    val triplet = accentTriplet(accent, dynamicAccentArgb, customAccentArgb, matchAlbumArt)
    return if (isDark) {
        val bg = when {
            isOled -> OledBg
            effectiveCustom -> blendToward(ObsidianBg, triplet.deep, 0.16f)
            accent == ThemeAccent.VIOLET -> Color(0xFF0A0712)
            accent == ThemeAccent.EMERALD -> Color(0xFF06110D)
            accent == ThemeAccent.SAPPHIRE -> Color(0xFF070C17)
            accent == ThemeAccent.DYNAMIC && dynamicAccentArgb != null -> blendToward(ObsidianBg, triplet.deep, 0.18f)
            else -> ObsidianBg
        }
        val surface = when {
            isOled -> OledSurface
            effectiveCustom -> blendToward(ObsidianSurface, triplet.deep, 0.20f)
            accent == ThemeAccent.VIOLET -> Color(0xFF140F20)
            accent == ThemeAccent.EMERALD -> Color(0xFF0D1D17)
            accent == ThemeAccent.SAPPHIRE -> Color(0xFF0E1729)
            accent == ThemeAccent.DYNAMIC && dynamicAccentArgb != null -> blendToward(ObsidianSurface, triplet.deep, 0.22f)
            else -> ObsidianSurface
        }
        val card = when {
            isOled -> OledCard
            effectiveCustom -> blendToward(ObsidianCard, triplet.deep, 0.22f)
            accent == ThemeAccent.VIOLET -> Color(0xFF1B152A)
            accent == ThemeAccent.EMERALD -> Color(0xFF132720)
            accent == ThemeAccent.SAPPHIRE -> Color(0xFF142138)
            accent == ThemeAccent.DYNAMIC && dynamicAccentArgb != null -> blendToward(ObsidianCard, triplet.deep, 0.24f)
            else -> ObsidianCard
        }
        val mist = when {
            isOled -> OledMist
            effectiveCustom -> blendToward(ObsidianMist, triplet.primary, 0.22f)
            accent == ThemeAccent.VIOLET -> Color(0xFF241B36)
            accent == ThemeAccent.EMERALD -> Color(0xFF1A352C)
            accent == ThemeAccent.SAPPHIRE -> Color(0xFF1C2E4C)
            accent == ThemeAccent.DYNAMIC && dynamicAccentArgb != null -> blendToward(ObsidianMist, triplet.primary, 0.24f)
            else -> ObsidianMist
        }
        val divider = when {
            isOled -> Color(0xFF232328)
            effectiveCustom -> blendToward(Color(0xFF342D25), triplet.primary, 0.24f)
            accent == ThemeAccent.VIOLET -> Color(0xFF2F2545)
            accent == ThemeAccent.EMERALD -> Color(0xFF204035)
            accent == ThemeAccent.SAPPHIRE -> Color(0xFF223656)
            accent == ThemeAccent.DYNAMIC && dynamicAccentArgb != null -> blendToward(Color(0xFF342D25), triplet.primary, 0.28f)
            else -> Color(0xFF342D25)
        }
        HydrogenPalette(
            isDark = true,
            accent = accent,
            background = bg,
            surface = surface,
            card = card,
            mist = mist,
            primary = triplet.highlight,
            highlight = triplet.highlight.copy(alpha = 0.94f),
            deepAccent = triplet.primary,
            ink = VideoIvoryText,
            inkSecondary = Color(0xFFD4CCBE),
            inkMuted = Color(0xFF9E9689),
            divider = divider,
            // Slightly more translucent glass so Horizon Dual-Pulse glows visibly underneath buttons & dock
            glassFillTop = card.copy(alpha = if (isOled) 0.80f else 0.72f),
            glassFillBottom = surface.copy(alpha = if (isOled) 0.72f else 0.62f),
            glassBorderTop = triplet.highlight.copy(alpha = 0.44f),
            glassBorderMid = triplet.primary.copy(alpha = 0.28f),
            glassBorderBottom = Color(0x26FFFFFF),
            shadow = Color(0x66000000)
        )
    } else {
        val bg = when {
            effectiveCustom -> blendToward(WarmIvory, triplet.highlight, 0.12f)
            accent == ThemeAccent.VIOLET -> Color(0xFFF8F6FC)
            accent == ThemeAccent.EMERALD -> Color(0xFFF3FAF7)
            accent == ThemeAccent.SAPPHIRE -> Color(0xFFF3F7FD)
            accent == ThemeAccent.DYNAMIC && dynamicAccentArgb != null -> blendToward(WarmIvory, triplet.highlight, 0.14f)
            else -> WarmIvory
        }
        val surface = when {
            effectiveCustom -> blendToward(SoftCream, triplet.highlight, 0.16f)
            accent == ThemeAccent.VIOLET -> Color(0xFFF0EAF8)
            accent == ThemeAccent.EMERALD -> Color(0xFFE5F3ED)
            accent == ThemeAccent.SAPPHIRE -> Color(0xFFE7EFFA)
            accent == ThemeAccent.DYNAMIC && dynamicAccentArgb != null -> blendToward(SoftCream, triplet.highlight, 0.20f)
            else -> SoftCream
        }
        val card = when {
            effectiveCustom -> blendToward(AlabasterCard, triplet.highlight, 0.06f)
            accent == ThemeAccent.VIOLET -> Color(0xFFFDFBFF)
            accent == ThemeAccent.EMERALD -> Color(0xFFFAFEFC)
            accent == ThemeAccent.SAPPHIRE -> Color(0xFFFAFCFF)
            accent == ThemeAccent.DYNAMIC && dynamicAccentArgb != null -> blendToward(AlabasterCard, triplet.highlight, 0.08f)
            else -> AlabasterCard
        }
        val mist = when {
            effectiveCustom -> blendToward(ParchmentMist, triplet.highlight, 0.20f)
            accent == ThemeAccent.VIOLET -> Color(0xFFE6DCF3)
            accent == ThemeAccent.EMERALD -> Color(0xFFD5EAE1)
            accent == ThemeAccent.SAPPHIRE -> Color(0xFFD8E5F6)
            accent == ThemeAccent.DYNAMIC && dynamicAccentArgb != null -> blendToward(ParchmentMist, triplet.highlight, 0.24f)
            else -> ParchmentMist
        }
        val divider = when {
            effectiveCustom -> blendToward(SoftDivider, triplet.primary, 0.16f)
            accent == ThemeAccent.VIOLET -> Color(0xFFD6CBE6)
            accent == ThemeAccent.EMERALD -> Color(0xFFC1DDD1)
            accent == ThemeAccent.SAPPHIRE -> Color(0xFFC5D5EB)
            accent == ThemeAccent.DYNAMIC && dynamicAccentArgb != null -> blendToward(SoftDivider, triplet.primary, 0.18f)
            else -> SoftDivider
        }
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
            divider = divider,
            // Translucent frosted ivory glass so buttons & dock visibly float on top of Horizon Dual-Pulse
            glassFillTop = card.copy(alpha = 0.78f),
            glassFillBottom = Color.White.copy(alpha = 0.62f),
            glassBorderTop = Color.White.copy(alpha = 0.94f),
            glassBorderMid = triplet.primary.copy(alpha = 0.32f),
            glassBorderBottom = Color.White.copy(alpha = 0.52f),
            shadow = when {
                effectiveCustom -> triplet.deep.copy(alpha = 0.12f)
                accent == ThemeAccent.VIOLET -> Color(0x1C2B124C)
                accent == ThemeAccent.EMERALD -> Color(0x1C0E4230)
                accent == ThemeAccent.SAPPHIRE -> Color(0x1C143466)
                else -> SoftWarmShadow
            }
        )
    }
}

val IvoryHydrogenPalette = buildHydrogenPalette(isDark = false, accent = ThemeAccent.CHAMPAGNE)
val ObsidianHydrogenPalette = buildHydrogenPalette(isDark = true, accent = ThemeAccent.CHAMPAGNE)

val LocalHydrogenPalette = staticCompositionLocalOf { IvoryHydrogenPalette }
