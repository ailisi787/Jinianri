package com.ailisi.jinianri.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * 展示字体：系统衬线（Noto Serif；中文在带 Noto Serif CJK 的设备上同样生效）。
 *
 * 参考「纸面排版」：大标题、天数、年份用衬线，正文与操作仍用无衬线，
 * 小标签拉开字距，像印刷品的页眉。
 */
val AppSerif = FontFamily.Serif

/** 大数字：衬线 + 等宽数字，倒计时像书页上的页码 */
val AppNumberStyle = TextStyle(
    fontFamily = AppSerif,
    fontWeight = FontWeight.Medium,
    fontFeatureSettings = "tnum",
    letterSpacing = (-0.4).sp,
)

private fun serif(size: Int, lineHeight: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = AppSerif,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = (-0.2).sp,
)

/**
 * 应用字体：display / headline / titleLarge 用衬线，其余保持系统无衬线。
 * labelSmall / labelMedium 拉开字距，作为「页眉小字」使用（配合 [AppMuted]）。
 */
val AppTypography: Typography = Typography().copy(
    displayLarge = serif(64, 66, FontWeight.Medium),
    displayMedium = serif(52, 56, FontWeight.Medium),
    displaySmall = serif(40, 44, FontWeight.Medium),
    headlineLarge = serif(34, 40),
    headlineMedium = serif(28, 34),
    headlineSmall = serif(24, 30),
    titleLarge = serif(21, 27, FontWeight.Medium),
    titleMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp,
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.3.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.8.sp,
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.0.sp,
    ),
)
