package com.ailisi.jinianri.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridItemInfo
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.ailisi.jinianri.data.CategoryEntity
import com.ailisi.jinianri.domain.DateEngine
import com.ailisi.jinianri.ui.EventCard
import com.ailisi.jinianri.ui.MainViewModel
import com.ailisi.jinianri.ui.components.CardSurface
import com.ailisi.jinianri.ui.components.ClayMark
import com.ailisi.jinianri.ui.components.GlassBackdrop
import com.ailisi.jinianri.ui.components.Kicker
import com.ailisi.jinianri.ui.components.LocalBackdrop
import com.ailisi.jinianri.ui.components.Rule
import com.ailisi.jinianri.ui.components.colorOf
import com.ailisi.jinianri.ui.components.eventIconOf
import com.ailisi.jinianri.ui.components.iconOf
import com.ailisi.jinianri.ui.components.readableCategoryColor
import com.ailisi.jinianri.ui.liquid.GlassButtonMaterial
import com.ailisi.jinianri.ui.liquid.GlassPillButton
import com.ailisi.jinianri.ui.liquid.LiquidGlassTokens
import com.ailisi.jinianri.ui.theme.AppHairline
import com.ailisi.jinianri.ui.theme.AppMuted
import com.ailisi.jinianri.ui.theme.AppNumberStyle
import com.ailisi.jinianri.ui.theme.AppSerif
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.DayOfWeek
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onAddEvent: () -> Unit,
    onOpenEvent: (Long) -> Unit,
) {
    val cards by viewModel.filteredCards.collectAsState()
    val loaded by viewModel.loaded.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val selected by viewModel.selectedCategoryId.collectAsState()
    val cardMode by viewModel.cardMode.collectAsState()
    val hasCustomSort by viewModel.hasCustomSortOrder.collectAsState()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // 跟随应用回到前台刷新，跨过午夜后不会还显示昨天的日期
    val today by viewModel.today.collectAsState()
    val weekDay = remember(today) {
        when (today.dayOfWeek) {
            DayOfWeek.MONDAY -> "周一"
            DayOfWeek.TUESDAY -> "周二"
            DayOfWeek.WEDNESDAY -> "周三"
            DayOfWeek.THURSDAY -> "周四"
            DayOfWeek.FRIDAY -> "周五"
            DayOfWeek.SATURDAY -> "周六"
            DayOfWeek.SUNDAY -> "周日"
            else -> ""
        }
    }
    val dateSubtitle = remember(today) {
        "${today.monthValue}月${today.dayOfMonth}日 $weekDay · 农历${DateEngine.lunarTextOf(today)}"
    }

    // 所有卡片统一尺寸、都可长按拖动排序
    val displayCards = cards

    val gridState = rememberLazyStaggeredGridState()
    val dragController = rememberCardDragController(gridState)
    val listBackdrop = rememberLayerBackdrop()
    val containerCoordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    val itemCoordinates = remember { mutableMapOf<Long, LayoutCoordinates>() }
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    // 事件被删除后清掉它的坐标缓存，避免长期攥着已失效的布局节点。
    // key 用 id 集合而不是整个 cards：回前台刷新「今天」会让 cards 产生新实例，
    // 用列表做 key 会白白重启这个协程，与玻璃录制层的重组交错时造成闪屏。
    val aliveIds = remember(cards) { cards.mapTo(mutableSetOf()) { it.event.id } }
    LaunchedEffect(aliveIds) {
        itemCoordinates.keys.retainAll(aliveIds)
    }

    GlassBackdrop { backdrop ->
        val dragBackdrop = rememberCombinedBackdrop(backdrop, listBackdrop)
        Scaffold(
            containerColor = Color.Transparent,
            // 顶部的状态栏避让由内容自己处理（见下方 Column 的 statusBarsPadding），
            // 这里把 Scaffold 的默认 insets 关掉：它会在回到前台时因系统栏 insets
            // 重新分发而跳动一次，整屏内容跟着重排，看起来就是闪一下。
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                floatingActionButton = {
                    GlassFab(
                        onClick = onAddEvent,
                        backdrop = dragBackdrop,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .padding(bottom = 86.dp, end = 4.dp),
                    )
                },
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .statusBarsPadding(),
            ) {
                Spacer(Modifier.height(14.dp))

                // 顶部标题栏 + 日期 + 视图切换胶囊
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Kicker("JINIANRI · 纪念日")
                        Spacer(Modifier.height(7.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "纪念日",
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.width(9.dp))
                            Kicker(
                                // 还没读到数据时不要显示 0，否则看起来像数据丢了
                                text = if (loaded) "${cards.size} 条" else "—",
                                modifier = Modifier.padding(bottom = 7.dp),
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = dateSubtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = AppMuted,
                        )
                    }

                    // 视图切换：两个安静的字形，选中项下面一条短墨线
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ViewModeButton(
                            icon = Icons.Filled.GridView,
                            label = "网格视图",
                            selected = cardMode,
                            onClick = { if (!cardMode) viewModel.toggleCardMode() },
                        )
                        ViewModeButton(
                            icon = Icons.Filled.ViewAgenda,
                            label = "列表视图",
                            selected = !cardMode,
                            onClick = { if (cardMode) viewModel.toggleCardMode() },
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Rule(Modifier.padding(horizontal = 22.dp))
                Spacer(Modifier.height(2.dp))

                // 搜索框：纯白底色、细微浅边、清空按钮
                SearchField(
                    value = query,
                    onValueChange = viewModel::setSearch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp),
                )

                Spacer(Modifier.height(10.dp))

                // 分类标签栏
                CategoryChipsRow(
                    categories = categories,
                    selectedId = selected,
                    hasCustomSort = hasCustomSort,
                    onSelect = viewModel::selectCategory,
                    onResetSort = viewModel::resetCustomSortOrder,
                )

                Spacer(Modifier.height(8.dp))

                // 内容区：空状态 / 支持长按拖动排序的流式布局（网格与列表共用一套拖拽逻辑）
                // 首次读到数据之前不展示空状态，否则冷启动会闪一下「还没有纪念日」
                if (cards.isEmpty() && !loaded) {
                    Box(Modifier.fillMaxWidth().weight(1f)) {}
                } else if (cards.isEmpty()) {
                    EmptyHint(
                        hasQuery = query.isNotEmpty() || selected != null,
                        backdrop = backdrop,
                        onAdd = onAddEvent,
                        onClearFilter = {
                            viewModel.setSearch("")
                            viewModel.selectCategory(null)
                        },
                    )
                } else {
                    val cardsById = remember(displayCards) { displayCards.associateBy { it.event.id } }
                    val displayIds = remember(displayCards) { displayCards.map { it.event.id } }
                    LaunchedEffect(displayIds) { dragController.updateBase(displayIds) }
                    dragController.onDrop = viewModel::reorderCards
                    dragController.onSwap = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    val orderedCards = (dragController.orderIds ?: displayIds).mapNotNull { cardsById[it] }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .onGloballyPositioned { containerCoordinates.value = it }
                            .pointerInput(dragController, gridState, haptics, density, bottomInset) {
                                val swapHysteresisPx = with(density) { 18.dp.toPx() }
                                val autoScrollTopPx = with(density) { 64.dp.toPx() }
                                val autoScrollBottomPx = with(density) { (164.dp + bottomInset).toPx() }
                                val autoScrollBottomFullPx = with(density) { (86.dp + bottomInset).toPx() }
                                val autoScrollMaxPxPerSec = with(density) { 760.dp.toPx() }
                                dragController.configureMetrics(
                                    swapHysteresisPx = swapHysteresisPx,
                                    autoScrollTopThresholdPx = autoScrollTopPx,
                                    autoScrollBottomThresholdPx = autoScrollBottomPx,
                                    autoScrollBottomFullZonePx = autoScrollBottomFullPx,
                                    autoScrollMaxPxPerSec = autoScrollMaxPxPerSec,
                                )
                                awaitEachGesture {
                                    // 在 Initial 阶段先采集惯性滚动状态与消费标记，再越过当前 DOWN 的 Main 阶段：
                                    // Compose 的 PointerInputChange 在三阶段间是同一可变实例，必须提前快照 isConsumed，
                                    // 否则卡片 clickable 在 Main 消费后会让 downInitial.isConsumed 也变成 true。
                                    val downInitial = awaitFirstDown(
                                        requireUnconsumed = false,
                                        pass = PointerEventPass.Initial,
                                    )
                                    val wasScrolling = gridState.isScrollInProgress
                                    val wasInitialConsumed = downInitial.isConsumed
                                    val downMain = awaitPointerEvent(PointerEventPass.Main)
                                        .changes
                                        .firstOrNull { it.id == downInitial.id }
                                        ?: return@awaitEachGesture
                                    if (wasScrolling || wasInitialConsumed || dragController.settling || !downMain.pressed) {
                                        return@awaitEachGesture
                                    }
                                    val longPress = awaitLongPressOrNull(downMain) ?: return@awaitEachGesture
                                    val picked = hitTestVisibleCard(
                                        containerPos = longPress.position,
                                        containerCoords = containerCoordinates.value,
                                        visibleItems = gridState.layoutInfo.visibleItemsInfo,
                                        itemCoordinates = itemCoordinates,
                                        workingIds = dragController.workingIds,
                                    ) ?: return@awaitEachGesture

                                    dragController.start(
                                        id = picked.id,
                                        topLeft = picked.topLeft,
                                        layoutOffset = picked.layoutOffset,
                                        pointerPos = longPress.position,
                                        size = picked.size,
                                    )
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)

                                    var cancelled = false
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == downMain.id }
                                        if (change == null) {
                                            cancelled = true
                                            break
                                        }
                                        if (!change.pressed) {
                                            change.consume()
                                            break
                                        }
                                        if (change.position != change.previousPosition) {
                                            dragController.onPointerMove(change.position)
                                        }
                                        change.consume()
                                    }
                                    if (cancelled) dragController.cancel() else dragController.end()
                                }
                            }
                    ) {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(if (cardMode) 2 else 1),
                            state = gridState,
                            userScrollEnabled = !dragController.isDragging,
                            modifier = Modifier
                                .fillMaxSize()
                                .layerBackdrop(listBackdrop),
                            contentPadding = PaddingValues(
                                start = 22.dp, end = 22.dp, top = 4.dp, bottom = bottomInset + 116.dp,
                            ),
                            verticalItemSpacing = if (cardMode) 12.dp else 10.dp,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(orderedCards, key = { it.event.id }) { card ->
                                val isDragging = dragController.draggingId == card.event.id
                                val itemModifier = Modifier
                                    .then(
                                        if (dragController.isDragging) Modifier
                                        else Modifier.animateItem()
                                    )
                                    .alpha(if (isDragging) 0f else 1f)
                                    .onGloballyPositioned { itemCoordinates[card.event.id] = it }
                                val openCard = {
                                    if (!dragController.isDragging && !dragController.settling) {
                                        onOpenEvent(card.event.id)
                                    }
                                }
                                if (cardMode) {
                                    EventGridCard(
                                        card = card,
                                        categories = categories,
                                        onClick = openCard,
                                        modifier = itemModifier,
                                    )
                                } else {
                                    EventRow(
                                        card = card,
                                        categories = categories,
                                        onClick = openCard,
                                        modifier = itemModifier,
                                    )
                                }
                            }
                        }

                        // 悬浮的液态玻璃卡片：外层直接按容器坐标 1:1 跟手移动，避免项换位导致的偏移跳变
                        CardDragOverlay(
                            controller = dragController,
                            cardsById = cardsById,
                            categories = categories,
                            cardMode = cardMode,
                            backdrop = dragBackdrop,
                        )
                    }
                }
            }
        }
    }
}

