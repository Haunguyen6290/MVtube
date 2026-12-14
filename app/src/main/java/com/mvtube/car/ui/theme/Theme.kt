package com.mvtube.car.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp

val CarBg = Color(0xFF0B0E14)
val CarSurface = Color(0xFF151B26)
val CarSurfaceVariant = Color(0xFF1F2736)
val CarAccentRed = Color(0xFFFF3B30)
val CarAccentGreen = Color(0xFF00D084)
val CarTextPrimary = Color(0xFFF5F7FA)
val CarTextSecondary = Color(0xFF9AA5B8)

// Android 13-16 native SansSerif IS Google's official Roboto tuned for Skia, with tight 0.sp spacing like YouTube
private val BaseTypography = Typography()

val YouTubeTypography = Typography(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp),
    headlineMedium = BaseTypography.headlineMedium.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp),
    titleLarge = BaseTypography.titleLarge.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp),
    titleMedium = BaseTypography.titleMedium.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp),
    bodyMedium = BaseTypography.bodyMedium.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp),
    labelMedium = BaseTypography.labelMedium.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp),
    labelSmall = BaseTypography.labelSmall.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp)
)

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
        typography = YouTubeTypography,
        content = content
    )
}
