package com.aistudio.pocketstrike.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class GlassTokens(
    val glassColor: Color,
    val glassBorder: Color,
    val radiusSm: Dp = 10.dp,
    val radiusMd: Dp = 14.dp,
    val radiusLg: Dp = 20.dp,
    val accent: Color,
    val accentPressed: Color,
    val onAccent: Color,
    val textSecondary: Color,
    val terminalSurface: Color,
    val isDark: Boolean,
) {
    companion object {
        val Dark = GlassTokens(
            glassColor = Color.White.copy(alpha = 0.07f),
            glassBorder = Color.White.copy(alpha = 0.15f),
            accent = AppPalette.DarkAccent,
            accentPressed = AppPalette.DarkAccentPressed,
            onAccent = Color(0xFF000000),
            textSecondary = AppPalette.DarkTextSecondary,
            terminalSurface = AppPalette.TerminalDark,
            isDark = true,
        )

        val Light = GlassTokens(
            glassColor = AppPalette.LightSurface.copy(alpha = 0.85f),
            glassBorder = AppPalette.LightBorder.copy(alpha = 0.9f),
            accent = AppPalette.LightAccent,
            accentPressed = AppPalette.LightAccentPressed,
            onAccent = Color.White,
            textSecondary = AppPalette.LightTextSecondary,
            terminalSurface = AppPalette.TerminalLight,
            isDark = false,
        )
    }
}

val LocalGlassTokens = staticCompositionLocalOf { GlassTokens.Dark }

val glassTokens: GlassTokens
    @Composable get() = LocalGlassTokens.current
