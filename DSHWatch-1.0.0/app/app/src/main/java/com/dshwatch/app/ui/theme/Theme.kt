package com.dshwatch.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// DeepSeek 官方风格：主体黑白，重点淡蓝
private val DeepBlue = Color(0xFF4D6BFE)
private val DeepBlueLight = Color(0xFF7AA2FF)
private val DeepBlueDim = Color(0xFFDCE3FF)

private val LightColors = lightColorScheme(
    primary = DeepBlue,
    onPrimary = Color.White,
    primaryContainer = DeepBlueDim,
    onPrimaryContainer = Color(0xFF10143A),
    secondary = DeepBlueLight,
    onSecondary = Color.White,
    background = Color.White,
    onBackground = Color(0xFF0A0A0A),
    surface = Color.White,
    onSurface = Color(0xFF0A0A0A),
    surfaceVariant = Color(0xFFF2F3F7),
    onSurfaceVariant = Color(0xFF5A5F6E),
    outline = Color(0xFFD9DBE3),
    error = Color(0xFFE5484D),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = DeepBlueLight,
    onPrimary = Color(0xFF0A0A0A),
    primaryContainer = Color(0xFF1B2454),
    onPrimaryContainer = DeepBlueDim,
    secondary = DeepBlueLight,
    onSecondary = Color(0xFF0A0A0A),
    background = Color(0xFF0A0A0A),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF141416),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF1F1F24),
    onSurfaceVariant = Color(0xFF9BA0AE),
    outline = Color(0xFF2E2E34),
    error = Color(0xFFF2555A),
    onError = Color.White
)

@Composable
fun DshWatchTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
