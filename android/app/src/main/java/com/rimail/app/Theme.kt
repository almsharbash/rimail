package com.rimail.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFFC5221F), onPrimary = Color.White,
    primaryContainer = Color(0xFFF9DEDC), onPrimaryContainer = Color(0xFF410002),
    secondaryContainer = Color(0xFFFCE8E6), onSecondaryContainer = Color(0xFF410002),
    background = Color(0xFFF8F9FC), onBackground = Color(0xFF1F1F1F),
    surface = Color.White, onSurface = Color(0xFF1F1F1F), onSurfaceVariant = Color(0xFF444746),
    surfaceContainer = Color(0xFFF3F4F8), surfaceContainerHigh = Color(0xFFEBEDF3),
    errorContainer = Color(0xFFF9DEDC)
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFFB4AB), onPrimary = Color(0xFF690005),
    primaryContainer = Color(0xFF93000A), onPrimaryContainer = Color(0xFFFFDAD6),
    secondaryContainer = Color(0xFF5C1A17), onSecondaryContainer = Color(0xFFFFDAD6),
    background = Color(0xFF131314), onBackground = Color(0xFFE3E3E3),
    surface = Color(0xFF1E1F20), onSurface = Color(0xFFE3E3E3), onSurfaceVariant = Color(0xFFC4C7C5),
    surfaceContainer = Color(0xFF1E1F20), surfaceContainerHigh = Color(0xFF282A2C),
    errorContainer = Color(0xFF8C1D18)
)

@Composable
fun RimailTheme(mode: Int = 0, content: @Composable () -> Unit) {
    val dark = when (mode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)
}
