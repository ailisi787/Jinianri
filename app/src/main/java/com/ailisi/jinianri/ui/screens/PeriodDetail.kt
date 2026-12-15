package com.ailisi.jinianri.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ailisi.jinianri.data.EventEntity
import com.ailisi.jinianri.data.PeriodCycleEntity
import com.ailisi.jinianri.domain.PeriodCycle
import com.ailisi.jinianri.domain.PeriodDayType
import com.ailisi.jinianri.domain.PeriodEngine
import com.ailisi.jinianri.domain.PeriodPrediction
import com.ailisi.jinianri.domain.PeriodRules
import com.ailisi.jinianri.ui.MainViewModel
import com.ailisi.jinianri.ui.components.GlassBackdrop
import com.ailisi.jinianri.ui.components.Kicker
import com.ailisi.jinianri.ui.components.Rule
import com.ailisi.jinianri.ui.components.SolarDatePickerDialog
import com.ailisi.jinianri.ui.liquid.GlassAlertDialog
import com.ailisi.jinianri.ui.liquid.GlassButtonMaterial
import com.ailisi.jinianri.ui.liquid.GlassPillButton
import com.ailisi.jinianri.ui.theme.AppNumberStyle
import com.kyant.backdrop.Backdrop
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * 经期详情：状态、月历、历史。
 *
 * 版式刻意保持克制：不用卡片堆叠，用细线分节；结构色用墨色，
 * 玫瑰色只留给「经期」本身（标记点），操作按钮跟随主题色。
 * 页面只有一个视觉重点 —— 顶部的大号天数。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PeriodDetailScreen(
    viewModel: MainViewModel,
    event: EventEntity,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
) {
    val today by viewModel.today.collectAsState()
    // 用 ViewModel 里已经取到的数据做初值：否则进页面的第一帧会闪一下「还没开始记录」
    val cycles by remember(event.id) { viewModel.observePeriodCycles(event.id) }
        .collectAsState(
            initial = viewModel.periodCycles.value.filter { it.eventId == event.id }
        )
    val cycleModels = remember(cycles) {
        cycles.map { PeriodCycle(it.startEpochDay, it.endEpochDay) }
    }
    val showFertility by viewModel.showPeriodFertility.collectAsState()
    val prediction = remember(
        cycleModels, today, event.cycleLengthDays, event.periodLengthDays, showFertility,
    ) {
        PeriodEngine.predict(
            cycles = cycleModels,
            today = today,
            manualCycleDays = event.cycleLengthDays,
            manualPeriodDays = event.periodLengthDays,
            showFertility = showFertility,
        )
    }

    LaunchedEffect(Unit) { viewModel.refreshToday() }

    var showDelete by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var pendingCloseStart by remember { mutableStateOf<LocalDate?>(null) }
    var dayAction by remember { mutableStateOf<LocalDate?>(null) }
    var editingCycle by remember { mutableStateOf<PeriodCycleEntity?>(null) }
    var deletingCycle by remember { mutableStateOf<PeriodCycleEntity?>(null) }
    // 写入进行中：防止连点两次把刚创建的记录又结束掉
    var busy by remember { mutableStateOf(false) }

    // 日历月份提升到这里，滚动时不会被 LazyColumn 回收掉
    val initialMonth = today.year * 12 + (today.monthValue - 1)
    var calendarMonth by rememberSaveable { mutableIntStateOf(initialMonth) }

    fun write(block: ((String?) -> Unit) -> Unit) {
        if (busy) return
        busy = true
        block { error ->
            busy = false
            if (error != null) message = error
        }
    }

    GlassBackdrop { backdrop ->
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = event.title.ifBlank { "经期记录" },
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    },
                    actions = {
                        IconButton(onClick = { onEdit(event.id) }) {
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 6.dp, bottom = 130.dp),
            ) {
                item {
                    PeriodHero(
                        prediction = prediction,
                        today = today,
                        enabled = !busy,
                        backdrop = backdrop,
                        onStart = {
                            when {
                                prediction.ongoing -> pendingCloseStart = today
                                else -> write { cb ->
                                    viewModel.recordPeriodStart(event.id, today, false, cb)
                                }
                            }
                        },
                        onEnd = {
                            write { cb -> viewModel.recordPeriodEnd(event.id, today, cb) }
                        },
                    )
                }

                item { PeriodRule() }

                item {
                    PeriodCalendar(
                        today = today,
                        month = calendarMonth,
                        onMonthChange = { calendarMonth = it },
                        cycles = cycleModels,
                        prediction = prediction,
                        onDayClick = { dayAction = it },
                    )
                }

                item { PeriodRule() }

                item {
                    PeriodHistory(
                        cycles = cycles,
                        onEdit = { editingCycle = it },
                        onDelete = { deletingCycle = it },
                    )
                }

                item {
                    Text(
                        "预测仅供参考，不能用于避孕或医学诊断。",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(top = 22.dp),
                    )
                }
            }
        }
    }

    dayAction?.let { day ->
        val mark = PeriodEngine.dayType(day, cycleModels, prediction, today)
        // 未来日期或已记录/进行中的日期不可再标记开始/结束
        val canStart = !day.isAfter(today) && mark != PeriodDayType.RECORDED && mark != PeriodDayType.ONGOING
        GlassAlertDialog(
            onDismissRequest = { dayAction = null },
            title = {
                Text(
                    dayText(day),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Column {
                    Text(
                        when (mark) {
                            PeriodDayType.RECORDED -> "这一天已记录为经期"
                            PeriodDayType.ONGOING -> "这一天在当前的经期里"
                            PeriodDayType.PREDICTED -> "这一天是预测的经期"
                            PeriodDayType.OVULATION -> "这一天是预测的排卵日"
                            PeriodDayType.FERTILE -> "这一天在预测的易孕期内"
                            PeriodDayType.NONE -> "这一天还没有记录"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (canStart && !prediction.ongoing && PeriodRules.isTooClose(day, cycleModels)) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "距上一次经期不到 ${PeriodRules.MIN_GAP_DAYS} 天，确认是新的经期吗？",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                if (canStart) {
                    TextButton(onClick = {
                        val closeConfirm = prediction.ongoing
                        dayAction = null
                        if (closeConfirm) {
                            pendingCloseStart = day
                        } else {
                            write { cb -> viewModel.recordPeriodStart(event.id, day, false, cb) }
                        }
                    }) { Text("从这天开始") }
                } else {
                    TextButton(onClick = { dayAction = null }) { Text("关闭") }
                }
            },
            dismissButton = {
                Row {
                    val open = cycles.lastOrNull { it.endEpochDay == null }
                    if (open != null && !day.isAfter(today) && day.toEpochDay() >= open.startEpochDay) {
                        TextButton(onClick = {
                            dayAction = null
                            write { cb -> viewModel.recordPeriodEnd(event.id, day, cb) }
                        }) { Text("在这天结束") }
                    }
                    TextButton(onClick = { dayAction = null }) { Text("取消") }
                }
            },
        )
    }

    pendingCloseStart?.let { start ->
        GlassAlertDialog(
            onDismissRequest = { pendingCloseStart = null },
            title = {
                Text(
                    "上一条还没结束",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Text(
                    "把上一次经期的结束日设为 ${dayText(start.minusDays(1))}，然后从 ${dayText(start)} 开始新的一次？",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingCloseStart = null
                    write { cb -> viewModel.recordPeriodStart(event.id, start, true, cb) }
                }) { Text("确认") }
            },
            dismissButton = {
                TextButton(onClick = { pendingCloseStart = null }) { Text("取消") }
            },
        )
    }

    editingCycle?.let { cycle ->
        EditCycleDialog(
            cycle = cycle,
            onConfirm = { start, end ->
                editingCycle = null
                write { cb -> viewModel.updatePeriodCycle(cycle, start, end, cycle.note, cb) }
            },
            onDismiss = { editingCycle = null },
        )
    }

    deletingCycle?.let { cycle ->
        GlassAlertDialog(
            onDismissRequest = { deletingCycle = null },
            title = {
                Text(
                    "删除这条记录",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Text(
                    "删除 ${dayText(LocalDate.ofEpochDay(cycle.startEpochDay))} 开始的记录？预测会随之重算。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePeriodCycle(cycle)
                    deletingCycle = null
                }) {
                    Text("删除", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCycle = null }) { Text("取消") }
            },
        )
    }

    message?.let { text ->
        GlassAlertDialog(
            onDismissRequest = { message = null },
            confirmButton = { TextButton(onClick = { message = null }) { Text("知道了") } },
            text = {
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        )
    }

    if (showDelete) {
        GlassAlertDialog(
            onDismissRequest = { showDelete = false },
            title = {
                Text(
                    "删除经期条目",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Text(
                    "确定要删除「${event.title}」吗？它的所有经期记录也会一起删除，且无法撤销。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteEvent(event)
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

private fun dayText(date: LocalDate): String =
    "${date.year}年${date.monthValue}月${date.dayOfMonth}日"

private fun shortDay(date: LocalDate): String = "${date.monthValue}月${date.dayOfMonth}日"

/** 细线分节：代替卡片堆叠 */
@Composable
private fun PeriodRule() {
    Box(modifier = Modifier.padding(vertical = 20.dp)) {
        Rule(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.9f))
    }
}

/** 顶部状态：整页唯一的视觉重点 */
@Composable
private fun PeriodHero(
    prediction: PeriodPrediction,
    today: LocalDate,
    enabled: Boolean,
    backdrop: Backdrop?,
    onStart: () -> Unit,
    onEnd: () -> Unit,
) {
    val hasOpen = prediction.ongoing
    val kicker = when {
        !prediction.hasData -> "经期记录"
        hasOpen -> "经期第"
        prediction.lateDays > 0 -> "已推迟"
        prediction.daysUntil(today) == 0L -> "预计开始"
        else -> "距下次经期"
    }
    val big = when {
        !prediction.hasData -> "还没开始记录"
        hasOpen -> prediction.ongoingDay.toString()
        prediction.lateDays > 0 -> prediction.lateDays.toString()
        prediction.daysUntil(today) == 0L -> "今天"
        else -> prediction.daysUntil(today)?.toString() ?: "—"
    }
    val unit = when {
        !prediction.hasData || big == "今天" -> ""
        else -> "天"
    }
    val note = when {
        !prediction.hasData -> "记下第一次之后，这里会显示预测"
        hasOpen -> prediction.lastStart?.let { "开始于 ${dayText(it)}" } ?: ""
        prediction.lateDays > 0 -> prediction.expectedStart
            ?.let { "预计 ${shortDay(it)}，如已开始请记录" } ?: ""
        prediction.daysUntil(today) == 0L -> "如已开始，点下面的按钮记录"
        else -> prediction.expectedStart?.let { "预计 ${shortDay(it)}" } ?: ""
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(PeriodRose)
            )
            Spacer(Modifier.width(7.dp))
            Kicker(kicker)
        }

        Spacer(Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                big,
                style = AppNumberStyle.copy(
                    fontSize = if (unit.isEmpty()) 34.sp else 64.sp,
                    lineHeight = if (unit.isEmpty()) 40.sp else 66.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (unit.isNotEmpty()) {
                Spacer(Modifier.width(7.dp))
                Text(
                    unit,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            note,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (prediction.ongoingTooLong) {
            Spacer(Modifier.height(6.dp))
            Text(
                "已经超过 ${PeriodEngine.MAX_PERIOD_DAYS} 天了，经期是否已结束？",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (prediction.irregular) {
            Spacer(Modifier.height(6.dp))
            Text(
                "周期不太规律，预测仅供参考",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
            )
        }

        Spacer(Modifier.height(16.dp))

        GlassPillButton(
            onClick = if (hasOpen) onEnd else onStart,
            enabled = enabled,
            material = GlassButtonMaterial.Tinted,
            backdrop = backdrop,
            contentPadding = PaddingValues(horizontal = 26.dp, vertical = 12.dp),
        ) {
            Text(
                if (hasOpen) "记录结束" else "经期来了",
                style = MaterialTheme.typography.labelLarge,
            )
        }

        Spacer(Modifier.height(18.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            StatInline("周期", "${prediction.cycleLengthDays} 天")
            StatInline("经期", "${prediction.periodLengthDays} 天")
            prediction.ovulationDate?.let {
                StatInline("排卵", shortDay(it))
            }
        }
    }
}

@Composable
private fun StatInline(label: String, value: String) {
    Row(verticalAlignment = Alignment.Bottom) {
        Kicker(label, color = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.width(6.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** 月历：数字为主，标记点在下，代替整格填色 */
@Composable
private fun PeriodCalendar(
    today: LocalDate,
    month: Int,
    onMonthChange: (Int) -> Unit,
    cycles: List<PeriodCycle>,
    prediction: PeriodPrediction,
    onDayClick: (LocalDate) -> Unit,
) {
    val shownMonth = YearMonth.of(month / 12, month % 12 + 1)
    val thisMonth = today.year * 12 + (today.monthValue - 1)
    val offset = shownMonth.atDay(1).dayOfWeek.value - 1 // 周一开头
    val days = shownMonth.lengthOfMonth()
    val rows = (offset + days + 6) / 7

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "${shownMonth.year}年${shownMonth.monthValue}月",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { onMonthChange(month - 1) }, modifier = Modifier.size(30.dp)) {
                Icon(
                    Icons.Filled.ChevronLeft,
                    contentDescription = "上个月",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            TextButton(onClick = { onMonthChange(thisMonth) }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text(
                    "本月",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { onMonthChange(month + 1) }, modifier = Modifier.size(30.dp)) {
                Icon(
                    Icons.Filled.ChevronRight,
                    contentDescription = "下个月",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(Modifier.fillMaxWidth()) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(2.dp))

        val dayTypes = remember(shownMonth, cycles, prediction, today) {
            (1..days).associateWith { d ->
                PeriodEngine.dayType(shownMonth.atDay(d), cycles, prediction, today)
            }
        }
        for (row in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val index = row * 7 + col
                    val dayOfMonth = index - offset + 1
                    if (dayOfMonth in 1..days) {
                        val date = shownMonth.atDay(dayOfMonth)
                        PeriodDayCell(
                            date = date,
                            today = today,
                            type = dayTypes[dayOfMonth] ?: PeriodDayType.NONE,
                            modifier = Modifier.weight(1f),
                            onClick = { onDayClick(date) },
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendMark("已记录", dotColor = PeriodRose, filled = true)
            LegendMark("预测", dotColor = PeriodRose.copy(alpha = 0.55f), filled = false)
            if (prediction.ovulationDate != null) {
                LegendMark("排卵", dotColor = PeriodRose.copy(alpha = 0.58f), filled = true)
                LegendMark("易孕", dotColor = PeriodRose.copy(alpha = 0.24f), filled = true)
            }
        }
    }
}

@Composable
private fun PeriodDayCell(
    date: LocalDate,
    today: LocalDate,
    type: PeriodDayType,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val isToday = date == today
    val markColor = when (type) {
        PeriodDayType.RECORDED, PeriodDayType.ONGOING -> PeriodRose
        PeriodDayType.PREDICTED -> PeriodRose.copy(alpha = 0.55f)
        PeriodDayType.OVULATION -> PeriodRose.copy(alpha = 0.58f)
        PeriodDayType.FERTILE -> PeriodRose.copy(alpha = 0.24f)
        PeriodDayType.NONE -> Color.Transparent
    }
    val dotSize = when (type) {
        PeriodDayType.OVULATION -> 4.5.dp
        PeriodDayType.FERTILE -> 3.dp
        else -> 4.dp
    }
    // 颜色只是辅助：给读屏用户一个明确的状态描述
    val stateLabel = when (type) {
        PeriodDayType.RECORDED -> "，已记录经期"
        PeriodDayType.ONGOING -> "，经期中"
        PeriodDayType.PREDICTED -> "，预测经期"
        PeriodDayType.OVULATION -> "，预测排卵日"
        PeriodDayType.FERTILE -> "，预测易孕期"
        PeriodDayType.NONE -> ""
    }
    Box(
        modifier = modifier
            .padding(1.dp)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(2.dp))
            .then(
                if (isToday) {
                    Modifier.border(
                        0.8.dp,
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f),
                        RoundedCornerShape(2.dp),
                    )
                } else Modifier
            )
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = "${date.dayOfMonth}日" +
                    (if (isToday) "，今天" else "") + stateLabel
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${date.dayOfMonth}",
                style = AppNumberStyle.copy(
                    fontSize = 14.sp,
                    lineHeight = 17.sp,
                    fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = if (isToday) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
            )
            Spacer(Modifier.height(2.dp))
            Box(
                Modifier.size(5.dp),
                contentAlignment = Alignment.Center,
            ) {
                val hasMark = type != PeriodDayType.NONE
                Box(
                    Modifier
                        .size(dotSize)
                        .clip(CircleShape)
                        .then(
                            when {
                                !hasMark -> Modifier
                                type == PeriodDayType.PREDICTED ->
                                    Modifier.border(1.dp, markColor, CircleShape)
                                else -> Modifier.background(markColor)
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun LegendMark(label: String, dotColor: Color, filled: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(5.dp)
                .clip(CircleShape)
                .then(
                    if (filled) Modifier.background(dotColor)
                    else Modifier.border(1.dp, dotColor, CircleShape)
                )
        )
        Spacer(Modifier.width(5.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

/** 历史：极简三列，细线分隔 */
@Composable
private fun PeriodHistory(
    cycles: List<PeriodCycleEntity>,
    onEdit: (PeriodCycleEntity) -> Unit,
    onDelete: (PeriodCycleEntity) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Kicker("历史周期")
        Spacer(Modifier.height(10.dp))
        if (cycles.isEmpty()) {
            Text(
                "还没有记录",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 10.dp),
            )
            return@Column
        }

        val sorted = cycles.sortedByDescending { it.startEpochDay }
        sorted.forEachIndexed { index, cycle ->
            if (index > 0) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
            }
            HistoryRow(
                cycle = cycle,
                previous = sorted.getOrNull(index + 1),
                onEdit = { onEdit(cycle) },
                onDelete = { onDelete(cycle) },
            )
        }
    }
}

@Composable
private fun HistoryRow(
    cycle: PeriodCycleEntity,
    previous: PeriodCycleEntity?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val start = LocalDate.ofEpochDay(cycle.startEpochDay)
    val end = cycle.endEpochDay?.let { LocalDate.ofEpochDay(it) }
    val duration = end?.let { ChronoUnit.DAYS.between(start, it) + 1 }
    val gap = previous?.let { ChronoUnit.DAYS.between(LocalDate.ofEpochDay(it.startEpochDay), start) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                buildString {
                    append(shortDay(start))
                    if (end != null) append(" — ${shortDay(end)}")
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                buildString {
                    if (duration != null) append("$duration 天") else append("进行中")
                    if (gap != null) append("，间隔 $gap 天")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Filled.Edit,
                contentDescription = "修改",
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(15.dp),
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Filled.Delete,
                contentDescription = "删除",
                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.65f),
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

/** 修改一条记录的开始/结束日 */
@Composable
private fun EditCycleDialog(
    cycle: PeriodCycleEntity,
    onConfirm: (LocalDate, LocalDate?) -> Unit,
    onDismiss: () -> Unit,
) {
    var start by remember { mutableStateOf(LocalDate.ofEpochDay(cycle.startEpochDay)) }
    var end by remember { mutableStateOf(cycle.endEpochDay?.let { LocalDate.ofEpochDay(it) }) }
    var picking by remember { mutableStateOf<Int?>(null) }

    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "修改记录",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { picking = 0 }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("开始日", modifier = Modifier.weight(1f))
                    Text(dayText(start), fontWeight = FontWeight.SemiBold)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { picking = 1 }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("结束日", modifier = Modifier.weight(1f))
                    Text(
                        end?.let { dayText(it) } ?: "进行中（点按选择）",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        },
        confirmButton = {
            GlassPillButton(
                onClick = { onConfirm(start, end) },
                material = GlassButtonMaterial.Tinted,
            ) {
                Text("保存", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )

    when (picking) {
        0 -> SolarDatePickerDialog(
            initialDate = start,
            onConfirm = {
                start = it
                if (end != null && end!!.isBefore(it)) end = it
                picking = null
            },
            onDismiss = { picking = null },
        )
        1 -> SolarDatePickerDialog(
            initialDate = end ?: start,
            onConfirm = {
                end = it
                picking = null
            },
            onDismiss = { picking = null },
        )
    }
}
