package com.ailisi.jinianri.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ailisi.jinianri.domain.Festival
import com.ailisi.jinianri.domain.FestivalGroup
import com.ailisi.jinianri.domain.FestivalGroups
import com.ailisi.jinianri.domain.HolidayCalendar
import com.ailisi.jinianri.ui.MainViewModel
import com.ailisi.jinianri.ui.components.GlassBackdrop
import com.ailisi.jinianri.ui.components.Kicker
import com.ailisi.jinianri.ui.components.Rule
import com.ailisi.jinianri.ui.components.ScreenMasthead
import com.ailisi.jinianri.ui.components.eventIconOf
import com.ailisi.jinianri.ui.liquid.GlassButtonMaterial
import com.ailisi.jinianri.ui.liquid.GlassPillButton
import com.ailisi.jinianri.ui.theme.AppMuted
import com.ailisi.jinianri.ui.theme.AppSerif
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import java.time.LocalDate

/**
 * 节日导入页：内置节日目录按组勾选，一键导入成「节日」分类下的纪念日。
 * 已导入的节日会标出来，避免重复导入。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HolidayImportScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val cards by viewModel.cards.collectAsState()
    val today by viewModel.today.collectAsState()
    // 勾选状态：节日名 -> 是否选中
    val selected = remember { mutableStateMapOf<String, Boolean>() }

    // 已导入的节日（名字 + 日期规则都对得上才算，用户自己建的普通事件不会误判）
    val importedNames = remember(cards) {
        val events = cards.map { it.event }
        FestivalGroups
            .flatMap { it.festivals }
            .filter { festival -> events.any { festival.matches(it) } }
            .map { it.name }
            .toSet()
    }

    val chosen = FestivalGroups.flatMap { it.festivals }
        .filter { it.name !in importedNames && selected[it.name] == true }

    GlassBackdrop { backdrop ->
        val listBackdrop = rememberLayerBackdrop()
        val actionBackdrop = rememberCombinedBackdrop(backdrop, listBackdrop)
        val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    // 页名放进内容区的页眉里，顶栏只保留返回
                    title = {},
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                )
            },
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(listBackdrop),
                    contentPadding = PaddingValues(
                        start = 22.dp,
                        end = 22.dp,
                        top = padding.calculateTopPadding() + 4.dp,
                        bottom = bottomInset + 92.dp,
                    ),
                ) {
                item {
                    ScreenMasthead(
                        kicker = "日历 · 节日",
                        title = "节日导入",
                    )
                }

                item {
                    Text(
                        "勾选想要的节日，导入后归入「节日」分类，并出现在首页与农历页里。" +
                            "节日日期每年自动重算（含节气与「第几个星期几」的节日）。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                    )
                }

                FestivalGroups.forEach { group ->
                    item(key = "header-${group.name}") {
                        GroupHeader(
                            group = group,
                            importedNames = importedNames,
                            selected = selected,
                        )
                    }
                    itemsIndexed(
                        group.festivals,
                        key = { _, festival -> "${group.name}-${festival.name}" },
                    ) { index, festival ->
                        FestivalRow(
                            festival = festival,
                            today = today,
                            imported = festival.name in importedNames,
                            checked = selected[festival.name] == true,
                            onToggle = { selected[festival.name] = !(selected[festival.name] ?: false) },
                        )
                        // 行间细线：只画在组内两行之间，组头自己带一条分节线
                        if (index < group.festivals.lastIndex) {
                            Rule(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.9f))
                        }
                    }
                }
            }

                val hasChosen = chosen.isNotEmpty()
                var importing by remember { mutableStateOf(false) }
                GlassPillButton(
                    onClick = {
                        if (importing) return@GlassPillButton
                        importing = true
                        viewModel.importFestivals(chosen) { count ->
                            importing = false
                            Toast.makeText(
                                context,
                                if (count > 0) "已导入 $count 个节日" else "没有可导入的节日",
                                Toast.LENGTH_SHORT,
                            ).show()
                            onBack()
                        }
                    },
                    enabled = hasChosen && !importing,
                    material = if (hasChosen) GlassButtonMaterial.Tinted else GlassButtonMaterial.Clear,
                    backdrop = actionBackdrop,
                    contentColor = if (hasChosen) MaterialTheme.colorScheme.onPrimary else AppMuted,
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (!hasChosen) "请选择要导入的节日" else "导入选中的 ${chosen.size} 个节日",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupHeader(
    group: FestivalGroup,
    importedNames: Set<String>,
    selected: MutableMap<String, Boolean>,
) {
    val selectable = group.festivals.filter { it.name !in importedNames }
    val allSelected = selectable.isNotEmpty() && selectable.all { selected[it.name] == true }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
    ) {
        Rule()
        Spacer(Modifier.height(11.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Kicker(group.name)
                Spacer(Modifier.height(4.dp))
                Text(
                    group.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (selectable.isNotEmpty()) {
                TextButton(onClick = {
                    selectable.forEach { selected[it.name] = !allSelected }
                }) {
                    Text(
                        if (allSelected) "取消全选" else "全选",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))
    }
}

@Composable
private fun FestivalRow(
    festival: Festival,
    today: LocalDate,
    imported: Boolean,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val icon = eventIconOf(festival.icon)
    val next = remember(festival, today) { festival.nextDate(today) }
    val breakDays = HolidayCalendar.breakDaysOf(festival.name)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            // 已导入的行保持不可点击，和原来一致
            .then(if (imported) Modifier else Modifier.clickable(onClick = onToggle))
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 节日图标：直接放在纸面上，不加色块底
        if (icon != null) {
            Image(
                painter = painterResource(icon.resId),
                contentDescription = icon.label,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(13.dp))
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    festival.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = AppSerif),
                    color = if (imported) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                if (breakDays != null) {
                    Spacer(Modifier.width(8.dp))
                    Kicker("放假 $breakDays 天")
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(
                buildString {
                    append(festival.dateText(today.year))
                    if (next != null) {
                        append("，")
                        append(if (next.year == today.year) "今年 " else "明年 ")
                        append("${next.monthValue}月${next.dayOfMonth}日")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(10.dp))
        if (imported) {
            // 「已导入」用主题色小标签标出，同时整行变灰、不可点
            Kicker("已导入", color = MaterialTheme.colorScheme.primary)
        } else {
            Checkbox(
                checked = checked,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary),
            )
        }
    }
}
