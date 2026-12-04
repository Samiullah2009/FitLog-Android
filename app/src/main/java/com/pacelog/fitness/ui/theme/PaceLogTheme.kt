package com.pacelog.fitness.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.pacelog.fitness.data.ThemeMode

val LocalIsDarkTheme = staticCompositionLocalOf { false }

object FitColors {
    // Solid opaque vibrant accent surfaces (zero alpha overdraw for 2GB phones)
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

    val SlateSoft = Color(0xFFF1F5F9)
    val SlateSoftDark = Color(0xFF1B2738)
}

private val DarkPalette = darkColorScheme(
    primary = Color(0xFF2DD49F),
    onPrimary = Color(0xFF071A12),
    primaryContainer = Color(0xFF12382A),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF0B192E),
    tertiary = Color(0xFFFBBF24),
    background = Color(0xFF0B111A),
    onBackground = Color(0xFFF3F7FC),
    surface = Color(0xFF141D2B),
    onSurface = Color(0xFFF3F7FC),
    surfaceVariant = Color(0xFF1B2738),
    onSurfaceVariant = Color(0xFF9FB0C4),
    outline = Color(0xFF243347),
    error = Color(0xFFF87171)
)

private val LightPalette = lightColorScheme(
    primary = Color(0xFF0E9F6E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6F8F1),
    onPrimaryContainer = Color(0xFF065F46),
    secondary = Color(0xFF2563EB),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFFD97706),
    background = Color(0xFFF3F6FB),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFEEF3F9),
    onSurfaceVariant = Color(0xFF5A6778),
    outline = Color(0xFFDCE4EE),
    error = Color(0xFFDC2626)
)

@Composable
fun PaceLogTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    CompositionLocalProvider(LocalIsDarkTheme provides isDark) {
        MaterialTheme(
            colorScheme = if (isDark) DarkPalette else LightPalette,
            content = content
        )
    }
}
