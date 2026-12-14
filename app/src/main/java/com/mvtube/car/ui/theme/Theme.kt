package com.mvtube.car.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CarBg = Color(0xFF0B0E14)
val CarSurface = Color(0xFF151B26)
val CarSurfaceVariant = Color(0xFF1F2736)
val CarAccentRed = Color(0xFFFF3B30)
val CarAccentGreen = Color(0xFF00D084)
val CarTextPrimary = Color(0xFFF5F7FA)
val CarTextSecondary = Color(0xFF9AA5B8)

private val CarDarkColorScheme = darkColorScheme(
    primary = CarAccentRed,
    onPrimary = Color.White,
    secondary = CarAccentGreen,
    onSecondary = Color.Black,
    background = CarBg,
    onBackground = CarTextPrimary,
    surface = CarSurface,
    onSurface = CarTextPrimary,
    surfaceVariant = CarSurfaceVariant,
    onSurfaceVariant = CarTextSecondary,
    error = Color(0xFFFF6B6B),
    onError = Color.Black
)

@Composable
fun MVtubeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CarDarkColorScheme,
        content = content
    )
}
