package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF09091A)
val ObsidianSurface = Color(0xFF12122A)
val ObsidianCard = Color(0xFF1B1B3A)
val ObsidianCardElevated = Color(0xFF232347)

val DardeshViolet = Color(0xFF7C3AED)
val DardeshVioletLight = Color(0xFF9D6AF5)
val DardeshVioletDark = Color(0xFF5B21B6)

val DardeshGold = Color(0xFFF59E0B)
val DardeshGoldLight = Color(0xFFFBBF24)

val OnlineGreen = Color(0xFF22C55E)
val AwayAmber = Color(0xFFF59E0B)
val BusyRed = Color(0xFFEF4444)
val InvisibleSlate = Color(0xFF94A3B8)

val MaleBlue = Color(0xFF3B82F6)
val FemalePink = Color(0xFFEC4899)

val LightBg = Color(0xFFF4F6FB)
val LightSurface = Color(0xFFFFFFFF)
val LightCard = Color(0xFFEAEFF8)
val LightTextPrimary = Color(0xFF18182F)
val LightTextSecondary = Color(0xFF475569)

data class AppThemeColors(
    val id: String,
    val label: String,
    val primary: Color,
    val accent: Color,
    val darkBg: Color,
    val darkSurface: Color,
    val lightBg: Color,
    val lightSurface: Color,
)

val DardeshThemePresets = listOf(
    AppThemeColors(
        id = "midnight_neon",
        label = "Midnight Neon",
        primary = Color(0xFF7C3AED),
        accent = Color(0xFFF59E0B),
        darkBg = Color(0xFF09091A),
        darkSurface = Color(0xFF12122A),
        lightBg = Color(0xFFF4F6FB),
        lightSurface = Color(0xFFFFFFFF),
    ),
    AppThemeColors(
        id = "yahoo_classic",
        label = "Yahoo Classic",
        primary = Color(0xFF8B2FC9),
        accent = Color(0xFFFF2D87),
        darkBg = Color(0xFF140424),
        darkSurface = Color(0xFF21093A),
        lightBg = Color(0xFFFAF5FF),
        lightSurface = Color(0xFFFFFFFF),
    ),
    AppThemeColors(
        id = "ocean_breeze",
        label = "Ocean Breeze",
        primary = Color(0xFF0EA5E9),
        accent = Color(0xFF38BDF8),
        darkBg = Color(0xFF051324),
        darkSurface = Color(0xFF0B2038),
        lightBg = Color(0xFFF0F9FF),
        lightSurface = Color(0xFFFFFFFF),
    ),
    AppThemeColors(
        id = "desert_oasis",
        label = "Desert Oasis",
        primary = Color(0xFFD97706),
        accent = Color(0xFFFBBF24),
        darkBg = Color(0xFF181008),
        darkSurface = Color(0xFF261A0D),
        lightBg = Color(0xFFFFFBEB),
        lightSurface = Color(0xFFFFFFFF),
    ),
    AppThemeColors(
        id = "rose_glam",
        label = "Rose Gold",
        primary = Color(0xFFEC4899),
        accent = Color(0xFFF472B6),
        darkBg = Color(0xFF1E0815),
        darkSurface = Color(0xFF2E0F21),
        lightBg = Color(0xFFFFF1F6),
        lightSurface = Color(0xFFFFFFFF),
    ),
    AppThemeColors(
        id = "emerald_heritage",
        label = "Emerald Gold",
        primary = Color(0xFF10B981),
        accent = Color(0xFFFBBF24),
        darkBg = Color(0xFF04140E),
        darkSurface = Color(0xFF082419),
        lightBg = Color(0xFFECFDF5),
        lightSurface = Color(0xFFFFFFFF),
    ),
)
