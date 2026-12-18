package com.tirth.neumoplay.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class NeumoPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceInset: Color,
    val shadowLight: Color,
    val shadowDark: Color,
    val accent: Color,
    val accentSecondary: Color,
    val accentSoft: Color,
    val onBackground: Color,
    val onSurfaceMuted: Color,
    val borderSubtle: Color,
    val danger: Color,
    val success: Color,
    val playerOverlay: Color
)

val DarkNeumoPalette = NeumoPalette(
    isDark = true,
    background = Color(0xFF1D2129),
    surface = Color(0xFF212630),
    surfaceElevated = Color(0xFF262C37),
    surfaceInset = Color(0xFF171A21),
    shadowLight = Color(0xFF2E3543),
    shadowDark = Color(0xFF0E1015),
    accent = Color(0xFF6C8CFF),
    accentSecondary = Color(0xFF4CE0D2),
    accentSoft = Color(0x336C8CFF),
    onBackground = Color(0xFFECEFF6),
    onSurfaceMuted = Color(0xFF8B94A8),
    borderSubtle = Color(0x18FFFFFF),
    danger = Color(0xFFFF6B81),
    success = Color(0xFF4CE0B3),
    playerOverlay = Color(0xCC191D24)
)

val LightNeumoPalette = NeumoPalette(
    isDark = false,
    background = Color(0xFFE6EAF2),
    surface = Color(0xFFE6EAF2),
    surfaceElevated = Color(0xFFEDF1F8),
    surfaceInset = Color(0xFFD9DFE9),
    shadowLight = Color(0xFFFFFFFF),
    shadowDark = Color(0xFFB8C0D0),
    accent = Color(0xFF5374FA),
    accentSecondary = Color(0xFF1EB8AA),
    accentSoft = Color(0x285374FA),
    onBackground = Color(0xFF232936),
    onSurfaceMuted = Color(0xFF6B758A),
    borderSubtle = Color(0x22000000),
    danger = Color(0xFFE04862),
    success = Color(0xFF1BA980),
    playerOverlay = Color(0xD8E6EAF2)
)

val LocalNeumoPalette = staticCompositionLocalOf { DarkNeumoPalette }

object NeumoTheme {
    val colors: NeumoPalette
        @Composable get() = LocalNeumoPalette.current
}

@Composable
fun NeumoPlayTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkNeumoPalette else LightNeumoPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            secondary = palette.accentSecondary,
            background = palette.background,
            surface = palette.surface,
            onPrimary = Color.White,
            onBackground = palette.onBackground,
            onSurface = palette.onBackground,
            error = palette.danger
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            secondary = palette.accentSecondary,
            background = palette.background,
            surface = palette.surface,
            onPrimary = Color.White,
            onBackground = palette.onBackground,
            onSurface = palette.onBackground,
            error = palette.danger
        )
    }

    CompositionLocalProvider(LocalNeumoPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
