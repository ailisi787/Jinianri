package com.ailisi.jinianri.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.filled.KeyboardDoubleArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.ailisi.jinianri.ui.liquid.GlassButtonMaterial
import com.ailisi.jinianri.ui.liquid.GlassDialogSurface
import com.ailisi.jinianri.ui.liquid.GlassPillButton
import com.ailisi.jinianri.ui.components.readableCategoryColor
import java.time.LocalDate
import java.time.YearMonth

/**
 * 自定义的公历日期选择对话框。
 * 不用 Material3 的 DatePicker：它在中文系统下星期标题会截断成「星」显示不完整。
 */
@Composable
fun SolarDatePickerDialog(
    initialDate: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    var shownMonth by remember { mutableStateOf(YearMonth.from(initialDate)) }
    var selectedDate by remember { mutableStateOf(initialDate) }
    val today = remember { LocalDate.now() }

    Dialog(onDismissRequest = onDismiss) {
        GlassDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp)) {
                Text(
                    "选择日期",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 8.dp),
                )

                // 年月导航：« 上一年 · ‹ 上个月 · 当前年月 · › 下个月 · » 下一年
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { shownMonth = shownMonth.minusYears(1) }) {
                        Icon(
                            Icons.Filled.KeyboardDoubleArrowLeft,
                            contentDescription = "上一年",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { shownMonth = shownMonth.minusMonths(1) }) {
                        Icon(
                            Icons.Filled.ChevronLeft,
                            contentDescription = "上个月",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        "${shownMonth.year}年${shownMonth.monthValue}月",
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { shownMonth = shownMonth.plusMonths(1) }) {
                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = "下个月",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { shownMonth = shownMonth.plusYears(1) }) {
                        Icon(
                            Icons.Filled.KeyboardDoubleArrowRight,
                            contentDescription = "下一年",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // 星期标题（周一开始）
                Row(Modifier.fillMaxWidth()) {
                    listOf("一", "二", "三", "四", "五", "六", "日").forEach { day ->
                        Text(
                            day,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))

                // 日期网格
                val firstDay = shownMonth.atDay(1)
                val leading = (firstDay.dayOfWeek.value + 6) % 7
                val daysInMonth = shownMonth.lengthOfMonth()
                val cells = leading + daysInMonth
                val rows = (cells + 6) / 7
                Column {
                    for (row in 0 until rows) {
                        Row(Modifier.fillMaxWidth()) {
                            for (col in 0 until 7) {
                                val index = row * 7 + col
                                val dayNumber = index - leading + 1
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1.15f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (dayNumber in 1..daysInMonth) {
                                        val date = shownMonth.atDay(dayNumber)
                                        val isSelected = date == selectedDate
                                        val isToday = date == today
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(
                                                    when {
                                                        isSelected -> MaterialTheme.colorScheme.primary
                                                        else -> Color.Transparent
                                                    }
                                                )
                                                .clickable { selectedDate = date },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                "$dayNumber",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isSelected || isToday) {
                                                    FontWeight.SemiBold
                                                } else FontWeight.Normal,
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                                    isToday -> readableCategoryColor(MaterialTheme.colorScheme.primary)
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // 底部：当前选择 + 按钮
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${selectedDate.year}年${selectedDate.monthValue}月${selectedDate.dayOfMonth}日",
                        style = MaterialTheme.typography.titleSmall,
                        color = readableCategoryColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(Modifier.width(4.dp))
                    GlassPillButton(
                        onClick = { onConfirm(selectedDate) },
                        material = GlassButtonMaterial.Tinted,
                    ) {
                        Text("确定", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