/** 页眉右侧的视图切换：选中项用短墨线标记 */
@Composable
private fun ViewModeButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(38.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) readableCategoryColor(MaterialTheme.colorScheme.primary)
            else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.height(5.dp))
        Box(
            Modifier
                .width(if (selected) 16.dp else 0.dp)
                .height(1.5.dp)
                .background(readableCategoryColor(MaterialTheme.colorScheme.primary))
        )
    }
}

/** 搜索：一条下划线，像在纸页上写字 */
@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.Search,
                contentDescription = null,
                tint = AppMuted,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        "搜索事件、分类、备注...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            AnimatedVisibility(
                visible = value.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.size(24.dp),
                ) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "清空搜索",
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
        Rule()
    }
}

/** 分类栏：一排文字，选中项下面一条墨线；不再用胶囊 */
@Composable
private fun CategoryChipsRow(
    categories: List<CategoryEntity>,
    selectedId: Long?,
    hasCustomSort: Boolean,
    onSelect: (Long?) -> Unit,
    onResetSort: () -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            CategoryChip(
                label = "全部",
                selected = selectedId == null,
                onClick = { onSelect(null) },
            )
        }
        items(categories, key = { it.id }) { category ->
            CategoryChip(
                label = category.name,
                selected = selectedId == category.id,
                dotColor = colorOf(category.color),
                onClick = { onSelect(category.id) },
            )
        }
        if (hasCustomSort) {
            item(key = "reset-sort") {
                CategoryChip(
                    label = "恢复默认排序",
                    selected = false,
                    onClick = onResetSort,
                )
            }
        }
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    dotColor: Color? = null,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(top = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(dotColor.copy(alpha = if (selected) 1f else 0.7f)),
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) MaterialTheme.colorScheme.onSurface else AppMuted,
            )
        }
        Spacer(Modifier.height(7.dp))
        Box(
            Modifier
                .width(if (selected) 18.dp else 0.dp)
                .height(1.5.dp)
                .background(readableCategoryColor(MaterialTheme.colorScheme.primary))
        )
    }
}

