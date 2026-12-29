package com.aistudio.pocketstrike.ui.theme

import androidx.compose.ui.graphics.Color

object AppPalette {
    // Dark mode (Pure OLED Black & White Glass)
    val DarkBase = Color(0xFF000000)
    val DarkBaseAlt = Color(0xFF09090B)
    val DarkGlass = Color(0xFF141417)
    val DarkAccent = Color(0xFFFFFFFF)
    val DarkAccentPressed = Color(0xFFD4D4D8)
    val DarkTextPrimary = Color(0xFFFFFFFF)
    val DarkTextSecondary = Color(0xFFA1A1AA)
    val DarkOutline = Color(0xFF27272A)

    // Light mode
    val LightBase = Color(0xFFFAFAFC)
    val LightSurface = Color(0xFFFFFFFF)
    val LightGlass = Color(0xFFF1F2F6)
    val LightAccent = Color(0xFF2979FF)
    val LightAccentPressed = Color(0xFF1565C0)
    val LightTextPrimary = Color(0xFF16181D)
    val LightTextSecondary = Color(0xFF5F6368)
    val LightBorder = Color(0xFFE2E4E9)

    // Shared states
    val Error = Color(0xFFFF5252)
    val Warning = Color(0xFFFFB300)
    val Emerald = Color(0xFF10B981)
    val YouTubeRed = Color(0xFFFF0000)
    val PurpleAccent = Color(0xFFE040FB)
    val TealAccent = Color(0xFF64FFDA)
    val Teal = Color(0xFF009688)

    // Terminal-style surface used by agent run timeline & tool inspector
    val TerminalDark = Color(0xFF09090B)
    val TerminalLight = Color(0xFFF2F4F7)
}
