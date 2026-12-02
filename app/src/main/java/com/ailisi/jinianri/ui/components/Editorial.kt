package com.ailisi.jinianri.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ailisi.jinianri.ui.theme.AppClay
import com.ailisi.jinianri.ui.theme.AppHairline
import com.ailisi.jinianri.ui.theme.AppMuted
import kotlin.math.cos
import kotlin.math.sin

/**
 * 纸面排版的共享件：发丝线、字距拉开的小标签、页眉、陶土记号。
 * 各屏统一用它们分节，避免每页各写一套。
 */

/** 一条发丝线 */
@Composable
fun Rule(
    modifier: Modifier = Modifier,
    color: Color = AppHairline,
    thickness: Dp = 0.8.dp,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(thickness)
            .background(color)
    )
}

/** 字距拉开的小标签：页眉、分区名 */
@Composable
fun Kicker(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = AppMuted,
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * 分区头：细线 → 小标签 →（可选）衬线标题 →（可选）右侧动作。
 * 对应模板里「DESIGN NOTES / A page to think on.」的节奏。
 */
@Composable
fun SectionHeader(
    label: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth()) {
        Rule()
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Kicker(label)
            if (trailing != null) {
                Spacer(Modifier.weight(1f))
                trailing()
            }
        }
        if (title != null) {
            Spacer(Modifier.height(7.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(Modifier.height(10.dp))
    }
}

/** 页面页眉：小标签 + 衬线大标题 + 说明 */
@Composable
fun ScreenMasthead(
    kicker: String,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Kicker(kicker)
            if (trailing != null) {
                Spacer(Modifier.weight(1f))
                trailing()
            }
        }
        Spacer(Modifier.height(7.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(14.dp))
        Rule()
    }
}

/**
 * 陶土色记号：十二道圆头射线组成的星芒。
 * 只做装饰（空状态、品牌位），不承载任何信息。
 */
@Composable
fun ClayMark(
    modifier: Modifier = Modifier,
    color: Color = AppClay,
) {
    Canvas(modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f
        val inner = radius * 0.14f
        val stroke = radius * 0.17f
        // 长短不一的射线，像手工盖下的星芒，而不是等分的齿轮
        val lengths = floatArrayOf(
            0.94f, 0.78f, 0.90f, 1.00f, 0.82f, 0.92f,
            0.88f, 0.76f, 0.96f, 0.84f, 0.90f, 0.80f,
        )
        for (i in 0 until 12) {
            val angle = Math.toRadians(i * 30.0)
            val dx = cos(angle).toFloat()
            val dy = sin(angle).toFloat()
            val outer = radius * lengths[i]
            drawLine(
                color = color,
                start = Offset(center.x + dx * inner, center.y + dy * inner),
                end = Offset(center.x + dx * outer, center.y + dy * outer),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

/** 竖排小线，用于统计条 */
@Composable
fun StatDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .width(0.8.dp)
            .height(30.dp)
            .background(AppHairline)
    )
}
