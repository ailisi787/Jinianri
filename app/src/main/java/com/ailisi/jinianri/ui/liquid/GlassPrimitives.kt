package com.ailisi.jinianri.ui.liquid

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import com.ailisi.jinianri.ui.theme.AppCard
import com.ailisi.jinianri.ui.theme.AppHairline
import com.ailisi.jinianri.ui.theme.AppInk
import com.ailisi.jinianri.ui.theme.AppPaper
import com.ailisi.jinianri.ui.theme.AppSoft
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import com.kyant.shapes.Capsule
import kotlin.math.roundToInt

/**
 * 玻璃光学与弹簧规范，严格按 bilalgursen/liquid-glass（MIT）参数
 * 映射到底层 io.github.kyant0:backdrop 原生渲染引擎：
 * - `PRESS = { omega: 16, zeta: 0.6 }` -> `spring(dampingRatio = 0.6f, stiffness = 420f)`
 * - `DRAG = { omega: 20, zeta: 0.58 }` -> `spring(dampingRatio = 0.58f, stiffness = 480f)`
 * - `GlassButton`：clear / tinted 两种材质，按压微胀 + 镜面高光与透镜折射联动
 * - `GlassDialog`：26dp 高圆角 + 柔和描边高光 + 纸白半透表面
 */
object LiquidGlassTokens {
    val PressSpring = spring<Float>(dampingRatio = 0.6f, stiffness = 420f)
    val SwitchSpring = spring<Float>(dampingRatio = 0.58f, stiffness = 480f)
    val ToolbarShape = RoundedCornerShape(20.dp)
    val DialogShape = RoundedCornerShape(26.dp)
    val FabShape = RoundedCornerShape(20.dp)
    val PillButtonShape = Capsule()
}

enum class GlassButtonMaterial {
    Clear,
    Tinted,
}

/**
 * 对应 bilalgursen/liquid-glass `layout.md`（"Give clear glass something to bend"）：
 * 在暖白纸底之上叠加极轻的主题色与暖陶色径向光晕，既保持纸面排版的克制安静，
 * 又让底栏、FAB、浮层和拖拽卡片在折射时能捕捉到真实明暗与色调流动。
 */
fun Modifier.editorialGlassAura(
    primaryColor: Color,
    tertiaryColor: Color,
): Modifier = drawBehind {
    drawRect(AppPaper)
    val maxDim = maxOf(size.width, size.height).coerceAtLeast(1f)
    drawRect(
        Brush.radialGradient(
            colors = listOf(primaryColor.copy(alpha = 0.085f), Color.Transparent),
            center = Offset(size.width * 0.86f, size.height * 0.14f),
            radius = maxDim * 0.68f,
        )
    )
    drawRect(
        Brush.radialGradient(
            colors = listOf(tertiaryColor.copy(alpha = 0.065f), Color.Transparent),
            center = Offset(size.width * 0.14f, size.height * 0.86f),
            radius = maxDim * 0.64f,
        )
    )
}

/**
 * 悬浮玻璃条容器：适用于页面底部的固定操作条或悬浮控制面板，
 * 透出背后滚动列表并沿边缘产生折射与柔光高光。
 */
fun Modifier.liquidGlassToolbar(
    backdrop: Backdrop,
    shape: Shape = LiquidGlassTokens.ToolbarShape,
): Modifier = drawBackdrop(
    backdrop = backdrop,
    shape = { shape },
    effects = {
        vibrancy()
        blur(10f.dp.toPx())
        lens(10f.dp.toPx(), 12f.dp.toPx(), chromaticAberration = false)
    },
    highlight = { Highlight.Default.copy(alpha = 0.44f) },
    shadow = { Shadow(radius = 16.dp, alpha = 0.10f) },
    innerShadow = { InnerShadow(radius = 5.dp, alpha = 0.06f) },
    onDrawSurface = { drawRect(AppCard.copy(alpha = 0.80f)) },
)

/**
 * 对应 bilalgursen/liquid-glass `GlassButton`：
 * 支持 `Tinted`（主题主色主按钮 / FAB）与 `Clear`（通透次按钮）。
 * 按压时随 `PRESS (zeta=0.6)` 弹簧微胀 `1.022x`，边缘高光与透镜折射随之渐强。
 */
