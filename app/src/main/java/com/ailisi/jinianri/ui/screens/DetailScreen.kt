package com.ailisi.jinianri.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ailisi.jinianri.data.EventEntity
import com.ailisi.jinianri.domain.DateEngine
import com.ailisi.jinianri.domain.FestivalRules
import com.ailisi.jinianri.ui.MainViewModel
import com.ailisi.jinianri.ui.components.GlassBackdrop
import com.ailisi.jinianri.ui.components.colorOf
import com.ailisi.jinianri.ui.components.eventIconOf
import com.ailisi.jinianri.ui.theme.AppHairline
import java.time.DayOfWeek
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    viewModel: MainViewModel,
    eventId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
) {
    val categories by viewModel.categories.collectAsState()
    var showDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val eventFlow = remember(eventId) { viewModel.observeEvent(eventId) }
    val event by eventFlow.collectAsState(initial = null)
    val e = event ?: return

    // 经期条目走专用详情
    if (e.kind == EventEntity.KIND_PERIOD) {
        PeriodDetailScreen(viewModel = viewModel, event = e, onBack = onBack, onEdit = onEdit)
        return
    }

    val timing = DateEngine.timingOf(
        dateEpochDay = e.dateEpochDay,
        repeatYearly = e.repeatYearly,
        isLunar = e.isLunar,
        lunarMonth = e.lunarMonth,
        lunarDay = e.lunarDay,
        rule = e.rule,
    )
    val category = categories.firstOrNull { it.id == e.categoryId }
    val color = category?.let { colorOf(it.color) } ?: MaterialTheme.colorScheme.primary

    val nextDayOfWeek = when (timing.nextDate.dayOfWeek) {
        DayOfWeek.MONDAY -> "星期一"
        DayOfWeek.TUESDAY -> "星期二"
        DayOfWeek.WEDNESDAY -> "星期三"
        DayOfWeek.THURSDAY -> "星期四"
        DayOfWeek.FRIDAY -> "星期五"
        DayOfWeek.SATURDAY -> "星期六"
        DayOfWeek.SUNDAY -> "星期日"
        else -> ""
    }

    val isTodayEvent = timing.daysUntil == 0L && !e.countUp
    val numberLabel = when {
        e.countUp -> "已经"
        timing.daysUntil < 0 -> "已过去"
        else -> "还有"
    }
    val numberValue = when {
        e.countUp -> timing.daysSince
        timing.daysUntil < 0 -> -timing.daysUntil
        else -> timing.daysUntil
    }

    GlassBackdrop { backdrop ->
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "纪念日详情",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    },
                    actions = {
                        IconButton(onClick = { onEdit(e.id) }) {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "编辑",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { showDelete = true }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "删除",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                )
            },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp),
            ) {
                Spacer(Modifier.height(8.dp))

                // 顶部：分类圆点 + 名称，图标直接放在纸面上
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (category != null) {
                        Box(
                            Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(color.copy(alpha = 0.85f))
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = category.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = "未分类",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                    if (e.repeatYearly) {
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            Icons.Filled.Repeat,
                            contentDescription = "每年重复",
                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                            modifier = Modifier.size(12.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    eventIconOf(e.iconKey)?.let { icon ->
                        Image(
                            painter = painterResource(icon.resId),
                            contentDescription = icon.label,
                            modifier = Modifier.size(40.dp),
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text(
                    text = e.title,
                    fontSize = 24.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(Modifier.height(10.dp))

                if (isTodayEvent) {
                    Text(
                        text = "就是今天",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = numberLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "$numberValue",
                            fontSize = 54.sp,
                            lineHeight = 56.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "天",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 9.dp),
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text = if (e.repeatYearly) {
                        "下一次 ${timing.nextDate.year}年${timing.nextDate.monthValue}月${timing.nextDate.dayOfMonth}日 $nextDayOfWeek"
                    } else {
                        "目标日 ${timing.nextDate.year}年${timing.nextDate.monthValue}月${timing.nextDate.dayOfMonth}日 $nextDayOfWeek"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                )

                Spacer(Modifier.height(20.dp))
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )
                Spacer(Modifier.height(6.dp))

                // 结构化信息：细线分隔的三行，不再装进卡片
                val solar = LocalDate.ofEpochDay(e.dateEpochDay)
                DetailRow(
                    icon = Icons.Filled.CalendarMonth,
                    label = if (e.isLunar) "农历日期" else "公历日期",
                    value = if (e.isLunar) {
                        "农历 " + DateEngine.lunarMonthDayText(
                            e.lunarMonth, e.lunarDay,
                            DateEngine.toLunar(solar).first,
                        )
                    } else {
                        "${solar.year}年${solar.monthValue}月${solar.dayOfMonth}日"
                    },
                )
                RowRule()
                DetailRow(
                    icon = Icons.Filled.Repeat,
                    label = "重复规则",
                    value = if (e.repeatYearly) {
                        when {
                            e.rule.isNotEmpty() -> "每年按${FestivalRules.describe(e.rule)}重算"
                            e.isLunar -> "每年按农历循环"
                            else -> "每年按公历循环"
                        }
                    } else "一次性事件",
                )
                RowRule()
                DetailRow(
                    icon = Icons.Filled.Notifications,
                    label = "提前提醒",
                    value = when (e.remindDaysBefore) {
                        null -> "不提醒"
                        0 -> "当天提醒"
                        else -> "提前 ${e.remindDaysBefore} 天提醒"
                    },
                )

                if (e.note.isNotBlank()) {
                    Spacer(Modifier.height(20.dp))
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "备忘",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = e.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 22.sp,
                    )
                }

                Spacer(Modifier.height(28.dp))

                // 操作：一个主按钮 + 一个安静的次按钮
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = { onEdit(e.id) },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("编辑", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "【${e.title}】${labelOf(e, timing.daysUntil)}（目标日：${timing.nextDate.monthValue}月${timing.nextDate.dayOfMonth}日）",
                                )
                            }
                            context.startActivity(Intent.createChooser(share, "分享纪念日"))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AppHairline),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("分享", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                    }
                }

                Spacer(Modifier.height(36.dp))
            }
        }
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("删除纪念日") },
            text = { Text("确定要删除「${e.title}」吗？此操作无法撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteEvent(e)
                    showDelete = false
                    onBack()
                }) {
                    Text("删除", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun RowRule() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
}

@Composable
private fun DetailRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(76.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun labelOf(e: EventEntity, daysUntil: Long): String = when {
    e.countUp -> "已过去的天数"
    daysUntil == 0L -> "就是今天"
    daysUntil < 0 -> "已经过去 ${-daysUntil} 天"
    else -> "还有 $daysUntil 天"
}
