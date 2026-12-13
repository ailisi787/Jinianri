package com.ailisi.jinianri.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.ailisi.jinianri.ui.liquid.editorialGlassAura
import com.ailisi.jinianri.ui.theme.AppCard
import com.ailisi.jinianri.ui.theme.AppHairline
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow

val LocalBackdrop = compositionLocalOf<Backdrop?> { null }

/**
 * 全应用的环境容器。
 *
 * 底色改为一块安静的暖白纸面：原先的三色环境光斑（紫 / 暖橙 / 蓝的径向渐变）
 * 是「生成式界面」最典型的装饰，把它去掉后，界面只靠排版和细线建立层次。
 * Backdrop 仍然捕获，供底栏与 FAB 的玻璃折射使用。
 */
@Composable
fun GlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(Backdrop) -> Unit,
) {
    val backdrop = rememberLayerBackdrop()
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .editorialGlassAura(primaryColor = primary, tertiaryColor = tertiary)
        )

        // 上层内容：通过 CompositionLocal 注入 backdrop
        CompositionLocalProvider(LocalBackdrop provides backdrop) {
            content(backdrop)
        }
    }
}

/**
 * 液态玻璃药丸/面板容器（Kyant AndroidLiquidGlass 同款效果）：
 * 自带 Lens 物理折射、色散、边缘高光 Highlight 与内阴影 InnerShadow。
 * 适用于搜索栏、胶囊药丸、浮动按钮等。
 */
@Composable
fun LiquidGlassBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    tintColor: Color = Color.White.copy(alpha = 0.78f),
    lensStrength: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = LocalBackdrop.current

    if (backdrop != null) {
        Box(
            modifier = modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        vibrancy()
                        blur(8f.dp.toPx())
                        lens(
                            lensStrength.toPx(),
                            lensStrength.toPx(),
                            chromaticAberration = true
                        )
                    },
                    highlight = {
                        Highlight.Default.copy(alpha = 0.90f)
                    },
                    shadow = {
                        Shadow(alpha = 0.10f)
                    },
                    innerShadow = {
                        InnerShadow(
                            radius = 6f.dp,
                            alpha = 0.22f
                        )
                    },
                    onDrawSurface = {
                        drawRect(tintColor)
                    }
                )
                .clip(shape)
                .then(
                    if (onClick != null) Modifier.clickable(onClick = onClick)
                    else Modifier
                ),
            content = content
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = tintColor,
            border = BorderStroke(0.8.dp, AppHairline),
            onClick = onClick ?: {},
            enabled = onClick != null,
            shadowElevation = 1.dp,
        ) {
            Box(content = content)
        }
    }
}


/**
 * 物理透镜折射卡片（Kyant AndroidLiquidGlass 同款效果）：
 * 凸透镜物理折射（lens）+ 三棱镜色散（chromaticAberration）+ 晶莹边缘高光（Highlight）+ 内阴影（InnerShadow）
 *
 * [glassLift] 是"玻璃提升量"：0 = 静止在页面上，1 = 被拖拽悬空。
 * 提升过程中折射更强、容器更通透、高光与阴影同步增强，形成"玻璃被拿起"的观感。
 */
@Composable
fun CardSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(3.dp),
    containerColor: Color = AppCard,
    borderColor: Color = AppHairline,
    onClick: (() -> Unit)? = null,
    // 内容卡片一律用实色：玻璃只留给底栏、FAB、弹层这些悬浮件。
    // 满屏半透明卡片叠在一起，正是「塑料感」的来源。
    enableGlass: Boolean = false,
    glassLift: Float = 0f,
    glassLiftProvider: (() -> Float)? = null,
    content: @Composable () -> Unit,
) {
    val backdrop = LocalBackdrop.current
    val liftValue: () -> Float = glassLiftProvider ?: { glassLift }

    if (backdrop != null && enableGlass) {
        Box(
            modifier = modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        val lift = liftValue().coerceIn(0f, 1f)
                        vibrancy()
                        blur(lerp(6f, 2f, lift).dp.toPx())
                        lens(
                            lerp(16f, 26f, lift).dp.toPx(),
                            lerp(16f, 28f, lift).dp.toPx(),
                            chromaticAberration = lift > 0.08f
                        )
                    },
                    highlight = {
                        val lift = liftValue().coerceIn(0f, 1f)
                        Highlight.Default.copy(alpha = lerp(0.45f, 0.88f, lift))
                    },
                    shadow = {
                        val lift = liftValue().coerceIn(0f, 1f)
                        Shadow(
                            radius = lerp(16f, 26f, lift).dp,
                            alpha = lerp(0.08f, 0.22f, lift),
                        )
                    },
                    innerShadow = {
                        val lift = liftValue().coerceIn(0f, 1f)
                        InnerShadow(
                            radius = lerp(4f, 8f, lift).dp,
                            alpha = lerp(0.06f, 0.16f, lift),
                        )
                    },
                    onDrawSurface = {
                        val lift = liftValue().coerceIn(0f, 1f)
                        drawRect(AppCard.copy(alpha = lerp(0.84f, 0.34f, lift)))
                    }
                )
                .clip(shape)
                .then(
                    if (onClick != null) Modifier.clickable(onClick = onClick)
                    else Modifier
                )
        ) {
            content()
        }
    } else {
        // 实色卡片：一条细线 + 极浅阴影；拖拽时按提升量抬起来
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(0.8.dp, borderColor),
            onClick = onClick ?: {},
            enabled = onClick != null,
            shadowElevation = 7.dp * liftValue().coerceIn(0f, 1f),
            tonalElevation = 0.dp,
        ) {
            content()
        }
    }
}


