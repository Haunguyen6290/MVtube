package com.mvtube.car.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import com.mvtube.car.R

val CarBg = Color(0xFF0B0E14)
val CarSurface = Color(0xFF151B26)
val CarSurfaceVariant = Color(0xFF1F2736)
val CarAccentRed = Color(0xFFFF3B30)
val CarAccentGreen = Color(0xFF00D084)
val CarTextPrimary = Color(0xFFF5F7FA)
val CarTextSecondary = Color(0xFF9AA5B8)

// Official YouTube standard Roboto font family with full Vietnamese glyph support
val YouTubeRobotoFamily = FontFamily(
    Font(R.font.roboto_regular, FontWeight.Normal),
    Font(R.font.roboto_medium, FontWeight.Medium),
    Font(R.font.roboto_bold, FontWeight.SemiBold),
    Font(R.font.roboto_bold, FontWeight.Bold),
    Font(R.font.roboto_bold, FontWeight.ExtraBold)
)

private val BaseTypography = Typography()

val YouTubeTypography = Typography(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = YouTubeRobotoFamily),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = YouTubeRobotoFamily),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = YouTubeRobotoFamily),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = YouTubeRobotoFamily),
    headlineMedium = BaseTypography.headlineMedium.copy(fontFamily = YouTubeRobotoFamily),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = YouTubeRobotoFamily),
    titleLarge = BaseTypography.titleLarge.copy(fontFamily = YouTubeRobotoFamily),
    titleMedium = BaseTypography.titleMedium.copy(fontFamily = YouTubeRobotoFamily),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = YouTubeRobotoFamily),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = YouTubeRobotoFamily),
    bodyMedium = BaseTypography.bodyMedium.copy(fontFamily = YouTubeRobotoFamily),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = YouTubeRobotoFamily),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = YouTubeRobotoFamily),
    labelMedium = BaseTypography.labelMedium.copy(fontFamily = YouTubeRobotoFamily),
    labelSmall = BaseTypography.labelSmall.copy(fontFamily = YouTubeRobotoFamily)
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
    val currentDensity = LocalDensity.current
    // Normalize extreme OEM Car Box fontScale so text stays balanced across all car screens
    val normalizedDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale.coerceIn(0.92f, 1.08f)
    )
    CompositionLocalProvider(LocalDensity provides normalizedDensity) {
        MaterialTheme(
            colorScheme = CarDarkColorScheme,
            typography = YouTubeTypography,
            content = content
        )
    }
}
