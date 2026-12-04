package com.pacelog.fitness.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.pacelog.fitness.data.ThemeMode

private val DarkPalette = darkColorScheme(
    primary = Color(0xFF43B581),
    onPrimary = Color(0xFF0B0F14),
    primaryContainer = Color(0xFF163529),
    onPrimaryContainer = Color(0xFFA7F3D0),
    background = Color(0xFF0D1218),
    onBackground = Color(0xFFF3F6FA),
    surface = Color(0xFF161E29),
    onSurface = Color(0xFFF3F6FA),
    surfaceVariant = Color(0xFF1E2734),
    onSurfaceVariant = Color(0xFF9AA8B8),
    outline = Color(0xFF283444),
    error = Color(0xFFEF6B6B)
)

private val LightPalette = lightColorScheme(
    primary = Color(0xFF16865B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE3F5EC),
    onPrimaryContainer = Color(0xFF0B4E34),
    background = Color(0xFFF6F8FB),
    onBackground = Color(0xFF141C24),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF141C24),
    surfaceVariant = Color(0xFFEEF2F6),
    onSurfaceVariant = Color(0xFF5D6B7A),
    outline = Color(0xFFE0E6EE),
    error = Color(0xFFC83E3B)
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
    MaterialTheme(
        colorScheme = if (isDark) DarkPalette else LightPalette,
        content = content
    )
}
