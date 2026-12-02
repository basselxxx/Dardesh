package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val DardeshShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DardeshTheme(
    darkTheme: Boolean = true,
    presetId: String = "midnight_neon",
    content: @Composable () -> Unit,
) {
    val preset = DardeshThemePresets.firstOrNull { it.id == presetId }
        ?: DardeshThemePresets.first()

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = preset.primary,
            onPrimary = Color.White,
            primaryContainer = preset.primary.copy(alpha = 0.22f),
            onPrimaryContainer = Color.White,
            secondary = preset.accent,
            onSecondary = Color(0xFF141218),
            secondaryContainer = preset.accent.copy(alpha = 0.2f),
            onSecondaryContainer = preset.accent,
            background = preset.darkBg,
            onBackground = Color(0xFFE2E8F0),
            surface = preset.darkSurface,
            onSurface = Color(0xFFE2E8F0),
            surfaceVariant = preset.darkSurface.copy(alpha = 0.85f),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color.White.copy(alpha = 0.14f),
            error = BusyRed,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = preset.primary,
            onPrimary = Color.White,
            primaryContainer = preset.primary.copy(alpha = 0.14f),
            onPrimaryContainer = Color(0xFF18182F),
            secondary = preset.accent,
            onSecondary = Color(0xFF18182F),
            secondaryContainer = preset.accent.copy(alpha = 0.18f),
            onSecondaryContainer = Color(0xFF18182F),
            background = preset.lightBg,
            onBackground = LightTextPrimary,
            surface = preset.lightSurface,
            onSurface = LightTextPrimary,
            surfaceVariant = Color(0xFFEAEFF8),
            onSurfaceVariant = LightTextSecondary,
            outline = Color.Black.copy(alpha = 0.12f),
            error = BusyRed,
            onError = Color.White,
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DardeshTypography,
        shapes = DardeshShapes,
        content = content,
    )
}
