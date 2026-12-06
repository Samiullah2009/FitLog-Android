package com.pacelog.fitness.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.pacelog.fitness.data.DarkPaletteStyle
import com.pacelog.fitness.data.ThemeMode

@Immutable
data class GlassPalette(
    val isDark: Boolean,
    val darkPaletteStyle: DarkPaletteStyle,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassBorderStart: Color,
    val glassBorderEnd: Color,
    val liquidHighlight: Color,
    val liquidGlow: Color,
    val heroGradStart: Color,
    val heroGradEnd: Color,
    val innerWellBg: Color,
    val accentColor: Color,
    val accentSoftBg: Color
)

val LocalIsDarkTheme = staticCompositionLocalOf { true }
val LocalGlassPalette = staticCompositionLocalOf {
    GlassPalette(
        isDark = true,
        darkPaletteStyle = DarkPaletteStyle.OBSIDIAN_EMERALD,
        glassFillTop = Color(0xEA18283C),
        glassFillBottom = Color(0xD80C1522),
        glassBorderStart = Color(0x62FFFFFF),
        glassBorderEnd = Color(0x282EE5A8),
        liquidHighlight = Color(0x22FFFFFF),
        liquidGlow = Color(0x2610B981),
        heroGradStart = Color(0xFF0E9F6E),
        heroGradEnd = Color(0xFF06563D),
        innerWellBg = Color(0xFF172537),
        accentColor = Color(0xFF2EE5A8),
        accentSoftBg = Color(0xFF102E23)
    )
}

object FitColors {
    val EmeraldHero = Color(0xFF0E9F6E)
    val EmeraldHeroDark = Color(0xFF0B7A54)
    val EmeraldSoft = Color(0xFFE6F8F1)
    val EmeraldSoftDark = Color(0xFF102E23)
    val EmeraldInk = Color(0xFF065F46)

    val BlueOutdoor = Color(0xFF2563EB)
    val BlueSoft = Color(0xFFEFF6FF)
    val BlueSoftDark = Color(0xFF13223D)
    val BlueInk = Color(0xFF1E40AF)

    val AmberGym = Color(0xFFD97706)
    val AmberSoft = Color(0xFFFFF7ED)
    val AmberSoftDark = Color(0xFF332010)
    val AmberInk = Color(0xFF9A3412)

    val VioletAccent = Color(0xFF7C3AED)
    val VioletSoft = Color(0xFFF5F3FF)
    val VioletSoftDark = Color(0xFF23193D)
    val VioletInk = Color(0xFF5B21B6)

    val RoseTest = Color(0xFFDC2626)
    val RoseSoft = Color(0xFFFEF2F2)
    val RoseSoftDark = Color(0xFF361518)
    val RoseInk = Color(0xFF991B1B)

    val CyanAccent = Color(0xFF0EA5E9)
    val CyanSoftDark = Color(0xFF0C2638)

    val SlateSoft = Color(0xFFF1F5F9)
    val SlateSoftDark = Color(0xFF1B2738)
}

private val ObsidianEmeraldScheme = darkColorScheme(
    primary = Color(0xFF2EE5A8),
    onPrimary = Color(0xFF042217),
    primaryContainer = Color(0xFF103629),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF091B34),
    tertiary = Color(0xFFFBBF24),
    background = Color(0xFF070C14),
    onBackground = Color(0xFFF3F7FC),
    surface = Color(0xFF111B29),
    onSurface = Color(0xFFF3F7FC),
    surfaceVariant = Color(0xFF182538),
    onSurfaceVariant = Color(0xFF9FB0C6),
    outline = Color(0xFF26374F),
    error = Color(0xFFF87171)
)

private val MidnightSapphireScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF061E2E),
    primaryContainer = Color(0xFF0F2D4A),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = Color(0xFF818CF8),
    onSecondary = Color(0xFF101438),
    tertiary = Color(0xFF34D399),
    background = Color(0xFF050A16),
    onBackground = Color(0xFFF0F6FF),
    surface = Color(0xFF0E1830),
    onSurface = Color(0xFFF0F6FF),
    surfaceVariant = Color(0xFF172646),
    onSurfaceVariant = Color(0xFFA3B8D7),
    outline = Color(0xFF253B63),
    error = Color(0xFFF87171)
)

private val AmoledBlackScheme = darkColorScheme(
    primary = Color(0xFF10B981),
    onPrimary = Color(0xFF021C13),
    primaryContainer = Color(0xFF0A2B1F),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF051C2B),
    tertiary = Color(0xFFF59E0B),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF090D12),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF121820),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF1F2933),
    error = Color(0xFFF87171)
)

private val NordicSlateScheme = darkColorScheme(
    primary = Color(0xFFA78BFA),
    onPrimary = Color(0xFF1B0B3B),
    primaryContainer = Color(0xFF241B3E),
    onPrimaryContainer = Color(0xFFDDD6FE),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF042217),
    tertiary = Color(0xFFFBBF24),
    background = Color(0xFF0D1018),
    onBackground = Color(0xFFF4F6FB),
    surface = Color(0xFF161B26),
    onSurface = Color(0xFFF4F6FB),
    surfaceVariant = Color(0xFF202736),
    onSurfaceVariant = Color(0xFFA4B0C4),
    outline = Color(0xFF2F374B),
    error = Color(0xFFFCA5A5)
)

private val LightPalette = lightColorScheme(
    primary = Color(0xFF0D9D6B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE3F7EF),
    onPrimaryContainer = Color(0xFF065F46),
    secondary = Color(0xFF2563EB),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFFD97706),
    background = Color(0xFFECF2F9),
    onBackground = Color(0xFF0B1322),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0B1322),
    surfaceVariant = Color(0xFFE5EEF8),
    onSurfaceVariant = Color(0xFF516075),
    outline = Color(0xFFD0DCEB),
    error = Color(0xFFDC2626)
)

