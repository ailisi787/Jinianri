package com.ailisi.jinianri.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.ailisi.jinianri.data.EventEntity
import com.ailisi.jinianri.domain.DateEngine
import com.ailisi.jinianri.ui.MainViewModel
import com.ailisi.jinianri.ui.components.CardSurface
import com.ailisi.jinianri.ui.components.CategoryColorOptions
import com.ailisi.jinianri.ui.components.CategoryIconOptions
import com.ailisi.jinianri.ui.components.EventIconGroups
import com.ailisi.jinianri.ui.components.GlassBackdrop
import com.ailisi.jinianri.ui.components.Kicker
import com.ailisi.jinianri.ui.components.Rule
import com.ailisi.jinianri.ui.components.SolarDatePickerDialog
import com.ailisi.jinianri.ui.components.colorOf
import com.ailisi.jinianri.ui.components.eventIconOf
import com.ailisi.jinianri.ui.components.iconOf
import com.ailisi.jinianri.ui.liquid.GlassButtonMaterial
import com.ailisi.jinianri.ui.liquid.GlassDialogSurface
import com.ailisi.jinianri.ui.liquid.GlassPillButton
import com.ailisi.jinianri.ui.liquid.GlassSwitch
import com.ailisi.jinianri.ui.theme.AppHairline
import com.ailisi.jinianri.ui.theme.onColor
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    viewModel: MainViewModel,
    eventId: Long,
    presetCategoryId: Long?,
    presetEpochDay: Long = -1L,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
) {
    val context = LocalContext.current
    val categories by viewModel.categories.collectAsState()
    val showFertility by viewModel.showPeriodFertility.collectAsState()
    var loaded by remember { mutableStateOf(eventId <= 0) }
    var editing by remember { mutableStateOf<EventEntity?>(null) }

    val initialDate = remember(presetEpochDay) {
        presetEpochDay.takeIf { it > 0L }?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
    }
    val initialLunar = remember(initialDate) { DateEngine.toLunar(initialDate) }

    // 表单状态
    var kind by remember { mutableStateOf(EventEntity.KIND_EVENT) }
    var cycleLength by remember { mutableStateOf(0) }
    var periodLength by remember { mutableStateOf(0) }
    var title by remember { mutableStateOf("") }
    var isLunar by remember { mutableStateOf(false) }
    var solarDate by remember { mutableStateOf(initialDate) }
    var lunarYear by remember { mutableStateOf(initialLunar.first) }
    var lunarMonth by remember { mutableStateOf(initialLunar.second) }
    var lunarDay by remember { mutableStateOf(initialLunar.third) }
    var repeatYearly by remember { mutableStateOf(true) }
    var countUp by remember { mutableStateOf(false) }
    var categoryId by remember { mutableStateOf<Long?>(presetCategoryId) }
    var iconKey by remember { mutableStateOf("") }
    var remindDays by remember { mutableStateOf<Int?>(null) }
    var note by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}
    val ensureNotificationPermission = {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var showSolarPicker by remember { mutableStateOf(false) }
    var showLunarPicker by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showIconPicker by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }
    var lunarDateError by remember { mutableStateOf(false) }
    var periodDateError by remember { mutableStateOf(false) }

    val segColors = SegmentedButtonDefaults.colors(
        activeContainerColor = MaterialTheme.colorScheme.primary,
        activeContentColor = MaterialTheme.colorScheme.onPrimary,
        activeBorderColor = MaterialTheme.colorScheme.primary,
        inactiveContainerColor = Color.Transparent,
        inactiveContentColor = MaterialTheme.colorScheme.onSurface,
        inactiveBorderColor = AppHairline,
    )

    // 加载已有事件
    LaunchedEffect(eventId) {
        if (eventId > 0) {
            viewModel.eventById(eventId)?.let { e ->
                editing = e
                kind = e.kind
                cycleLength = e.cycleLengthDays
                periodLength = e.periodLengthDays
                title = e.title
                isLunar = e.isLunar
                solarDate = LocalDate.ofEpochDay(e.dateEpochDay)
                if (e.isLunar) {
                    lunarYear = DateEngine.toLunar(solarDate).first
                    lunarMonth = e.lunarMonth
                    lunarDay = e.lunarDay
                }
                repeatYearly = e.repeatYearly
                countUp = e.countUp
                categoryId = e.categoryId
                iconKey = e.iconKey
                remindDays = e.remindDaysBefore
                note = e.note
            }
            loaded = true
        }
    }

    GlassBackdrop { backdrop ->
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        val isPeriodKind = kind == EventEntity.KIND_PERIOD
                        Kicker(
                            text = when {
                                eventId > 0 && isPeriodKind -> "编辑经期记录"
                                eventId > 0 -> "编辑纪念日"
                                isPeriodKind -> "添加经期记录"
                                else -> "添加纪念日"
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                )
            },
        ) { padding ->
            if (!loaded) return@Scaffold
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 0. 类型选择：新建时可选；已有条目锁定，避免普通/经期互转
                item {
                    PeriodTypeCard(
                        kind = kind,
                        locked = eventId > 0,
                        onKindChange = { newKind ->
                            kind = newKind
                            // 选经期时给个默认名字并收敛提前提醒天数上限，避免把 30 天带进经期记录
                            if (newKind == EventEntity.KIND_PERIOD) {
                                if (title.isBlank()) title = "经期"
                                remindDays = remindDays?.coerceAtMost(7)
                            }
                        },
                    )
                }

                if (kind == EventEntity.KIND_PERIOD) {
                    periodFormItems(
                        isNew = eventId <= 0,
                        title = title,
                        onTitle = {
                            title = it
                            titleError = false
                        },
                        titleError = titleError,
                        iconKey = iconKey,
                        onPickIcon = { showIconPicker = true },
                        startDate = solarDate,
                        onPickDate = { showSolarPicker = true },
                        startDateError = periodDateError,
                        latestStart = editing?.let { LocalDate.ofEpochDay(it.dateEpochDay) },
                        cycleLength = cycleLength,
                        onCycleLength = { cycleLength = it },
                        periodLength = periodLength,
                        onPeriodLength = { periodLength = it },
                        remindDays = remindDays,
                        onRemindDays = { days ->
                            remindDays = days
                            if (days != null) ensureNotificationPermission()
                        },
                        showFertility = showFertility,
                        onShowFertility = viewModel::setPeriodFertilityVisible,
                        note = note,
                        onNote = { note = it },
                    )
                } else {
                // 1. 基本信息卡片：标题输入 + 3D Emoji 快捷选择
                item {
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
                                // 3D 图标预览与选择器入口
                                val selectedIcon = eventIconOf(iconKey)
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .border(
                                            width = if (selectedIcon != null) 1.5.dp else 0.8.dp,
                                            color = if (selectedIcon != null) MaterialTheme.colorScheme.primary
                                            else AppHairline,
                                            shape = RoundedCornerShape(4.dp),
                                        )
                                        .clickable { showIconPicker = true },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selectedIcon != null) {
                                        Image(
                                            painter = painterResource(selectedIcon.resId),
                                            contentDescription = selectedIcon.label,
                                            modifier = Modifier.size(40.dp),
                                        )
                                    } else {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                Icons.Filled.EmojiEmotions,
                                                contentDescription = "选择图标",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(24.dp),
                                            )
                                            Text(
                                                "图标",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }

                                // 纪念日名称输入框
                                OutlinedTextField(
                                    value = title,
                                    onValueChange = {
                                        title = it
                                        titleError = false
                                    },
                                    label = { Text("纪念日名称") },
                                    placeholder = { Text("例如：相恋纪念日、妈妈生日") },
                                    isError = titleError,
                                    supportingText = if (titleError) {
                                        { Text("请输入名称") }
                                    } else null,
                                    singleLine = true,
                                    shape = RoundedCornerShape(2.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // 2. 日期与日历卡片：公历/农历切换 + 大号可点击日期框 + 每年重复开关
                item {
                    CardSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(3.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        borderColor = AppHairline,
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Kicker("日期设定")
                            Spacer(Modifier.height(14.dp))

                            // 公历 / 农历分段切换
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = !isLunar,
                                    onClick = { isLunar = false },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = 0,
                                        count = 2,
                                        baseShape = RoundedCornerShape(2.dp),
                                    ),
                                    colors = segColors,
                                ) {
                                    Text("公历 (阳历)", style = MaterialTheme.typography.labelMedium)
                                }
                                SegmentedButton(
                                    selected = isLunar,
                                    onClick = { isLunar = true },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = 1,
                                        count = 2,
                                        baseShape = RoundedCornerShape(2.dp),
                                    ),
                                    colors = segColors,
                                ) {
                                    Text("农历 (阴历)", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            // 大号日期展示卡片（点击呼出选择器）
                            Surface(
                                shape = RoundedCornerShape(2.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(0.8.dp, AppHairline),
                                onClick = {
                                    if (isLunar) showLunarPicker = true else showSolarPicker = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Filled.DateRange,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Kicker(if (isLunar) "农历日期" else "公历日期")
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            if (isLunar) {
                                                "农历 " + DateEngine.lunarMonthDayText(lunarMonth, lunarDay, lunarYear)
                                            } else {
                                                "${solarDate.year}年 ${solarDate.monthValue}月 ${solarDate.dayOfMonth}日"
                                            },
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "修改日期",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            // 农历日期在该年不存在时（农历月异常）明确报错，不静默改写
                            if (lunarDateError) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "这个农历日期在这一年不存在，请重新选择",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(start = 4.dp),
                                )
                            }

                            Spacer(Modifier.height(14.dp))
                            Rule()

                            // 每年重复开关
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Filled.Repeat,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "每年重复",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "生日、纪念日开启；一次性事件（如考试）关闭",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                GlassSwitch(
                                    checked = repeatYearly,
                                    onCheckedChange = { repeatYearly = it },
                                )
                            }
                        }
                    }
                }

                // 3. 计时与提醒规则卡片
                item {
                    CardSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(3.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        borderColor = AppHairline,
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Kicker("计时与提醒")
                            Spacer(Modifier.height(14.dp))

                            // 计时方式
                            Kicker("计时方向")
                            Spacer(Modifier.height(8.dp))
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                SegmentedButton(
                                    selected = !countUp,
                                    onClick = { countUp = false },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = 0,
                                        count = 2,
                                        baseShape = RoundedCornerShape(2.dp),
                                    ),
                                    colors = segColors,
                                ) {
                                    Text("倒计时 (还剩 X 天)", style = MaterialTheme.typography.labelMedium)
                                }
                                SegmentedButton(
                                    selected = countUp,
                                    onClick = { countUp = true },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = 1,
                                        count = 2,
                                        baseShape = RoundedCornerShape(2.dp),
                                    ),
                                    colors = segColors,
                                ) {
                                    Text("正计时 (已过 X 天)", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            Spacer(Modifier.height(18.dp))

                            // 提前提醒
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.Notifications,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Kicker("提前提醒")
                            }
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    null to "不提醒",
                                    0 to "当天",
                                    1 to "提前 1 天",
                                    3 to "提前 3 天",
                                    7 to "提前 7 天",
                                    30 to "提前 30 天",
                                ).forEach { (value, label) ->
                                    PaperChip(
                                        label = label,
                                        selected = remindDays == value,
                                        onClick = {
                                            remindDays = value
                                            if (value != null) ensureNotificationPermission()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. 分类卡片
                item {
                    CardSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(3.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        borderColor = AppHairline,
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Kicker("所属分类")
                            Spacer(Modifier.height(12.dp))
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(categories.size) { index ->
                                    val category = categories[index]
                                    val isSelected = categoryId == category.id
                                    val catColor = colorOf(category.color)
                                    PaperChip(
                                        label = category.name,
                                        selected = isSelected,
                                        onClick = { categoryId = category.id },
                                        leading = {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                        else catColor
                                                    ),
                                            )
                                        },
                                    )
                                }
                                item {
                                    PaperChip(
                                        label = "新建分类",
                                        selected = false,
                                        onClick = { showCategoryDialog = true },
                                        leading = {
                                            Icon(
                                                Icons.Filled.Add,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. 备注卡片
                item {
                    CardSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(3.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        borderColor = AppHairline,
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Kicker("备忘与故事")
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = note,
                                onValueChange = { note = it },
                                placeholder = { Text("记录下当时的感动、心愿或备忘事项（选填）...") },
                                minLines = 3,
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

                // 6. 底部保存 CTA 按钮
                item {
                    Spacer(Modifier.height(4.dp))
                    GlassPillButton(
                        enabled = !saving,
                        onClick = {
                            if (saving) return@GlassPillButton
                            if (title.isBlank()) {
                                titleError = true
                                return@GlassPillButton
                            }
                            val isPeriodKind = kind == EventEntity.KIND_PERIOD
                            // 经期条目的「上次开始日期」不能是未来
                            if (isPeriodKind && eventId <= 0 && solarDate.isAfter(LocalDate.now())) {
                                periodDateError = true
                                return@GlassPillButton
                            }
                            periodDateError = false
                            val resolvedSolar = when {
                                // 编辑经期条目时日期由周期记录决定，保持原值不动
                                isPeriodKind && eventId > 0 ->
                                    LocalDate.ofEpochDay(editing?.dateEpochDay ?: solarDate.toEpochDay())
                                isPeriodKind -> solarDate
                                isLunar -> DateEngine.lunarDateInYear(lunarYear, lunarMonth, lunarDay)
                                else -> solarDate
                            }
                            if (resolvedSolar == null) {
                                // 农历日期在这一年不存在：宁可让用户改，也不要悄悄存成今天
                                lunarDateError = true
                                return@GlassPillButton
                            }
                            lunarDateError = false

                            val entity = (editing ?: EventEntity(
                                title = title,
                                dateEpochDay = resolvedSolar.toEpochDay(),
                            )).copy(
                                title = title.trim(),
                                dateEpochDay = resolvedSolar.toEpochDay(),
                                kind = kind,
                                cycleLengthDays = if (isPeriodKind) cycleLength else 0,
                                periodLengthDays = if (isPeriodKind) periodLength else 0,
                                isLunar = !isPeriodKind && isLunar,
                                lunarMonth = if (!isPeriodKind && isLunar) lunarMonth else 0,
                                lunarDay = if (!isPeriodKind && isLunar) lunarDay else 0,
                                repeatYearly = if (isPeriodKind) false else repeatYearly,
                                countUp = if (isPeriodKind) false else countUp,
                                categoryId = categoryId,
                                iconKey = iconKey,
                                remindDaysBefore = remindDays,
                                note = note.trim(),
                            )
                            saving = true
                            when {
                                eventId > 0 -> {
                                    viewModel.updateEvent(entity)
                                    onSaved(eventId)
                                }
                                isPeriodKind -> viewModel.addPeriodEvent(entity, solarDate) { id ->
                                    if (id > 0) {
                                        onSaved(id)
                                    } else {
                                        saving = false
                                        Toast.makeText(context, "保存失败，请重试", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                else -> viewModel.addEvent(entity) { id ->
                                    if (id > 0) {
                                        onSaved(id)
                                    } else {
                                        saving = false
                                        Toast.makeText(context, "保存失败，请重试", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                        material = GlassButtonMaterial.Tinted,
                        backdrop = backdrop,
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (kind == EventEntity.KIND_PERIOD) "保存经期" else "保存纪念日",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }

    // 公历日期选择（自定义对话框：Material3 的 DatePicker 在中文下星期标题显示不完整）
    if (showSolarPicker) {
        SolarDatePickerDialog(
            initialDate = solarDate,
            onConfirm = {
                solarDate = it
                periodDateError = false
                showSolarPicker = false
            },
            onDismiss = { showSolarPicker = false },
        )
    }

    // 农历日期选择
    if (showLunarPicker) {
        LunarPickerDialog(
            initialYear = lunarYear,
            initialMonth = lunarMonth,
            initialDay = lunarDay,
            onConfirm = { y, m, d ->
                lunarYear = y
                lunarMonth = m
                lunarDay = d
                lunarDateError = false
                showLunarPicker = false
            },
            onDismiss = { showLunarPicker = false },
        )
    }

    // 事件图标选择
    if (showIconPicker) {
        EventIconPickerDialog(
            initialKey = iconKey,
            onConfirm = {
                iconKey = it
                showIconPicker = false
            },
            onDismiss = { showIconPicker = false },
        )
    }

    // 新建分类
    if (showCategoryDialog) {
        CategoryEditDialog(
            title = "新建分类",
            initialName = "",
            initialColor = 0xFF6750A4,
            initialIcon = "category",
            onConfirm = { name, color, icon ->
                viewModel.addCategory(name, color, icon) { id ->
                    categoryId = id
                }
                showCategoryDialog = false
            },
            onDismiss = { showCategoryDialog = false },
        )
    }
}

/** 农历日期选择对话框：年 / 月（含闰月）/ 日 */
@Composable
fun LunarPickerDialog(
    initialYear: Int,
    initialMonth: Int,
    initialDay: Int,
    onConfirm: (Int, Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var year by remember { mutableStateOf(initialYear) }
    var month by remember { mutableStateOf(initialMonth) }
    var day by remember { mutableStateOf(initialDay) }
    val years = remember { (1930..2100).toList() }
    val months = remember(year) { DateEngine.lunarMonthsOf(year) }
    val maxDay = remember(year, month) { DateEngine.lunarMonthDayCount(year, month) }

    Dialog(onDismissRequest = onDismiss) {
        GlassDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text("选择农历日期", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(14.dp))
                // 实时选中的大字预览框
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(0.8.dp, AppHairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "农历 " + DateEngine.lunarMonthDayText(month, day.coerceAtMost(maxDay), year),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Kicker("年份")
                Spacer(Modifier.height(4.dp))
                WheelRow(
                    values = years,
                    selected = year,
                    display = { "${it}年" },
                    onSelect = { year = it },
                )
                Spacer(Modifier.height(8.dp))
                Kicker("月份")
                Spacer(Modifier.height(4.dp))
                WheelRow(
                    values = months,
                    selected = month,
                    display = { m ->
                        val leap = if (m < 0) "闰" else ""
                        leap + "${if (m < 0) -m else m}月"
                    },
                    onSelect = { month = it },
                )
                Spacer(Modifier.height(8.dp))
                Kicker("日期")
                Spacer(Modifier.height(4.dp))
                WheelRow(
                    values = (1..maxDay).toList(),
                    selected = day.coerceAtMost(maxDay),
                    display = { d -> DateEngine.lunarDayText(d) },
                    onSelect = { day = it },
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("取消", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.width(8.dp))
                    GlassPillButton(
                        onClick = { onConfirm(year, month, day.coerceAtMost(maxDay)) },
                        material = GlassButtonMaterial.Tinted,
                    ) {
                        Text("确定", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun WheelRow(
    values: List<Int>,
    selected: Int,
    display: (Int) -> String,
    onSelect: (Int) -> Unit,
) {
    val initialIndex = remember(values) { values.indexOf(selected).coerceAtLeast(0) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (initialIndex - 2).coerceAtLeast(0))
    LaunchedEffect(selected) {
        val idx = values.indexOf(selected)
        if (idx >= 0) {
            val isVisible = listState.layoutInfo.visibleItemsInfo.any { it.index == idx }
            if (!isVisible) listState.animateScrollToItem((idx - 2).coerceAtLeast(0))
        }
    }
    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(values.size) { index ->
            val v = values[index]
            PaperChip(
                label = display(v),
                selected = v == selected,
                onClick = { onSelect(v) },
            )
        }
    }
}

/** 分类新建/编辑对话框：名称 + 颜色 + 图标 + 实时预览 */
@Composable
fun CategoryEditDialog(
    title: String,
    initialName: String,
    initialColor: Long,
    initialIcon: String,
    onConfirm: (String, Long, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var color by remember { mutableStateOf(initialColor) }
    var icon by remember { mutableStateOf(initialIcon) }
    var nameError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        GlassDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    // 实时预览标签
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(0.8.dp, colorOf(color).copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                iconOf(icon),
                                contentDescription = null,
                                tint = colorOf(color),
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                name.ifBlank { "分类名称预览" },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            nameError = false
                        },
                        label = { Text("分类名称") },
                        placeholder = { Text("例如：工作、恋爱、旅行") },
                        isError = nameError,
                        supportingText = if (nameError) {
                            { Text("请输入分类名称") }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(Modifier.height(14.dp))
                    Kicker("主题颜色")
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(CategoryColorOptions.size) { index ->
                            val c = CategoryColorOptions[index]
                            val isSelected = c == color
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colorOf(c))
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.8.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else AppHairline,
                                        shape = RoundedCornerShape(8.dp),
                                    )
                                    .clickable { color = c },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = onColor(colorOf(c)),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Kicker("专属图标")
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(CategoryIconOptions.size) { index ->
                            val (key, vector) = CategoryIconOptions[index]
                            val isSelected = key == icon
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.8.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else AppHairline,
                                        shape = RoundedCornerShape(8.dp),
                                    )
                                    .clickable { icon = key },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    vector,
                                    contentDescription = key,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("取消", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.width(8.dp))
                    GlassPillButton(
                        onClick = {
                            if (name.isBlank()) {
                                nameError = true
                            } else {
                                onConfirm(name.trim(), color, icon)
                            }
                        },
                        material = GlassButtonMaterial.Tinted,
                    ) {
                        Text("保存", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/** 事件图标选择对话框：支持搜索与按需懒加载分组展示 */
@Composable
fun EventIconPickerDialog(
    initialKey: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedKey by remember { mutableStateOf(initialKey) }
    var filterQuery by remember { mutableStateOf("") }
    val filteredGroups = remember(filterQuery) {
        val q = filterQuery.trim()
        if (q.isEmpty()) EventIconGroups
        else EventIconGroups.mapNotNull { (group, icons) ->
            val hits = icons.filter {
                it.label.contains(q, ignoreCase = true) ||
                    it.key.contains(q, ignoreCase = true) ||
                    group.contains(q, ignoreCase = true)
            }
            if (hits.isEmpty()) null else group to hits
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        GlassDialogSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text("选择 3D 图标", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = {
                        Text(
                            "搜索图标（如：生日、考试）",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(52.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                ) {
                    if (filterQuery.isBlank()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Row {
                                PaperChip(
                                    label = "不使用图标",
                                    selected = selectedKey.isEmpty(),
                                    onClick = { selectedKey = "" },
                                )
                            }
                        }
                    }
                    filteredGroups.forEach { (groupName, icons) ->
                        item(key = "hdr-$groupName", span = { GridItemSpan(maxLineSpan) }) {
                            Column {
                                Spacer(Modifier.height(4.dp))
                                Kicker(groupName)
                            }
                        }
                        items(icons, key = { it.key }) { icon ->
                            val selected = icon.key == selectedKey
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                    .border(
                                        width = if (selected) 1.5.dp else 0.8.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else AppHairline,
                                        shape = RoundedCornerShape(8.dp),
                                    )
                                    .clickable {
                                        selectedKey = if (selected) "" else icon.key
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    painter = painterResource(icon.resId),
                                    contentDescription = icon.label,
                                    modifier = Modifier.size(36.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("取消", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.width(8.dp))
                    GlassPillButton(
                        onClick = { onConfirm(selectedKey) },
                        material = GlassButtonMaterial.Tinted,
                    ) {
                        Text("确定", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
