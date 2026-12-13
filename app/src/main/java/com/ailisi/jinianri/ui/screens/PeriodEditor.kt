package com.ailisi.jinianri.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ailisi.jinianri.data.EventEntity
import com.ailisi.jinianri.ui.components.CardSurface
import com.ailisi.jinianri.ui.components.Kicker
import com.ailisi.jinianri.ui.components.eventIconOf
import com.ailisi.jinianri.ui.liquid.GlassSwitch
import com.ailisi.jinianri.ui.theme.AppHairline
import com.ailisi.jinianri.ui.theme.AppNumberStyle
import java.time.LocalDate

/** 周期长度可选手动范围 */
private val CycleRange = 21..45

/** 经期天数可选手动范围 */
private val PeriodRange = 2..10

/** 编辑器顶部的类型选择：新建时可选，已有条目锁定 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PeriodTypeCard(
    kind: Int,
    locked: Boolean,
    onKindChange: (Int) -> Unit,
) {
    val segColors = SegmentedButtonDefaults.colors(
        activeContainerColor = MaterialTheme.colorScheme.primary,
        activeContentColor = MaterialTheme.colorScheme.onPrimary,
        activeBorderColor = MaterialTheme.colorScheme.primary,
        inactiveContainerColor = Color.Transparent,
        inactiveContentColor = MaterialTheme.colorScheme.onSurface,
        inactiveBorderColor = AppHairline,
    )
    CardSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(3.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        borderColor = AppHairline,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Kicker("记录类型")
            Spacer(Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = kind == EventEntity.KIND_EVENT,
                    onClick = { if (!locked) onKindChange(EventEntity.KIND_EVENT) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = 0,
                        count = 2,
                        baseShape = RoundedCornerShape(2.dp),
                    ),
                    enabled = !locked,
                    colors = segColors,
                ) {
                    Text("纪念日", style = MaterialTheme.typography.labelMedium)
                }
                SegmentedButton(
                    selected = kind == EventEntity.KIND_PERIOD,
                    onClick = { if (!locked) onKindChange(EventEntity.KIND_PERIOD) },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = 1,
                        count = 2,
                        baseShape = RoundedCornerShape(2.dp),
                    ),
                    enabled = !locked,
                    colors = segColors,
                ) {
                    Text("经期", style = MaterialTheme.typography.labelMedium)
                }
            }
            if (locked) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "已有条目的类型不可修改",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

/** 经期条目的表单：基本信息 / 上次开始 / 周期设置 / 备注 */
internal fun LazyListScope.periodFormItems(
    isNew: Boolean,
    title: String,
    onTitle: (String) -> Unit,
    titleError: Boolean,
    iconKey: String,
    onPickIcon: () -> Unit,
    startDate: LocalDate,
    onPickDate: () -> Unit,
    startDateError: Boolean,
    latestStart: LocalDate?,
    cycleLength: Int,
    onCycleLength: (Int) -> Unit,
    periodLength: Int,
    onPeriodLength: (Int) -> Unit,
    remindDays: Int?,
    onRemindDays: (Int?) -> Unit,
    showFertility: Boolean,
    onShowFertility: (Boolean) -> Unit,
    note: String,
    onNote: (String) -> Unit,
) {
    item {
        PeriodBasicCard(
            title = title,
            onTitle = onTitle,
            titleError = titleError,
            iconKey = iconKey,
            onPickIcon = onPickIcon,
        )
    }
    item {
        PeriodStartCard(
            isNew = isNew,
            startDate = startDate,
            onPickDate = onPickDate,
            startDateError = startDateError,
            latestStart = latestStart,
        )
    }
    item {
        PeriodCycleCard(
            cycleLength = cycleLength,
            onCycleLength = onCycleLength,
            periodLength = periodLength,
            onPeriodLength = onPeriodLength,
            remindDays = remindDays,
            onRemindDays = onRemindDays,
            showFertility = showFertility,
            onShowFertility = onShowFertility,
        )
    }
    item {
        CardSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(3.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            borderColor = AppHairline,
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Kicker("备注")
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = onNote,
                    placeholder = { Text("记点什么（选填）...") },
                    minLines = 2,
                    shape = RoundedCornerShape(2.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun PeriodBasicCard(
    title: String,
    onTitle: (String) -> Unit,
    titleError: Boolean,
    iconKey: String,
    onPickIcon: () -> Unit,
) {
    CardSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(3.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        borderColor = AppHairline,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Kicker("基本信息")
            Spacer(Modifier.height(14.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val selectedIcon = eventIconOf(iconKey)
                // 图标直接放在纸面上，没有色块底
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .border(
                            width = if (selectedIcon != null) 1.5.dp else 0.8.dp,
                            color = if (selectedIcon != null) MaterialTheme.colorScheme.primary
                            else AppHairline,
                            shape = RoundedCornerShape(4.dp),
                        )
                        .clickable(onClick = onPickIcon),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selectedIcon != null) {
                        Image(
                            painter = painterResource(selectedIcon.resId),
                            contentDescription = selectedIcon.label,
                            modifier = Modifier.size(38.dp),
                        )
                    } else {
                        Icon(
                            Icons.Filled.WaterDrop,
                            contentDescription = "选择图标",
                            tint = PeriodRose.copy(alpha = 0.8f),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = onTitle,
                    label = { Text("名称") },
                    placeholder = { Text("经期") },
                    singleLine = true,
                    isError = titleError,
                    shape = RoundedCornerShape(2.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }
            if (titleError) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "请填写名称",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun PeriodStartCard(
    isNew: Boolean,
    startDate: LocalDate,
    onPickDate: () -> Unit,
    startDateError: Boolean,
    latestStart: LocalDate?,
) {
    CardSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(3.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        borderColor = AppHairline,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Kicker(if (isNew) "上次开始日期" else "周期记录")
            Spacer(Modifier.height(14.dp))
            if (isNew) {
                Surface(
                    shape = RoundedCornerShape(2.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(0.8.dp, AppHairline),
                    onClick = onPickDate,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Kicker("上次开始")
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${startDate.year}年${startDate.monthValue}月${startDate.dayOfMonth}日",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Kicker("点击修改")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "之后的经期在详情页里记录，这里只填最近一次",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                )
                if (startDateError) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "上次开始日期不能晚于今天",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            } else {
                Text(
                    latestStart?.let { "最近一次开始：${it.year}年${it.monthValue}月${it.dayOfMonth}日" }
                        ?: "还没有记录",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "每次经期的开始与结束，请到详情页里记录",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodCycleCard(
    cycleLength: Int,
    onCycleLength: (Int) -> Unit,
    periodLength: Int,
    onPeriodLength: (Int) -> Unit,
    remindDays: Int?,
    onRemindDays: (Int?) -> Unit,
    showFertility: Boolean,
    onShowFertility: (Boolean) -> Unit,
) {
    CardSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(3.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        borderColor = AppHairline,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Kicker("周期设置")
            Spacer(Modifier.height(6.dp))
            Text(
                "不设置就按历史记录自动计算",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
            )
            Spacer(Modifier.height(14.dp))

            StepperRow(
                label = "周期长度",
                value = cycleLength,
                autoLabel = "自动",
                range = CycleRange,
                unit = "天",
                onChange = onCycleLength,
            )
            Spacer(Modifier.height(10.dp))
            StepperRow(
                label = "经期天数",
                value = periodLength,
                autoLabel = "自动",
                range = PeriodRange,
                unit = "天",
                onChange = onPeriodLength,
            )

            Spacer(Modifier.height(16.dp))
            Kicker("提前提醒")
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf<Pair<String, Int?>>(
                    "关闭" to null,
                    "当天" to 0,
                    "提前1天" to 1,
                    "提前3天" to 3,
                    "提前7天" to 7,
                ).forEach { (label, value) ->
                    PaperChip(
                        label = label,
                        selected = remindDays == value,
                        onClick = { onRemindDays(value) },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "显示排卵 / 易孕期",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "关闭后只预测经期",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                GlassSwitch(checked = showFertility, onCheckedChange = onShowFertility)
            }
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Int,
    autoLabel: String,
    range: IntRange,
    unit: String,
    onChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = {
                onChange(
                    when {
                        value == 0 -> range.first
                        value <= range.first -> 0
                        else -> value - 1
                    }
                )
            },
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                Icons.Filled.Remove,
                contentDescription = "减少",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = if (value == 0) autoLabel else "$value $unit",
            style = AppNumberStyle.copy(fontSize = 18.sp, lineHeight = 22.sp),
            color = if (value == 0) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(64.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        IconButton(
            onClick = {
                onChange(
                    when {
                        value == 0 -> range.first
                        value >= range.last -> range.last
                        else -> value + 1
                    }
                )
            },
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                Icons.Filled.Add,
                contentDescription = "增加",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * 纸面风小选项：直角、发丝细线，选中时填主题色。
 * 替代 Material 胶囊 FilterChip，供提醒、分类等选项共用。
 */
@Composable
internal fun PaperChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(2.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .then(
                if (selected) Modifier
                else Modifier.border(0.8.dp, AppHairline, shape)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 200.dp),
        )
    }
}
