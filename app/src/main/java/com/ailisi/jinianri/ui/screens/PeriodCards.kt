package com.ailisi.jinianri.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ailisi.jinianri.ui.EventCard
import com.ailisi.jinianri.ui.components.CardSurface
import com.ailisi.jinianri.ui.components.Kicker
import com.ailisi.jinianri.ui.components.eventIconOf
import com.ailisi.jinianri.ui.theme.AppHairline
import com.ailisi.jinianri.ui.theme.AppNumberStyle
import com.ailisi.jinianri.ui.theme.AppSerif

/** 经期语义色：低饱和的干玫瑰，只用于标记，不用于大面积填充 */
internal val PeriodRose = Color(0xFFA6455E)

/** 卡片上要展示的一组文案 */
private data class PeriodStatus(
    val kicker: String,
    val value: String,
    val unit: String,
    val footnote: String,
)

private fun statusOf(card: EventCard): PeriodStatus {
    val p = card.period ?: return PeriodStatus("经期记录", "—", "", "")
    return when {
        !p.hasData -> PeriodStatus(
            kicker = "经期记录",
            value = "记录第一次",
            unit = "",
            footnote = "记下之后就能开始预测",
        )
        p.ongoing -> PeriodStatus(
            kicker = "经期第",
            value = p.ongoingDay.toString(),
            unit = "天",
            footnote = p.lastStart?.let { "开始于 ${shortDate(it)}" } ?: "",
        )
        p.lateDays > 0 -> PeriodStatus(
            kicker = "已推迟",
            value = p.lateDays.toString(),
            unit = "天",
            footnote = p.expectedStart?.let { "预计 ${shortDate(it)}" } ?: "",
        )
        card.daysUntil == 0L -> PeriodStatus(
            kicker = "预计开始",
            value = "今天",
            unit = "",
            footnote = "如已开始请记录",
        )
        else -> PeriodStatus(
            kicker = "还有",
            value = card.daysUntil.toString(),
            unit = "天",
            footnote = p.expectedStart?.let { "预计 ${shortDate(it)}" } ?: "",
        )
    }
}

private fun shortDate(date: java.time.LocalDate?): String =
    if (date == null) "—" else "${date.monthValue}月${date.dayOfMonth}日"

/** 列表模式下的经期卡片：与 EventRow 同尺寸，内容更安静 */
@Composable
internal fun PeriodRow(
    card: EventCard,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    glassLift: Float = 0f,
    glassLiftProvider: (() -> Float)? = null,
    glass: Boolean = false,
) {
    val status = statusOf(card)
    val eventIcon = eventIconOf(card.event.iconKey)

    CardSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(3.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        borderColor = AppHairline,
        onClick = onClick,
        enableGlass = glass,
        glassLift = glassLift,
        glassLiftProvider = glassLiftProvider,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 图标直接放在纸面上
            Box(
                modifier = Modifier.size(34.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (eventIcon != null) {
                    Image(
                        painter = painterResource(eventIcon.resId),
                        contentDescription = eventIcon.label,
                        modifier = Modifier.size(28.dp),
                    )
                } else {
                    Icon(
                        Icons.Filled.WaterDrop,
                        contentDescription = null,
                        tint = PeriodRose.copy(alpha = 0.8f),
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = card.event.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = AppSerif,
                        fontSize = 17.sp,
                        lineHeight = 23.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append(status.footnote)
                        if (card.period?.irregular == true) append("，周期不规律")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.width(10.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    status.value,
                    style = AppNumberStyle.copy(
                        fontSize = if (status.unit.isEmpty()) 18.sp else 27.sp,
                        lineHeight = if (status.unit.isEmpty()) 24.sp else 29.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (status.unit.isNotEmpty()) {
                    Spacer(Modifier.width(3.dp))
                    Text(
                        status.unit,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                }
            }
        }
    }
}

/** 双列网格里的经期卡片：数字为主，不做整块粉色 */
@Composable
internal fun PeriodGridCard(
    card: EventCard,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    glassLift: Float = 0f,
    glassLiftProvider: (() -> Float)? = null,
    glass: Boolean = false,
) {
    val status = statusOf(card)
    val eventIcon = eventIconOf(card.event.iconKey)

    CardSurface(
        shape = RoundedCornerShape(3.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        borderColor = AppHairline,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enableGlass = glass,
        glassLift = glassLift,
        glassLiftProvider = glassLiftProvider,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(PeriodRose)
                )
                Spacer(Modifier.width(6.dp))
                Kicker("经期")
                if (card.period?.irregular == true) {
                    Spacer(Modifier.width(8.dp))
                    Kicker("不规律", color = MaterialTheme.colorScheme.outline)
                }
                Spacer(Modifier.weight(1f))
                if (eventIcon != null) {
                    Image(
                        painter = painterResource(eventIcon.resId),
                        contentDescription = eventIcon.label,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = card.event.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(9.dp))

            Kicker(status.kicker, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = status.value,
                    style = AppNumberStyle.copy(
                        fontSize = if (status.unit.isEmpty()) 20.sp else 34.sp,
                        lineHeight = if (status.unit.isEmpty()) 26.sp else 38.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                if (status.unit.isNotEmpty()) {
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = status.unit,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = status.footnote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
            )
        }
    }
}