@Composable
fun GlassPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    material: GlassButtonMaterial = GlassButtonMaterial.Tinted,
    backdrop: Backdrop? = null,
    tintColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = if (material == GlassButtonMaterial.Tinted) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        AppInk
    },
    shape: Shape = LiquidGlassTokens.PillButtonShape,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressProgress by animateFloatAsState(
        targetValue = if (pressed && enabled) 1f else 0f,
        animationSpec = LiquidGlassTokens.PressSpring,
        label = "glassButtonPress",
    )

    val effectiveContentColor = if (enabled) contentColor else contentColor.copy(alpha = 0.55f)

    if (backdrop != null) {
        Box(
            modifier = modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        vibrancy()
                        blur(lerp(8f, 3f, pressProgress).dp.toPx())
                        lens(
                            lerp(10f, 16f, pressProgress).dp.toPx(),
                            lerp(11f, 18f, pressProgress).dp.toPx(),
                            chromaticAberration = false,
                        )
                    },
                    highlight = {
                        Highlight.Default.copy(
                            alpha = lerp(
                                if (material == GlassButtonMaterial.Tinted) 0.36f else 0.45f,
                                0.85f,
                                pressProgress,
                            )
                        )
                    },
                    shadow = {
                        Shadow(
                            radius = lerp(12f, 18f, pressProgress).dp,
                            alpha = lerp(0.10f, 0.18f, pressProgress),
                        )
                    },
                    innerShadow = {
                        InnerShadow(
                            radius = 5.dp,
                            alpha = lerp(0.06f, 0.12f, pressProgress),
                        )
                    },
                    layerBlock = {
                        val scale = lerp(1f, 1.022f, pressProgress)
                        scaleX = scale
                        scaleY = scale
                    },
                    onDrawSurface = {
                        when (material) {
                            GlassButtonMaterial.Tinted -> {
                                drawRect(tintColor.copy(alpha = if (enabled) 0.88f else 0.42f))
                            }
                            GlassButtonMaterial.Clear -> {
                                drawRect(AppCard.copy(alpha = if (enabled) 0.68f else 0.40f))
                            }
                        }
                    },
                )
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                )
                .defaultMinSize(minHeight = 46.dp),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides effectiveContentColor) {
                Row(
                    Modifier.padding(contentPadding),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
        }
    } else {
        Surface(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interactionSource,
            shape = shape,
            color = when (material) {
                GlassButtonMaterial.Tinted -> tintColor.copy(alpha = if (enabled) 0.94f else 0.42f)
                GlassButtonMaterial.Clear -> AppCard.copy(alpha = if (enabled) 0.86f else 0.50f)
            },
            contentColor = effectiveContentColor,
            border = BorderStroke(
                width = 0.8.dp,
                color = if (material == GlassButtonMaterial.Tinted) {
                    Color.White.copy(alpha = 0.28f)
                } else {
                    AppHairline
                },
            ),
            shadowElevation = if (enabled) 4.dp else 0.dp,
            modifier = modifier
                .graphicsLayer {
                    val scale = lerp(1f, 1.022f, pressProgress)
                    scaleX = scale
                    scaleY = scale
                }
                .defaultMinSize(minHeight = 46.dp),
        ) {
            Row(
                Modifier.padding(contentPadding),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

/**
 * 对应 bilalgursen/liquid-glass `Switch.tsx`：
 * 胶囊轨道随开启状态渐染为主题色，玻璃态圆形滑块沿 `SwitchSpring (zeta=0.58)` 弹跳移动。
 */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptics = LocalHapticFeedback.current
    val primary = MaterialTheme.colorScheme.primary
    val trackColor by animateColorAsState(
        targetValue = if (checked) primary else AppSoft,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 360f),
        label = "switchTrack",
    )
    val fraction by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = LiquidGlassTokens.SwitchSpring,
        label = "switchThumb",
    )
    // 滑动中略微拉伸滑块（对应 Switch.tsx BUBBLE_SCALE）
    val motion = (1f - kotlin.math.abs(fraction * 2f - 1f)).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(Capsule())
            .background(trackColor.copy(alpha = if (enabled) 1f else 0.5f))
            .border(
                width = 0.8.dp,
                color = if (checked) Color.White.copy(alpha = 0.30f) else AppHairline,
                shape = Capsule(),
            )
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(it)
                },
            )
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset {
                    IntOffset((22.dp.toPx() * fraction).roundToInt(), 0)
                }
                .size(24.dp)
                .graphicsLayer {
                    scaleX = lerp(1f, 1.18f, motion)
                    scaleY = lerp(1f, 0.94f, motion)
                }
                .shadow(elevation = 3.dp, shape = Capsule(), clip = false)
                .clip(Capsule())
                .background(AppCard)
                .border(0.7.dp, Color.White.copy(alpha = 0.85f), Capsule())
        )
    }
}

/**
 * 对应 bilalgursen/liquid-glass `GlassDialog` 容器：
 * 26dp 圆角 + 洁白高光边线 + 轻盈柔阴影，保持纸面文字高对比度。
 */
@Composable
fun GlassDialogSurface(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(
        shape = LiquidGlassTokens.DialogShape,
        color = AppCard.copy(alpha = 0.97f),
        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.92f)),
        shadowElevation = 18.dp,
        modifier = modifier,
    ) {
        Box(content = content)
    }
}

/**
 * 统一封装的玻璃态确认弹窗（替代各屏零散的直角 `AlertDialog`），
 * 保留纸面字阶与按钮层次。
 */
@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Dialog(onDismissRequest = onDismissRequest) {
        GlassDialogSurface(modifier = modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(22.dp)) {
                if (title != null) {
                    title()
                    Spacer(Modifier.height(10.dp))
                }
                if (text != null) {
                    text()
                    Spacer(Modifier.height(18.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (dismissButton != null) {
                        dismissButton()
                        Spacer(Modifier.width(8.dp))
                    }
                    confirmButton()
                }
            }
        }
    }
}