/** 事件列表卡片：左色条 + 极简纯白（Todoist / Linear 风格） */
@Composable
private fun EventRow(
    card: EventCard,
    categories: List<CategoryEntity>,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    glassLift: Float = 0f,
    glassLiftProvider: (() -> Float)? = null,
    glass: Boolean = false,
) {
    // 经期条目：同一张卡片，内容换成经期状态
    if (card.period != null) {
        PeriodRow(
            card = card,
            onClick = onClick,
            modifier = modifier,
            glassLift = glassLift,
            glassLiftProvider = glassLiftProvider,
            glass = glass,
        )
        return
    }
    val category = categories.firstOrNull { it.id == card.event.categoryId }
    val catColor = category?.let { colorOf(it.color) } ?: MaterialTheme.colorScheme.primary
    val eventIcon = eventIconOf(card.event.iconKey)
    val isPast = !card.event.countUp && card.daysUntil < 0
    val number = if (card.event.countUp) card.daysSince else abs(card.daysUntil)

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
            // 图标直接放在纸面上，不加色块底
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
                        imageVector = iconOf(category?.icon ?: "category"),
                        contentDescription = null,
                        tint = readableCategoryColor(catColor),
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Spacer(Modifier.width(13.dp))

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (category != null) {
                        Box(
                            Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(catColor.copy(alpha = 0.85f))
                        )
                        Spacer(Modifier.width(5.dp))
                        Kicker(category.name)
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(
                        text = buildString {
                            append(gridDateTextOf(card))
                            if (card.event.repeatYearly) append("，每年")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            // 天数：衬线数字，右侧对齐
            if (card.isToday) {
                Text(
                    text = "今天",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = AppSerif),
                    color = readableCategoryColor(MaterialTheme.colorScheme.primary),
                )
            } else {
                Column(horizontalAlignment = Alignment.End) {
                    Kicker(
                        text = if (card.event.countUp) "已经" else if (isPast) "已过去" else "还有",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$number",
                            style = AppNumberStyle.copy(
                                fontSize = 27.sp,
                                lineHeight = 29.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "天",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

/** 双列网格卡片：顶部色条 + 原始布局（分类标签 + 数字 + Emoji 右下） */
@Composable
private fun EventGridCard(
    card: EventCard,
    categories: List<CategoryEntity>,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    glassLift: Float = 0f,
    glassLiftProvider: (() -> Float)? = null,
    glass: Boolean = false,
) {
    // 经期条目：同一张卡片，内容换成经期状态
    if (card.period != null) {
        PeriodGridCard(
            card = card,
            onClick = onClick,
            modifier = modifier,
            glassLift = glassLift,
            glassLiftProvider = glassLiftProvider,
            glass = glass,
        )
        return
    }
    val category = categories.firstOrNull { it.id == card.event.categoryId }
    val catColor = category?.let { colorOf(it.color) } ?: MaterialTheme.colorScheme.primary
    val eventIcon = eventIconOf(card.event.iconKey)
    val isPast = !card.event.countUp && card.daysUntil < 0
    val number = if (card.event.countUp) card.daysSince else abs(card.daysUntil)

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
                .padding(16.dp)
        ) {
            // 顶栏：分类小字 + 图标
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (category != null) {
                    Box(
                        Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(catColor.copy(alpha = 0.85f))
                    )
                    Spacer(Modifier.width(6.dp))
                    Kicker(category.name)
                } else {
                    Kicker("未分类", color = MaterialTheme.colorScheme.outline)
                }
                Spacer(Modifier.weight(1f))
                if (eventIcon != null) {
                    Image(
                        painter = painterResource(eventIcon.resId),
                        contentDescription = eventIcon.label,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(Modifier.height(13.dp))

            Text(
                text = card.event.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 19.sp,
                    lineHeight = 25.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(12.dp))

            if (card.isToday) {
                Text(
                    text = "今天",
                    style = MaterialTheme.typography.headlineSmall,
                    color = readableCategoryColor(MaterialTheme.colorScheme.primary),
                )
            } else {
                Kicker(
                    text = if (card.event.countUp) "已经" else if (isPast) "已过去" else "还有",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$number",
                        style = AppNumberStyle.copy(
                            fontSize = 34.sp,
                            lineHeight = 38.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "天",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = buildString {
                    append(gridDateTextOf(card))
                    if (card.event.repeatYearly) append("，每年")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

/** 卡片脚注：农历事件显示农历（使用目标日实际所属农历年），其余显示目标公历日期 */
private fun gridDateTextOf(card: EventCard): String {
    val d = card.nextDate
    return if (card.event.isLunar) {
        val lunarYear = DateEngine.toLunar(d).first
        "农历 " + DateEngine.lunarMonthDayText(card.event.lunarMonth, card.event.lunarDay, lunarYear)
    } else {
        "%d年%02d月%02d日".format(d.year, d.monthValue, d.dayOfMonth)
    }
}

/** 「已经 N 天」还是「还有 N 天」 */
fun daysTextOf(card: EventCard): String = when {
    card.event.countUp -> "已经 ${card.daysSince} 天"
    card.daysUntil == 0L -> "就是今天"
    card.daysUntil < 0 -> "已经 ${-card.daysUntil} 天"
    else -> "还有 ${card.daysUntil} 天"
}

@Composable
private fun EmptyHint(
    hasQuery: Boolean,
    backdrop: Backdrop?,
    onAdd: () -> Unit,
    onClearFilter: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ClayMark(modifier = Modifier.size(if (hasQuery) 34.dp else 52.dp))
        Spacer(Modifier.height(22.dp))
        Text(
            text = if (hasQuery) "没有找到" else "还没有记录",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (hasQuery) "换个关键词，或切换其他分类" else "把值得记住的日子写下来，从这里开始",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(horizontal = 36.dp),
        )
        Spacer(Modifier.height(26.dp))
        if (hasQuery) {
            GlassPillButton(
                onClick = onClearFilter,
                material = GlassButtonMaterial.Clear,
                backdrop = backdrop,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            ) {
                Text(
                    "清除筛选条件",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        } else {
            GlassPillButton(
                onClick = onAdd,
                material = GlassButtonMaterial.Tinted,
                backdrop = backdrop,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 13.dp),
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    "记下第一件事",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/** 液态玻璃悬浮添加按钮（对应 bilalgursen/liquid-glass GlassButton Tinted + PRESS 弹簧） */
@Composable
fun GlassFab(
    onClick: () -> Unit,
    backdrop: Backdrop? = null,
    modifier: Modifier = Modifier,
) {
    GlassPillButton(
        onClick = onClick,
        material = GlassButtonMaterial.Tinted,
        backdrop = backdrop,
        shape = LiquidGlassTokens.FabShape,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier.size(56.dp),
    ) {
        Icon(
            Icons.Filled.Add,
            contentDescription = "添加纪念日",
            modifier = Modifier.size(25.dp),
        )
    }
}

private data class PickedCard(
    val id: Long,
    val topLeft: Offset,
    val layoutOffset: IntOffset,
    val size: IntSize,
)

private suspend fun AwaitPointerEventScope.awaitLongPressOrNull(
    down: PointerInputChange,
): PointerInputChange? {
    var cancelled = false
    var latest = down
    val touchSlop = viewConfiguration.touchSlop
    val timedOut = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val change = event.changes.firstOrNull { it.id == down.id }
            if (change == null || !change.pressed || change.isConsumed ||
                (change.position - down.position).getDistance() > touchSlop
            ) {
                cancelled = true
                return@withTimeoutOrNull Unit
            }
            latest = change
        }
    }
    return if (!cancelled && timedOut == null && latest.pressed) latest else null
}

private fun hitTestVisibleCard(
    containerPos: Offset,
    containerCoords: LayoutCoordinates?,
    visibleItems: List<LazyStaggeredGridItemInfo>,
    itemCoordinates: Map<Long, LayoutCoordinates>,
    workingIds: List<Long>,
): PickedCard? {
    for (info in visibleItems) {
        val key = info.key as? Long ?: continue
        if (key !in workingIds) continue
        val actual = actualPositionOf(containerCoords, itemCoordinates[key])
        val topLeft = actual ?: Offset(info.offset.x.toFloat(), info.offset.y.toFloat())
        val rect = Rect(topLeft, Size(info.size.width.toFloat(), info.size.height.toFloat()))
        if (containerPos in rect) {
            return PickedCard(id = key, topLeft = topLeft, layoutOffset = info.offset, size = info.size)
        }
    }
    return null
}

private fun actualPositionOf(
    gridCoordinates: LayoutCoordinates?,
    itemCoordinates: LayoutCoordinates?,
): Offset? {
    if (gridCoordinates == null || itemCoordinates == null) return null
    if (!gridCoordinates.isAttached || !itemCoordinates.isAttached) return null
    return gridCoordinates.localPositionOf(itemCoordinates, Offset.Zero)
}

@Composable
private fun rememberCardDragController(gridState: LazyStaggeredGridState): CardDragController {
    val scope = rememberCoroutineScope()
    return remember(gridState, scope) { CardDragController(gridState, scope) }
}

/**
 * 首页卡片拖拽排序控制器：容器级长按拾起 → 1:1 绝对坐标跟手移动 → 迟滞防抖换位 → 平滑落位持久化。
 */
@Stable
private class CardDragController(
    private val gridState: LazyStaggeredGridState,
    private val scope: CoroutineScope,
) {
    /** 拖动过程中的临时顺序（卡片 id）；为空时使用外部（数据库）顺序 */
    var orderIds: List<Long>? by mutableStateOf(null)
        private set

    /** 正在拖动的卡片 id */
    var draggingId: Long? by mutableStateOf(null)
        private set

    /** 被拖动卡片的尺寸 */
    var draggingSize: IntSize by mutableStateOf(IntSize.Zero)
        private set

    /** 悬浮卡片左上角在容器坐标系中的位置 */
    var overlayOffset: Offset by mutableStateOf(Offset.Zero)
        private set

    /** 是否正在落位动画 */
    var settling: Boolean by mutableStateOf(false)
        private set

    private var settleStartOffset: Offset = Offset.Zero
    private var settleTarget: Offset = Offset.Zero
    private var settleCommit: Boolean = false
    private val settleProgress = Animatable(0f)
    private val liftAnimation = Animatable(0f)

    /** 玻璃提升量：1 = 悬空折射态，0 = 静止态 */
    val lift: Float get() = liftAnimation.value

    /** 拖动排序提交回调（参数为可见卡片的新顺序） */
    var onDrop: ((List<Long>) -> Unit)? = null
    /** 卡片发生换位时的震动/反馈回调 */
    var onSwap: (() -> Unit)? = null

    private var baseIds: List<Long> = emptyList()
    private var grabOffset = Offset.Zero
    private var pointer = Offset.Zero
    private var boundsDelta = Offset.Zero
    private var autoScrollJob: Job? = null

    private var swapHysteresisPx = 48f
    private var autoScrollTopThresholdPx = 140f
    private var autoScrollBottomThresholdPx = 420f
    private var autoScrollBottomFullZonePx = 240f
    private var autoScrollMaxPxPerSec = 1800f
    private var lastSwapTargetKey: Long? = null
    private var lastSwapPointer = Offset.Zero
    private var lastSwapDirection = 0
    private var scrollDeltaSinceSwap = 0f
    private var currentAutoScrollDir = 0

    val isDragging: Boolean get() = draggingId != null

    /** 当前生效的卡片顺序 */
    val workingIds: List<Long> get() = orderIds ?: baseIds

    fun configureMetrics(
        swapHysteresisPx: Float,
        autoScrollTopThresholdPx: Float,
        autoScrollBottomThresholdPx: Float,
        autoScrollBottomFullZonePx: Float,
        autoScrollMaxPxPerSec: Float,
    ) {
        this.swapHysteresisPx = swapHysteresisPx
        this.autoScrollTopThresholdPx = autoScrollTopThresholdPx
        this.autoScrollBottomThresholdPx = autoScrollBottomThresholdPx
        this.autoScrollBottomFullZonePx = autoScrollBottomFullZonePx
        this.autoScrollMaxPxPerSec = autoScrollMaxPxPerSec
    }

    fun currentOverlayOffset(): Offset {
        if (!settling) return overlayOffset
        val id = draggingId
        val target = if (settleCommit && id != null) {
            destinationIn(id, orderIds ?: baseIds) ?: settleTarget
        } else {
            settleTarget
        }
        val t = settleProgress.value.coerceIn(0f, 1f)
        return Offset(
            lerp(settleStartOffset.x, target.x, t),
            lerp(settleStartOffset.y, target.y, t),
        )
    }

    fun updateBase(ids: List<Long>) {
        baseIds = ids
        val current = orderIds ?: return
        val setChanged = current.toSet() != ids.toSet()
        val committed = draggingId == null && current == ids
        if (setChanged || committed) {
            orderIds = null
        }
    }

    fun start(
        id: Long,
        topLeft: Offset,
        layoutOffset: IntOffset,
        pointerPos: Offset,
        size: IntSize,
    ) {
        if (draggingId != null) return
        val ids = workingIds
        if (id !in ids) return
        orderIds = ids
        draggingId = id
        draggingSize = size
        boundsDelta = topLeft - Offset(layoutOffset.x.toFloat(), layoutOffset.y.toFloat())
        grabOffset = pointerPos - topLeft
        pointer = pointerPos
        overlayOffset = topLeft
        settling = false
        settleCommit = false
        lastSwapTargetKey = null
        lastSwapPointer = pointerPos
        lastSwapDirection = 0
        scrollDeltaSinceSwap = 0f
        currentAutoScrollDir = 0
        startAutoScroll()
        scope.launch {
            settleProgress.snapTo(0f)
            liftAnimation.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 560f))
        }
    }

    /** 容器级绝对指针位置直接驱动悬浮层，消除换位引发的增量跳变 */
    fun onPointerMove(containerPos: Offset) {
        if (draggingId == null || settling) return
        pointer = containerPos
        overlayOffset = containerPos - grabOffset
        updateTarget(autoScrollDir = currentAutoScrollDir)
    }

    private fun updateTarget(autoScrollDir: Int = 0) {
        val id = draggingId ?: return
        val ids = orderIds ?: return
        val visible = gridState.layoutInfo.visibleItemsInfo
        if (visible.isEmpty()) return

        // 等上一轮换位真正完成 Compose 布局后再做下一次碰撞判定，避免读到旧槽位坐标来回互换
        val layoutSynced = visible.all { info ->
            val key = info.key as? Long ?: return@all false
            ids.getOrNull(info.index) == key
        }
        if (!layoutSynced) return

        val from = ids.indexOf(id)
        if (from < 0) return

        val probe = overlayOffset + Offset(
            draggingSize.width / 2f,
            draggingSize.height / 2f,
        )
        val minTop = visible.minOf { it.offset.y.toFloat() + boundsDelta.y }
        val maxBottom = visible.maxOf { (it.offset.y + it.size.height).toFloat() + boundsDelta.y }

        val hitKey: Long? = when {
            !gridState.canScrollForward &&
                (probe.y >= maxBottom || (autoScrollDir > 0 && pointer.y >= maxBottom - draggingSize.height * 0.25f)) ->
                ids.lastOrNull()?.takeIf { it != id }
            !gridState.canScrollBackward &&
                (probe.y <= minTop || (autoScrollDir < 0 && pointer.y <= minTop + draggingSize.height * 0.25f)) ->
                ids.firstOrNull()?.takeIf { it != id }
            else -> visible.firstOrNull { info ->
                val key = info.key as? Long
                key != null && key != id && key in ids &&
                    probe in info.bounds().translate(boundsDelta)
            }?.key as? Long
        }

        if (hitKey == null) {
            if ((pointer - lastSwapPointer).getDistance() >= swapHysteresisPx) {
                lastSwapTargetKey = null
            }
            return
        }

        val to = ids.indexOf(hitKey)
        if (to < 0 || to == from) return
        val newDir = if (to > from) 1 else -1

        // 自动滚屏期间只允许顺着滚动方向推进，防止滚动时逆向回拉造成上下跳动
        if (autoScrollDir != 0 && newDir != autoScrollDir) return

        val pointerMoved = (pointer - lastSwapPointer).getDistance()
        val scrolledEnough = abs(scrollDeltaSinceSwap) >= swapHysteresisPx
        if (hitKey == lastSwapTargetKey && pointerMoved < swapHysteresisPx && !scrolledEnough) {
            return
        }
        // 刚朝某方向换位后，若手指和滚屏都还没跨过滞后距离，禁止立刻反向回弹（消除错列/不等高抖动）
        if (lastSwapDirection != 0 && newDir == -lastSwapDirection &&
            pointerMoved < swapHysteresisPx * 2f && !scrolledEnough
        ) {
            return
        }

        val next = ids.toMutableList()
        next.removeAt(from)
        next.add(to.coerceIn(0, next.size), id)

        // 始终按非拖拽项的稳定 key 锚定滚动位置，避免索引位移把列表拉回上方
        val currentFirstIdx = gridState.firstVisibleItemIndex
        val currentFirstOffset = gridState.firstVisibleItemScrollOffset
        val anchorCandidate = visible.firstOrNull { it.index == currentFirstIdx && it.key != id }
        if (anchorCandidate != null) {
            val anchorKey = anchorCandidate.key as? Long
            val nextAnchorIndex = anchorKey?.let { next.indexOf(it) } ?: -1
            if (nextAnchorIndex >= 0) {
                gridState.requestScrollToItem(nextAnchorIndex, currentFirstOffset)
            }
        } else {
            val draggedInfo = visible.firstOrNull { it.key == id }
            val fallback = visible.filter { it.key != id }.minByOrNull { it.index }
            val fallbackKey = fallback?.key as? Long
            val nextFallbackIndex = fallbackKey?.let { next.indexOf(it) } ?: -1
            if (draggedInfo != null && fallback != null && nextFallbackIndex >= 0) {
                val topContentEdge = draggedInfo.offset.y + currentFirstOffset
                val fallbackOffset = (topContentEdge - fallback.offset.y).coerceAtLeast(0)
                gridState.requestScrollToItem(nextFallbackIndex, fallbackOffset)
            }
        }

        lastSwapTargetKey = hitKey
        lastSwapPointer = pointer
        lastSwapDirection = newDir
        scrollDeltaSinceSwap = 0f
        orderIds = next
        onSwap?.invoke()
    }

    fun end() = settle(commit = true)

    fun cancel() = settle(commit = false)

    /** 拖到网格上/下边缘（避让底栏高度）时按帧时间平滑连续滚动 */
    private fun startAutoScroll() {
        autoScrollJob?.cancel()
        autoScrollJob = scope.launch {
            var lastFrameNs = 0L
            while (isActive && draggingId != null && !settling) {
                val frameNs = withFrameNanos { it }
                val dt = if (lastFrameNs == 0L) 0.016f
                else ((frameNs - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastFrameNs = frameNs

                val viewport = gridState.layoutInfo.viewportSize
                if (viewport.height <= 0) continue
                val topTh = autoScrollTopThresholdPx
                val botStart = autoScrollBottomThresholdPx.coerceAtMost(viewport.height * 0.45f)
                val botFull = autoScrollBottomFullZonePx.coerceAtMost(botStart * 0.68f)
                val rampSpan = (botStart - botFull).coerceAtLeast(1f)
                val ratio = when {
                    pointer.y < topTh -> -((topTh - pointer.y) / topTh).coerceIn(0f, 1f)
                    pointer.y > viewport.height - botStart ->
                        ((pointer.y - (viewport.height - botStart)) / rampSpan).coerceIn(0f, 1f)
                    else -> 0f
                }
                val dir = when {
                    ratio > 0f -> 1
                    ratio < 0f -> -1
                    else -> 0
                }
                currentAutoScrollDir = dir
                if (ratio != 0f) {
                    val mag = abs(ratio)
                    val easedMag = mag * (0.45f + 0.55f * mag)
                    val signedSpeed = if (ratio > 0f) easedMag else -easedMag
                    val scrolled = gridState.scrollBy(signedSpeed * autoScrollMaxPxPerSec * dt)
                    if (scrolled != 0f) {
                        scrollDeltaSinceSwap += scrolled
                        updateTarget(autoScrollDir = dir)
                    } else if ((dir > 0 && !gridState.canScrollForward) || (dir < 0 && !gridState.canScrollBackward)) {
                        updateTarget(autoScrollDir = dir)
                    }
                }
            }
            currentAutoScrollDir = 0
        }
    }

    private fun settle(commit: Boolean) {
        val id = draggingId ?: return
        if (settling) return
        settling = true
        settleCommit = commit
        currentAutoScrollDir = 0
        autoScrollJob?.cancel()
        autoScrollJob = null
        val ids = orderIds
        val changed = commit && ids != null && ids != baseIds
        val destination = if (commit) destinationIn(id, ids ?: baseIds) else null
        settleStartOffset = overlayOffset
        settleTarget = destination ?: overlayOffset
        scope.launch {
            try {
                if (changed) onDrop?.invoke(ids)
                val glide = launch {
                    settleProgress.animateTo(1f, tween(durationMillis = 135, easing = FastOutSlowInEasing))
                }
                val lower = launch {
                    liftAnimation.animateTo(0f, tween(durationMillis = 135, easing = FastOutSlowInEasing))
                }
                glide.join()
                lower.join()
            } finally {
                draggingId = null
                settling = false
                orderIds = if (changed) ids else null
            }
        }
    }

    private fun destinationIn(draggedId: Long, ids: List<Long>): Offset? {
        if (draggedId !in ids) return null
        return gridState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.key == draggedId }
            ?.let { Offset(it.offset.x.toFloat(), it.offset.y.toFloat()) + boundsDelta }
    }

    private fun LazyStaggeredGridItemInfo.bounds(): Rect = Rect(
        left = offset.x.toFloat(),
        top = offset.y.toFloat(),
        right = (offset.x + size.width).toFloat(),
        bottom = (offset.y + size.height).toFloat(),
    )
}

/** 拖拽中的悬浮玻璃卡片：placement 阶段直接读位置、GPU 层缩放，零重排零重绘抖动 */
@Composable
private fun CardDragOverlay(
    controller: CardDragController,
    cardsById: Map<Long, EventCard>,
    categories: List<CategoryEntity>,
    cardMode: Boolean,
    backdrop: Backdrop,
) {
    val draggingId = controller.draggingId ?: return
    val card = cardsById[draggingId] ?: return
    val density = LocalDensity.current
    val dragWidth = with(density) { controller.draggingSize.width.toDp() }
    val dragHeight = with(density) { controller.draggingSize.height.toDp() }

    CompositionLocalProvider(LocalBackdrop provides backdrop) {
        Box(
            modifier = Modifier
                .offset {
                    val p = controller.currentOverlayOffset()
                    IntOffset(p.x.roundToInt(), p.y.roundToInt())
                }
                .graphicsLayer {
                    val s = lerp(1f, 1.032f, controller.lift)
                    scaleX = s
                    scaleY = s
                }
                .size(dragWidth, dragHeight)
        ) {
            if (cardMode) {
                EventGridCard(
                    card = card,
                    categories = categories,
                    onClick = null,
                    glassLiftProvider = { controller.lift },
                    glass = true,
                )
            } else {
                EventRow(
                    card = card,
                    categories = categories,
                    onClick = null,
                    glassLiftProvider = { controller.lift },
                    glass = true,
                )
            }
        }
    }
}


