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
    background = Color(0xFF0B0F14),
    onBackground = Color(0xFFF5F7FA),
    surface = Color(0xFF151C25),
    onSurface = Color(0xFFF5F7FA),
    surfaceVariant = Color(0xFF151C25),
    onSurfaceVariant = Color(0xFF9AA6B2),
    outline = Color(0xFF232D3B)
)

private val LightPalette = lightColorScheme(
    primary = Color(0xFF16865B),
    onPrimary = Color(0xFFFFFFFF),
    background = Color(0xFFF5F7FA),
    onBackground = Color(0xFF18212B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF18212B),
    surfaceVariant = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFF687585),
    outline = Color(0xFFE2E8F0)
)

@Composable
fun PaceLogTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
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
