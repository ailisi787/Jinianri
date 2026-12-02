package com.ailisi.jinianri.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * 主题配色方案。
 *
 * 色值取自 GitHub 上流行的开源配色项目：
 * Catppuccin Latte（MIT）、Rosé Pine Dawn、Solarized、GitHub Primer、Gruvbox Light、Material 3。
 * [primary] 主色（按钮/选中态/底栏液滴），[tertiary] 辅助色（玻璃背景晕染）。
 */
data class ThemePalette(
    val key: String,
    val name: String,
    val source: String,
    val primary: Color,
    val tertiary: Color,
)

val ThemePalettes: List<ThemePalette> = listOf(
    ThemePalette("clay", "陶土", "纸与墨", AppClayDeep, Color(0xFF8A6A4F)),
    ThemePalette("violet", "原野紫", "Material 3", Color(0xFF6750A4), Color(0xFF8E6F5B)),
    ThemePalette("indigo", "靛蓝", "GitHub Primer", Color(0xFF0969DA), Color(0xFF8250DF)),
    ThemePalette("sky", "晴空蓝", "Catppuccin Latte", Color(0xFF1E66F5), Color(0xFF04A5E5)),
    ThemePalette("teal", "薄荷青", "Catppuccin Latte", Color(0xFF179299), Color(0xFF209FB5)),
    ThemePalette("green", "抹茶绿", "Catppuccin Latte", Color(0xFF40A02B), Color(0xFF179299)),
    ThemePalette("lavender", "薰衣草", "Catppuccin Latte", Color(0xFF7287FD), Color(0xFF8839EF)),
    ThemePalette("pink", "樱花粉", "Catppuccin Latte", Color(0xFFEA76CB), Color(0xFFDC8A78)),
    ThemePalette("peach", "落日橘", "Catppuccin Latte", Color(0xFFFE640B), Color(0xFFDF8E1D)),
    ThemePalette("red", "枫叶红", "Catppuccin Latte", Color(0xFFD20F39), Color(0xFFE64553)),
    ThemePalette("solarized", "深海蓝", "Solarized", Color(0xFF268BD2), Color(0xFFCB4B16)),
    ThemePalette("rosepine", "玫瑰木", "Rosé Pine Dawn", Color(0xFF907AA9), Color(0xFFD7827E)),
    ThemePalette("forest", "松林绿", "Rosé Pine", Color(0xFF286983), Color(0xFF56949F)),
    ThemePalette("amber", "琥珀棕", "Gruvbox Light", Color(0xFFB57614), Color(0xFFAF3A03)),
)

fun paletteOf(key: String?): ThemePalette =
    ThemePalettes.firstOrNull { it.key == key } ?: ThemePalettes.first()

/**
 * 中性底色：暖白纸面 + 暖灰墨色。
 *
 * 之前是偏冷的蓝灰（#F9FAFC / #16191D）配彩色光斑背景，整体更像「生成的界面」。
 * 改成偏暖的中性色后，彩色只剩主题主色和分类小圆点，页面安静下来。
 */
internal val BaseLightColors: ColorScheme = lightColorScheme(
    background = AppPaper,
    onBackground = AppInk,
    surface = AppCard,
    onSurface = AppInk,
    surfaceVariant = AppSoft,
    // 小字号文本要过 WCAG AA（≥4.5:1）：次级文字用 AppMuted（对纸面 5.4:1）
    onSurfaceVariant = AppMuted,
    surfaceContainerLowest = AppCard,
    surfaceContainerLow = AppPaper,
    surfaceContainer = AppSoft,
    surfaceContainerHigh = Color(0xFFECE9E0),
    surfaceContainerHighest = Color(0xFFE4E1D7),
    // 小字也常用 outline：对纸面 4.9:1，过 AA
    outline = Color(0xFF736D64),
    outlineVariant = AppHairline,
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

/**
 * 主色上的文字颜色。
 *
 * 之前固定白色，樱花粉 / 抹茶绿这类浅主色上的白字只有 2–3:1。
 * 按亮度选择白或墨色，14 套配色都能过 AA。
 */
internal fun onColor(background: Color): Color {
    val luminance = background.luminance()
    val whiteContrast = 1.05f / (luminance + 0.05f)
    return if (whiteContrast >= 4.5f) Color.White else Color(0xFF1B1A18)
}

/** 由配色生成完整浅色 ColorScheme：容器色 = 主色向白/黑插值 */
fun schemeFor(palette: ThemePalette): ColorScheme {
    val primary = palette.primary
    val tertiary = palette.tertiary
    val secondary = lerp(primary, tertiary, 0.5f)
    return BaseLightColors.copy(
        primary = primary,
        onPrimary = onColor(primary),
        primaryContainer = lerp(primary, Color.White, 0.87f),
        onPrimaryContainer = lerp(primary, Color.Black, 0.4f),
        secondary = secondary,
        onSecondary = onColor(secondary),
        secondaryContainer = lerp(secondary, Color.White, 0.87f),
        onSecondaryContainer = lerp(secondary, Color.Black, 0.4f),
        tertiary = tertiary,
        onTertiary = onColor(tertiary),
        tertiaryContainer = lerp(tertiary, Color.White, 0.87f),
        onTertiaryContainer = lerp(tertiary, Color.Black, 0.4f),
        surfaceTint = primary,
    )
}
