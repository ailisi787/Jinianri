package com.ailisi.jinianri.ui.screens

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.ailisi.jinianri.ui.components.Kicker
import com.ailisi.jinianri.ui.components.Rule
import com.ailisi.jinianri.ui.components.colorOf
import com.ailisi.jinianri.ui.components.eventIconOf
import com.ailisi.jinianri.ui.components.readableCategoryColor
import com.ailisi.jinianri.ui.liquid.GlassAlertDialog
import com.ailisi.jinianri.ui.liquid.GlassButtonMaterial
import com.ailisi.jinianri.ui.liquid.GlassPillButton
import com.ailisi.jinianri.ui.theme.AppNumberStyle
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

    val today by viewModel.today.collectAsState()
    val eventFlow = remember(eventId) { viewModel.observeEvent(eventId) }
    val event by eventFlow.collectAsState(initial = null)
    val e = event ?: run {
        GlassBackdrop { _ ->
            Scaffold(
                containerColor = Color.Transparent,
                topBar = {
                    TopAppBar(
                        title = {},
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "返回",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    )
                },
            ) { padding ->
                Box(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "这条记录不存在或已被删除",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(14.dp))
                        GlassPillButton(onClick = onBack, material = GlassButtonMaterial.Clear) {
                            Text("返回列表", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
        return
    }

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
        today = today,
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
                        Kicker("纪念日详情", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        Kicker(category.name)
                    } else {
                        Kicker("未分类", color = MaterialTheme.colorScheme.outline)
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

                Spacer(Modifier.height(14.dp))

                Text(
                    text = e.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(Modifier.height(18.dp))

                if (isTodayEvent) {
                    Text(
                        text = "就是今天",
                        style = MaterialTheme.typography.displayMedium,
                        color = readableCategoryColor(MaterialTheme.colorScheme.primary),
                    )
                } else {
                    Kicker(numberLabel, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$numberValue",
                            style = AppNumberStyle.copy(
                                fontSize = 76.sp,
                                lineHeight = 78.sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "天",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 13.dp),
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = if (e.repeatYearly) {
                        "下一次 ${timing.nextDate.year}年${timing.nextDate.monthValue}月${timing.nextDate.dayOfMonth}日 $nextDayOfWeek"
                    } else {
                        "目标日 ${timing.nextDate.year}年${timing.nextDate.monthValue}月${timing.nextDate.dayOfMonth}日 $nextDayOfWeek"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.outline,
                )

                Spacer(Modifier.height(26.dp))
                Kicker("记录信息")
                Spacer(Modifier.height(10.dp))
                Rule()

                // 结构化信息：细线分隔的三行，不再装进卡片
                val solar = LocalDate.ofEpochDay(e.dateEpochDay)
                DetailRow(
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
                    label = "提前提醒",
                    value = when (e.remindDaysBefore) {
                        null -> "不提醒"
                        0 -> "当天提醒"
                        else -> "提前 ${e.remindDaysBefore} 天提醒"
                    },
                )
                RowRule()

                if (e.note.isNotBlank()) {
                    Spacer(Modifier.height(26.dp))
                    Kicker("备忘")
                    Spacer(Modifier.height(10.dp))
                    Rule()
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = e.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 24.sp,
                    )
                }

                Spacer(Modifier.height(28.dp))

                // 操作：一个着色玻璃主按钮 + 一个清透玻璃次按钮
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GlassPillButton(
                        onClick = { onEdit(e.id) },
                        material = GlassButtonMaterial.Tinted,
                        backdrop = backdrop,
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("编辑", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }

                    GlassPillButton(
                        onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "【${e.title}】${labelOf(e, timing.daysUntil, timing.daysSince)}（目标日：${timing.nextDate.monthValue}月${timing.nextDate.dayOfMonth}日）",
                                )
                            }
                            context.startActivity(Intent.createChooser(share, "分享纪念日"))
                        },
                        material = GlassButtonMaterial.Clear,
                        backdrop = backdrop,
                        contentPadding = PaddingValues(vertical = 13.dp),
                        modifier = Modifier.weight(1f),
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
        GlassAlertDialog(
            onDismissRequest = { showDelete = false },
            title = {
                Text(
                    "删除纪念日",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Text(
                    "确定要删除「${e.title}」吗？此操作无法撤销。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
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
    Rule(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.9f))
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 15.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Kicker(
            text = label,
            modifier = Modifier
                .width(86.dp)
                .padding(top = 2.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun labelOf(e: EventEntity, daysUntil: Long, daysSince: Long): String = when {
    e.countUp -> "已经过去 $daysSince 天"
    daysUntil == 0L -> "就是今天"
    daysUntil < 0 -> "已经过去 ${-daysUntil} 天"
    else -> "还有 $daysUntil 天"
}
