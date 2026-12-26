package com.rimail.calendar

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF1A5FB4), onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E6FB), onPrimaryContainer = Color(0xFF001C3B),
    secondaryContainer = Color(0xFFE3ECF9), onSecondaryContainer = Color(0xFF001C3B),
    background = Color(0xFFF8F9FC), onBackground = Color(0xFF1F1F1F),
    surface = Color.White, onSurface = Color(0xFF1F1F1F), onSurfaceVariant = Color(0xFF444746),
    surfaceContainer = Color(0xFFF3F4F8), surfaceContainerHigh = Color(0xFFEBEDF3)
)

private val Dark = darkColorScheme(
    primary = Color(0xFFA8C8FF), onPrimary = Color(0xFF00315E),
    primaryContainer = Color(0xFF0B4A8A), onPrimaryContainer = Color(0xFFD6E3FF),
    secondaryContainer = Color(0xFF1B3556), onSecondaryContainer = Color(0xFFD6E3FF),
    background = Color(0xFF131314), onBackground = Color(0xFFE3E3E3),
    surface = Color(0xFF1E1F20), onSurface = Color(0xFFE3E3E3), onSurfaceVariant = Color(0xFFC4C7C5),
    surfaceContainer = Color(0xFF1E1F20), surfaceContainerHigh = Color(0xFF282A2C)
)

@Composable
fun CalTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}

val EV_COLORS = listOf(
    0xFF1A73E8, 0xFFD93025, 0xFF188038, 0xFFF9AB00, 0xFF9334E6, 0xFFE8710A,
    0xFF129EAF, 0xFFE52592, 0xFF5F6368, 0xFF795548, 0xFF3F51B5, 0xFF00897B
).map { Color(it) }
