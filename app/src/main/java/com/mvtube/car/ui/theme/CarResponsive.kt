package com.mvtube.car.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class CarScreenClass {
    COMPACT,   // Màn 7-8 inch, màn độ phân giải thấp hoặc đang chia đôi màn hình
    STANDARD,  // Màn 9-10 inch phổ biến (1024x600, 1280x720)
    ULTRAWIDE  // Màn dài / 12.3 inch+ / 2K / màn siêu rộng (1920x720, 2000x1200)
}

@Immutable
data class CarDimens(
    val screenClass: CarScreenClass,
    val railWidth: Dp,
    val brandSize: Dp,
    val railIconSize: Dp,
    val railLabelSize: TextUnit,
    val micButtonSize: Dp,
    val contentPaddingH: Dp,
    val contentPaddingV: Dp,
    val gridMinCardWidth: Dp,
    val gridSpacing: Dp,
    val cardPadding: Dp,
    val cardTitleSize: TextUnit,
    val cardSubtitleSize: TextUnit,
    val chipFontSize: TextUnit,
    val chipPadH: Dp,
    val chipPadV: Dp,
    val playerTitleSize: TextUnit,
    val playButtonSize: Dp,
    val playIconSize: Dp,
    val transportBtnSize: Dp,
    val transportIconSize: Dp,
    val showUpNextSidebar: Boolean,
    val playerWeight: Float,
    val upNextWeight: Float
)

fun computeCarDimens(maxWidth: Dp, maxHeight: Dp): CarDimens {
    return when {
        maxWidth < 720.dp || maxHeight < 430.dp -> CarDimens(
            screenClass = CarScreenClass.COMPACT,
            railWidth = 76.dp,
            brandSize = 38.dp,
            railIconSize = 20.dp,
            railLabelSize = 10.sp,
            micButtonSize = 44.dp,
            contentPaddingH = 10.dp,
            contentPaddingV = 8.dp,
            gridMinCardWidth = 185.dp,
            gridSpacing = 10.dp,
            cardPadding = 9.dp,
            cardTitleSize = 13.sp,
            cardSubtitleSize = 11.sp,
            chipFontSize = 13.sp,
            chipPadH = 12.dp,
            chipPadV = 7.dp,
            playerTitleSize = 14.sp,
            playButtonSize = 48.dp,
            playIconSize = 30.dp,
            transportBtnSize = 40.dp,
            transportIconSize = 24.dp,
            showUpNextSidebar = maxWidth >= 680.dp,
            playerWeight = 1.6f,
            upNextWeight = 1f
        )

        maxWidth >= 1060.dp -> CarDimens(
            screenClass = CarScreenClass.ULTRAWIDE,
            railWidth = 96.dp,
            brandSize = 48.dp,
            railIconSize = 24.dp,
            railLabelSize = 12.sp,
            micButtonSize = 54.dp,
            contentPaddingH = 20.dp,
            contentPaddingV = 14.dp,
            gridMinCardWidth = 250.dp,
            gridSpacing = 16.dp,
            cardPadding = 12.dp,
            cardTitleSize = 15.sp,
            cardSubtitleSize = 13.sp,
            chipFontSize = 15.sp,
            chipPadH = 16.dp,
            chipPadV = 10.dp,
            playerTitleSize = 18.sp,
            playButtonSize = 62.dp,
            playIconSize = 36.dp,
            transportBtnSize = 50.dp,
            transportIconSize = 32.dp,
            showUpNextSidebar = true,
            playerWeight = 2.0f,
            upNextWeight = 0.95f
        )

        else -> standardCarDimens()
    }
}

fun standardCarDimens() = CarDimens(
    screenClass = CarScreenClass.STANDARD,
    railWidth = 86.dp,
    brandSize = 44.dp,
    railIconSize = 22.dp,
    railLabelSize = 11.sp,
    micButtonSize = 50.dp,
    contentPaddingH = 16.dp,
    contentPaddingV = 12.dp,
    gridMinCardWidth = 220.dp,
    gridSpacing = 14.dp,
    cardPadding = 11.dp,
    cardTitleSize = 14.sp,
    cardSubtitleSize = 12.sp,
    chipFontSize = 14.sp,
    chipPadH = 14.dp,
    chipPadV = 9.dp,
    playerTitleSize = 16.sp,
    playButtonSize = 56.dp,
    playIconSize = 34.dp,
    transportBtnSize = 46.dp,
    transportIconSize = 28.dp,
    showUpNextSidebar = true,
    playerWeight = 1.7f,
    upNextWeight = 1f
)

val LocalCarDimens = staticCompositionLocalOf { standardCarDimens() }
