package com.ailisi.jinianri.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.ailisi.jinianri.JinianriApp
import com.ailisi.jinianri.data.BackupCodec
import com.ailisi.jinianri.data.CategoryEntity
import com.ailisi.jinianri.data.EventEntity
import com.ailisi.jinianri.data.JinianriBackup
import com.ailisi.jinianri.data.JinianriDatabase
import com.ailisi.jinianri.data.PeriodCycleEntity
import com.ailisi.jinianri.domain.DateEngine
import com.ailisi.jinianri.domain.Festival
import com.ailisi.jinianri.domain.PeriodCycle
import com.ailisi.jinianri.domain.PeriodEngine
import com.ailisi.jinianri.domain.PeriodPrediction
import com.ailisi.jinianri.domain.PeriodReminderWorker
import com.ailisi.jinianri.domain.PeriodRules
import com.ailisi.jinianri.domain.ReminderWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** 首页列表项：事件 + 计算好的时间信息 */
data class EventCard(
    val event: EventEntity,
    val nextDate: LocalDate,
    val daysUntil: Long,
    val daysSince: Long,
    val isToday: Boolean,
    /** 经期条目的预测状态；普通条目为 null */
    val period: PeriodPrediction? = null,
)

/** 分类 + 事件数量 */
data class CategoryWithCount(
    val category: CategoryEntity,
    val count: Int,
)

