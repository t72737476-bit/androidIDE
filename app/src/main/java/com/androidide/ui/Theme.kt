package com.androidide.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val IdeBackground = Color(0xFF0B0E14)
val IdeSurface = Color(0xFF141922)
val IdeSurfaceVariant = Color(0xFF1C2330)
val IdePrimary = Color(0xFF4F8CFF)
val IdeSuccess = Color(0xFF35D0A0)
val IdeRunning = Color(0xFFFFB454)
val IdeError = Color(0xFFFF5C5C)
val IdeOnSurface = Color(0xFFE8ECF1)

private val DarkColors = darkColorScheme(
    primary = IdePrimary,
    secondary = IdeSuccess,
    tertiary = IdeRunning,
    error = IdeError,
    background = IdeBackground,
    surface = IdeSurface,
    surfaceVariant = IdeSurfaceVariant,
    onPrimary = Color.White,
    onBackground = IdeOnSurface,
    onSurface = IdeOnSurface
)

@Composable
fun AndroidIDETheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
