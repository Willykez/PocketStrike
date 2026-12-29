package com.aistudio.pocketstrike.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = AppPalette.DarkAccent,
    onPrimary = Color(0xFF000000),
    secondary = AppPalette.DarkAccent,
    onSecondary = Color(0xFF000000),
    background = AppPalette.DarkBase,
    onBackground = AppPalette.DarkTextPrimary,
    surface = AppPalette.DarkBaseAlt,
    onSurface = AppPalette.DarkTextPrimary,
    surfaceVariant = AppPalette.DarkGlass,
    onSurfaceVariant = AppPalette.DarkTextSecondary,
    surfaceContainerHighest = AppPalette.DarkGlass,
    error = AppPalette.Error,
    onError = Color.White,
    outline = AppPalette.DarkOutline,
)

private val LightColorScheme = lightColorScheme(
    primary = AppPalette.LightAccent,
    onPrimary = Color.White,
    secondary = AppPalette.LightAccent,
    onSecondary = Color.White,
    background = AppPalette.LightBase,
    onBackground = AppPalette.LightTextPrimary,
    surface = AppPalette.LightSurface,
    onSurface = AppPalette.LightTextPrimary,
    surfaceVariant = AppPalette.LightGlass,
    onSurfaceVariant = AppPalette.LightTextSecondary,
    surfaceContainerHighest = AppPalette.LightGlass,
    error = AppPalette.Error,
    onError = Color.White,
    outline = AppPalette.LightBorder,
)

private val PocketStrikeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

enum class AppThemeMode(val id: String, val label: String) {
    DARK("dark", "Dark"),
    LIGHT("light", "Light"),
    SYSTEM("system", "System");

    companion object {
        fun fromId(id: String?): AppThemeMode =
            entries.firstOrNull { it.id == id } ?: DARK
    }
}

@Composable
fun PocketStrikeTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val tokens = if (isDark) GlassTokens.Dark else GlassTokens.Light

    CompositionLocalProvider(LocalGlassTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PocketStrikeTypography,
            shapes = PocketStrikeShapes,
            content = content,
        )
    }
}