class MainViewModel(
    app: Application,
    private val savedState: SavedStateHandle,
) : AndroidViewModel(app) {
    private val repo = (app as JinianriApp).repository
    private val uiPrefs = app.getSharedPreferences("jinianri_ui", Context.MODE_PRIVATE)

    /** 首页展示模式：true = 双列卡片，false = 列表（持久化） */
    private val _cardMode = MutableStateFlow(uiPrefs.getBoolean("home_card_mode", true))
    val cardMode: StateFlow<Boolean> = _cardMode

    fun toggleCardMode() {
        val next = !_cardMode.value
        _cardMode.value = next
        uiPrefs.edit().putBoolean("home_card_mode", next).apply()
    }

    /** 主题配色 key（持久化） */
    private val _themeKey = MutableStateFlow(uiPrefs.getString("theme_key", "clay") ?: "clay")
    val themeKey: StateFlow<String> = _themeKey

    fun setTheme(key: String) {
        _themeKey.value = key
        uiPrefs.edit().putString("theme_key", key).apply()
    }

    /** 搜索关键字（随 SavedStateHandle 保留） */
    val searchQuery = MutableStateFlow(savedState.get<String>("search_query").orEmpty())

    /** 当前选中的分类筛选：null = 全部 */
    val selectedCategoryId = MutableStateFlow(
        savedState.get<Long>("selected_category_id")?.takeIf { it > 0L }
    )

    /**
     * 今天。应用回到前台时由 [refreshToday] 更新，
     * 否则跨过午夜后首页倒计时会一直停在昨天。
     */
    private val _today = MutableStateFlow(LocalDate.now())
    val today: StateFlow<LocalDate> = _today

    fun refreshToday() {
        val current = LocalDate.now()
        if (current != _today.value) _today.value = current
    }

    val categories: StateFlow<List<CategoryEntity>> =
        repo.observeCategories().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** 经期详情是否展示排卵 / 易孕期（默认展示） */
    private val _showPeriodFertility = MutableStateFlow(
        uiPrefs.getBoolean("period_show_fertility", true)
    )
    val showPeriodFertility: StateFlow<Boolean> = _showPeriodFertility

    fun setPeriodFertilityVisible(visible: Boolean) {
        _showPeriodFertility.value = visible
        uiPrefs.edit().putBoolean("period_show_fertility", visible).apply()
    }

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded

    val cards: StateFlow<List<EventCard>> =
        combine(
            repo.observeEvents(),
            repo.observePeriodCycles(),
            _today,
            _showPeriodFertility,
        ) { events, periodCycles, today, showFertility ->
            val cyclesByEvent = periodCycles.groupBy { it.eventId }
            events.map { event ->
                toCard(event, cyclesByEvent[event.id].orEmpty(), today, showFertility)
            }.sortedWith(
                compareBy(
                    { it.event.sortOrder ?: Int.MAX_VALUE },
                    { it.daysUntil },
                    { it.event.title },
                )
            )
        }
            .flowOn(Dispatchers.Default)
            .onEach { _loaded.value = true }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val hasCustomSortOrder: StateFlow<Boolean> =
        cards.map { list -> list.any { it.event.sortOrder != null } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** 普通事件走 DateEngine；经期条目走 PeriodEngine（日期由周期记录推算） */
    private fun toCard(
        event: EventEntity,
        cycles: List<PeriodCycleEntity>,
        today: LocalDate,
        showFertility: Boolean,
    ): EventCard {
        if (event.kind == EventEntity.KIND_PERIOD) {
            val prediction = PeriodEngine.predict(
                cycles = cycles.map { PeriodCycle(it.startEpochDay, it.endEpochDay) },
                today = today,
                manualCycleDays = event.cycleLengthDays,
                manualPeriodDays = event.periodLengthDays,
                showFertility = showFertility,
            )
            val expected = prediction.expectedStart
            return EventCard(
                event = event,
                nextDate = expected ?: today,
                daysUntil = expected?.let { ChronoUnit.DAYS.between(today, it) } ?: 0L,
                daysSince = prediction.ongoingDay,
                isToday = prediction.ongoing || expected == today,
                period = prediction,
            )
        }
        val timing = DateEngine.timingOf(
            dateEpochDay = event.dateEpochDay,
            repeatYearly = event.repeatYearly,
            isLunar = event.isLunar,
            lunarMonth = event.lunarMonth,
            lunarDay = event.lunarDay,
            rule = event.rule,
            today = today,
        )
        return EventCard(
            event = event,
            nextDate = timing.nextDate,
            daysUntil = timing.daysUntil,
            daysSince = timing.daysSince,
            // 正计时与详情页口径一致：即使落在周年当天也不替换成「就是今天」
            isToday = timing.daysUntil == 0L && !event.countUp,
        )
    }

    /** 筛选后的卡片：统一处理 null / 1L 未分类口径，并支持按事件名、备注或分类名搜索 */
    val filteredCards: StateFlow<List<EventCard>> =
        combine(cards, categories, searchQuery, selectedCategoryId) { list, cats, query, categoryId ->
            val catMap = cats.associateBy { it.id }
            val catIds = catMap.keys
            val q = query.trim()
            list.filter { card ->
                val evCat = card.event.categoryId
                val matchCategory = when (categoryId) {
                    null -> true
                    JinianriDatabase.UNCATEGORIZED_ID ->
                        evCat == null || evCat == JinianriDatabase.UNCATEGORIZED_ID || evCat !in catIds
                    else -> evCat == categoryId
                }
                val catName = evCat?.let { catMap[it]?.name }.orEmpty()
                val matchQuery = q.isEmpty() ||
                    card.event.title.contains(q, ignoreCase = true) ||
                    card.event.note.contains(q, ignoreCase = true) ||
                    catName.contains(q, ignoreCase = true)
                matchCategory && matchQuery
            }
        }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** 各分类下的事件数量（未分类同步统计 categoryId == null / 1L / 悬空分类） */
    val categoryCounts: StateFlow<Map<Long, Int>> =
        repo.observeEvents().combine(categories) { events, cats ->
            val ids = cats.map { it.id }.toSet()
            cats.associate { cat ->
                val count = if (cat.id == JinianriDatabase.UNCATEGORIZED_ID) {
                    events.count {
                        it.categoryId == null || it.categoryId == JinianriDatabase.UNCATEGORIZED_ID || it.categoryId !in ids
                    }
                } else {
                    events.count { it.categoryId == cat.id }
                }
                cat.id to count
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** 未分类数量 */
    val uncategorizedCount: StateFlow<Int> =
        repo.observeEvents().combine(categories) { events, cats ->
            val ids = cats.map { it.id }.toSet()
            events.count {
                it.categoryId == null || it.categoryId == JinianriDatabase.UNCATEGORIZED_ID || it.categoryId !in ids
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun setSearch(query: String) {
        searchQuery.value = query
        savedState["search_query"] = query
    }

    fun selectCategory(id: Long?) {
        selectedCategoryId.value = id
        savedState["selected_category_id"] = id ?: -1L
    }

    fun addEvent(event: EventEntity, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repo.addEvent(event)
            if (event.remindDaysBefore != null) ReminderWorker.checkSoon(getApplication())
            onDone(id)
        }
    }

    /** 批量导入选中的节日（放在默认工作线程计算历法） */
    fun importFestivals(festivals: List<Festival>, onDone: (Int) -> Unit = {}) {
        if (festivals.isEmpty()) {
            onDone(0)
            return
        }
        viewModelScope.launch {
            val events = withContext(Dispatchers.Default) {
                val from = LocalDate.now()
                festivals.mapNotNull { festival ->
                    festival.nextDate(from)?.let { festival.toEvent(it) }
                }
            }
            val count = repo.importFestivals(events)
            onDone(count)
        }
    }

    fun reorderCards(visibleOrder: List<Long>) {
        if (visibleOrder.isEmpty()) return
        viewModelScope.launch {
            val full = cards.value.map { it.event }
            if (full.isEmpty()) return@launch
            val fullIds = full.map { it.id }.toSet()
            val incoming = visibleOrder.filter { it in fullIds }.distinct()
            if (incoming.isEmpty()) return@launch
            val visible = incoming.toSet()
            val queue = ArrayDeque(incoming)
            val merged = full.map { event ->
                if (event.id in visible) queue.removeFirstOrNull() ?: event.id else event.id
            }
            val byId = full.associateBy { it.id }
            val updated = merged.mapIndexedNotNull { index, id ->
                val event = byId[id] ?: return@mapIndexedNotNull null
                if (event.sortOrder == index) null else event.copy(sortOrder = index)
            }
            if (updated.isNotEmpty()) repo.updateEvents(updated)
        }
    }

    fun resetCustomSortOrder() {
        viewModelScope.launch { repo.resetSortOrder() }
    }

    fun updateEvent(event: EventEntity) {
        viewModelScope.launch {
            repo.updateEvent(event)
            uiPrefs.edit().remove(ReminderWorker.markerKeyOf(event.id)).apply()
            if (event.kind == EventEntity.KIND_PERIOD) {
                if (event.remindDaysBefore != null) PeriodReminderWorker.checkSoon(getApplication())
            } else {
                if (event.remindDaysBefore != null) ReminderWorker.checkSoon(getApplication())
            }
        }
    }

    // ---------- 经期 ----------

    val periodCycles: StateFlow<List<PeriodCycleEntity>> =
        repo.observePeriodCycles().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun observePeriodCycles(eventId: Long): Flow<List<PeriodCycleEntity>> =
        repo.observePeriodCycles(eventId)

    /** 新建经期条目：单事务同时写入事件与首条周期记录 */
    fun addPeriodEvent(event: EventEntity, firstStart: LocalDate, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            try {
                val id = repo.addPeriodEventWithFirstCycle(event, firstStart.toEpochDay())
                if (event.remindDaysBefore != null) PeriodReminderWorker.checkSoon(getApplication())
                onDone(id)
            } catch (_: Exception) {
                onDone(-1L)
            }
        }
    }

    fun recordPeriodStart(
        eventId: Long,
        start: LocalDate = LocalDate.now(),
        closePrevious: Boolean = false,
        onResult: (String?) -> Unit = {},
    ) {
        viewModelScope.launch {
            if (start.isAfter(_today.value)) {
                onResult("开始日期不能晚于今天")
                return@launch
            }
            val existing = repo.periodCycles(eventId)
            if (existing.any { it.startEpochDay == start.toEpochDay() }) {
                onResult("这一天已经有记录了")
                return@launch
            }
            val open = existing.filter { it.endEpochDay == null }.maxByOrNull { it.startEpochDay }
            if (open != null) {
                if (start.toEpochDay() <= open.startEpochDay) {
                    onResult("开始日期不能早于未结束的记录")
                    return@launch
                }
                if (!closePrevious) {
                    onResult("还有一条未结束的记录，请先结束它")
                    return@launch
                }
            }
            val others = existing
                .filter { it.id != open?.id }
                .map { PeriodCycle(it.startEpochDay, it.endEpochDay) }
            val error = PeriodRules.validate(start, null, others, _today.value)
            if (error != null) {
                onResult(error)
                return@launch
            }
            val closeAt = open?.let { start.minusDays(1).toEpochDay() }
            try {
                repo.startPeriod(eventId, start.toEpochDay(), closeAt)
                PeriodReminderWorker.checkSoon(getApplication())
            } catch (_: Exception) {
                onResult("保存失败，请重试")
                return@launch
            }
            onResult(null)
        }
    }

    fun recordPeriodEnd(
        eventId: Long,
        end: LocalDate = LocalDate.now(),
        onResult: (String?) -> Unit = {},
    ) {
        viewModelScope.launch {
            if (end.isAfter(_today.value)) {
                onResult("结束日期不能晚于今天")
                return@launch
            }
            val ok = try {
                repo.endPeriod(eventId, end.toEpochDay())
            } catch (_: Exception) {
                onResult("保存失败，请重试")
                return@launch
            }
            if (ok) PeriodReminderWorker.checkSoon(getApplication())
            onResult(if (ok) null else "没有进行中的记录")
        }
    }

    fun addPeriodCycle(
        eventId: Long,
        start: LocalDate,
        end: LocalDate?,
        note: String = "",
        onResult: (String?) -> Unit = {},
    ) {
        viewModelScope.launch {
            val existing = repo.periodCycles(eventId)
                .map { PeriodCycle(it.startEpochDay, it.endEpochDay) }
            val error = PeriodRules.validate(start, end, existing, _today.value)
            if (error != null) {
                onResult(error)
                return@launch
            }
            try {
                repo.addPeriodCycle(
                    PeriodCycleEntity(
                        eventId = eventId,
                        startEpochDay = start.toEpochDay(),
                        endEpochDay = end?.toEpochDay(),
                        note = note,
                    )
                )
                PeriodReminderWorker.checkSoon(getApplication())
            } catch (_: Exception) {
                onResult("保存失败，请重试")
                return@launch
            }
            onResult(null)
        }
    }

    fun updatePeriodCycle(
        original: PeriodCycleEntity,
        start: LocalDate,
        end: LocalDate?,
        note: String = "",
        onResult: (String?) -> Unit = {},
    ) {
        viewModelScope.launch {
            val existing = repo.periodCycles(original.eventId)
                .map { PeriodCycle(it.startEpochDay, it.endEpochDay) }
            val editing = PeriodCycle(original.startEpochDay, original.endEpochDay)
            val error = PeriodRules.validate(start, end, existing, _today.value, editing)
            if (error != null) {
                onResult(error)
                return@launch
            }
            try {
                repo.updatePeriodCycle(
                    original.copy(
                        startEpochDay = start.toEpochDay(),
                        endEpochDay = end?.toEpochDay(),
                        note = note,
                    )
                )
                PeriodReminderWorker.checkSoon(getApplication())
            } catch (_: Exception) {
                onResult("保存失败，请重试")
                return@launch
            }
            onResult(null)
        }
    }

    fun deletePeriodCycle(cycle: PeriodCycleEntity) {
        viewModelScope.launch {
            repo.deletePeriodCycle(cycle)
            PeriodReminderWorker.checkSoon(getApplication())
        }
    }

    fun deleteEvent(event: EventEntity) {
        viewModelScope.launch {
            repo.deleteEvent(event)
            uiPrefs.edit()
                .remove(ReminderWorker.markerKeyOf(event.id))
                .remove(PeriodReminderWorker.markerKeyOf(event.id))
                .apply()
        }
    }

    suspend fun eventById(id: Long): EventEntity? = repo.eventById(id)

    fun observeEvent(id: Long) = repo.observeEvent(id)

    fun addCategory(name: String, color: Long, icon: String, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repo.addCategory(CategoryEntity(name = name, color = color, icon = icon))
            onDone(id)
        }
    }

    fun updateCategory(category: CategoryEntity) {
        viewModelScope.launch { repo.updateCategory(category) }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch { repo.deleteCategory(category) }
    }

    fun moveCategory(from: Int, to: Int) {
        viewModelScope.launch {
            val list = categories.value.toMutableList()
            if (from !in list.indices || to !in list.indices) return@launch
            val item = list.removeAt(from)
            list.add(to, item)
            repo.updateCategories(list.mapIndexed { index, c -> c.copy(sortOrder = index) })
        }
    }

    // ---------- 本地备份导出与恢复 ----------

    fun exportBackupToUri(uri: Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val snapshot = repo.exportBackup()
                    val text = BackupCodec.encode(snapshot)
                    val resolver = getApplication<Application>().contentResolver
                    val out = resolver.openOutputStream(uri, "wt") ?: return@withContext false
                    out.use {
                        it.write(text.toByteArray(Charsets.UTF_8))
                        it.flush()
                    }
                    true
                } catch (_: Exception) {
                    false
                }
            }
            onDone(ok)
        }
    }

    fun readBackupFromUri(uri: Uri, onDone: (JinianriBackup?) -> Unit) {
        viewModelScope.launch {
            val backup = withContext(Dispatchers.IO) {
                try {
                    val resolver = getApplication<Application>().contentResolver
                    val input = resolver.openInputStream(uri) ?: return@withContext null
                    val raw = input.use { stream ->
                        val bytes = stream.readBytes()
                        require(bytes.size <= 8 * 1024 * 1024)
                        bytes.toString(Charsets.UTF_8)
                    }
                    BackupCodec.decode(raw)
                } catch (_: Exception) {
                    null
                }
            }
            onDone(backup)
        }
    }

    fun restoreBackup(backup: JinianriBackup, replaceExisting: Boolean, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val count = try {
                withContext(Dispatchers.IO) {
                    repo.restoreBackup(backup, replaceExisting)
                }
            } catch (_: Exception) {
                -1
            }
            if (count >= 0) {
                ReminderWorker.checkSoon(getApplication())
                PeriodReminderWorker.checkSoon(getApplication())
            }
            onDone(count)
        }
    }
}