fun darkColorSchemeFor(style: DarkPaletteStyle): ColorScheme = when (style) {
    DarkPaletteStyle.OBSIDIAN_EMERALD -> ObsidianEmeraldScheme
    DarkPaletteStyle.MIDNIGHT_SAPPHIRE -> MidnightSapphireScheme
    DarkPaletteStyle.AMOLED_BLACK -> AmoledBlackScheme
    DarkPaletteStyle.NORDIC_SLATE -> NordicSlateScheme
}

fun darkPreviewSwatches(style: DarkPaletteStyle): List<Color> = when (style) {
    DarkPaletteStyle.OBSIDIAN_EMERALD -> listOf(Color(0xFF070C14), Color(0xFF2EE5A8), Color(0xFF60A5FA))
    DarkPaletteStyle.MIDNIGHT_SAPPHIRE -> listOf(Color(0xFF050A16), Color(0xFF38BDF8), Color(0xFF818CF8))
    DarkPaletteStyle.AMOLED_BLACK -> listOf(Color(0xFF000000), Color(0xFF10B981), Color(0xFFF59E0B))
    DarkPaletteStyle.NORDIC_SLATE -> listOf(Color(0xFF0D1018), Color(0xFFA78BFA), Color(0xFF34D399))
}

private fun glassPaletteFor(isDark: Boolean, style: DarkPaletteStyle): GlassPalette {
    if (!isDark) {
        return GlassPalette(
            isDark = false,
            darkPaletteStyle = style,
            glassFillTop = Color(0xFAFFFFFF),
            glassFillBottom = Color(0xECF1F6FD),
            glassBorderStart = Color(0xFFFFFFFF),
            glassBorderEnd = Color(0xFFB5CBE4),
            liquidHighlight = Color(0x66FFFFFF),
            liquidGlow = Color(0x1E0D9D6B),
            heroGradStart = Color(0xFF0D9D6B),
            heroGradEnd = Color(0xFF076D4A),
            innerWellBg = Color(0xFFEAF1FA),
            accentColor = Color(0xFF0D9D6B),
            accentSoftBg = Color(0xFFE3F7EF)
        )
    }
    return when (style) {
        DarkPaletteStyle.OBSIDIAN_EMERALD -> GlassPalette(
            isDark = true,
            darkPaletteStyle = style,
            glassFillTop = Color(0xEC1A293D),
            glassFillBottom = Color(0xDE0D1624),
            glassBorderStart = Color(0x5EFFFFFF),
            glassBorderEnd = Color(0x2A2EE5A8),
            liquidHighlight = Color(0x20FFFFFF),
            liquidGlow = Color(0x2810B981),
            heroGradStart = Color(0xFF10B981),
            heroGradEnd = Color(0xFF06563D),
            innerWellBg = Color(0xFF172537),
            accentColor = Color(0xFF2EE5A8),
            accentSoftBg = Color(0xFF102E23)
        )
        DarkPaletteStyle.MIDNIGHT_SAPPHIRE -> GlassPalette(
            isDark = true,
            darkPaletteStyle = style,
            glassFillTop = Color(0xEC162849),
            glassFillBottom = Color(0xDE0B152C),
            glassBorderStart = Color(0x6093C5FD),
            glassBorderEnd = Color(0x2E38BDF8),
            liquidHighlight = Color(0x2493C5FD),
            liquidGlow = Color(0x2A38BDF8),
            heroGradStart = Color(0xFF0EA5E9),
            heroGradEnd = Color(0xFF1E3A8A),
            innerWellBg = Color(0xFF162749),
            accentColor = Color(0xFF38BDF8),
            accentSoftBg = Color(0xFF0C2638)
        )
        DarkPaletteStyle.AMOLED_BLACK -> GlassPalette(
            isDark = true,
            darkPaletteStyle = style,
            glassFillTop = Color(0xF4121821),
            glassFillBottom = Color(0xF006080B),
            glassBorderStart = Color(0x4CFFFFFF),
            glassBorderEnd = Color(0x2810B981),
            liquidHighlight = Color(0x18FFFFFF),
            liquidGlow = Color(0x2210B981),
            heroGradStart = Color(0xFF059669),
            heroGradEnd = Color(0xFF064E3B),
            innerWellBg = Color(0xFF121820),
            accentColor = Color(0xFF10B981),
            accentSoftBg = Color(0xFF0A2B1F)
        )
        DarkPaletteStyle.NORDIC_SLATE -> GlassPalette(
            isDark = true,
            darkPaletteStyle = style,
            glassFillTop = Color(0xEC22293B),
            glassFillBottom = Color(0xDE151A26),
            glassBorderStart = Color(0x5CFFFFFF),
            glassBorderEnd = Color(0x2EA78BFA),
            liquidHighlight = Color(0x22C4B5FD),
            liquidGlow = Color(0x28A78BFA),
            heroGradStart = Color(0xFF8B5CF6),
            heroGradEnd = Color(0xFF4C1D95),
            innerWellBg = Color(0xFF202736),
            accentColor = Color(0xFFA78BFA),
            accentSoftBg = Color(0xFF241B3E)
        )
    }
}

@Composable
fun PaceLogTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    darkPaletteStyle: DarkPaletteStyle = DarkPaletteStyle.OBSIDIAN_EMERALD,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val glass = glassPaletteFor(isDark, darkPaletteStyle)
    val scheme = if (isDark) darkColorSchemeFor(darkPaletteStyle) else LightPalette

    CompositionLocalProvider(
        LocalIsDarkTheme provides isDark,
        LocalGlassPalette provides glass
    ) {
        MaterialTheme(
            colorScheme = scheme,
            content = content
        )
    }
}
