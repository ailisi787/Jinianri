package com.ailisi.jinianri.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

/** 数据仓库：事件与分类的统一入口 */
class JinianriRepository(private val db: JinianriDatabase) {    fun observeEvents(): Flow<List<EventEntity>> = db.events().observeAll()
    fun observeEvent(id: Long): Flow<EventEntity?> = db.events().observeById(id)
    fun observeCategories(): Flow<List<CategoryEntity>> = db.categories().observeAll()

    suspend fun eventById(id: Long): EventEntity? = db.events().byId(id)
    suspend fun categories(): List<CategoryEntity> = db.categories().all()
    suspend fun categoryById(id: Long): CategoryEntity? = db.categories().byId(id)

    suspend fun addEvent(event: EventEntity): Long {
        // 已经处于自定义排序模式时，新事件追加到末尾
        val maxOrder = db.events().maxSortOrder()
        val ordered = if (maxOrder != null) event.copy(sortOrder = maxOrder + 1) else event
        return db.events().insert(ordered)
    }

    /**
     * 批量导入节日：统一归入「节日」分类（分类不存在则新建），
     * 若当前处于自定义排序模式，则按顺序追加到末尾。
     *
     * @return 实际写入的条数
     */
    suspend fun importFestivals(events: List<EventEntity>): Int {
        if (events.isEmpty()) return 0
        return db.withTransaction {
            val categoryId = ensureFestivalCategoryId()
            val maxOrder = db.events().maxSortOrder()
            val ordered = events.mapIndexed { index, event ->
                event.copy(categoryId = categoryId, sortOrder = maxOrder?.plus(index + 1))
            }
            db.events().insertAll(ordered)
            ordered.size
        }
    }

    /** 「节日」分类的 id：已有同名分类就复用（用户在分类管理里改过色也保留），否则新建 */
    private suspend fun ensureFestivalCategoryId(): Long {
        val categories = db.categories().all()
        categories.firstOrNull { it.name == FESTIVAL_CATEGORY }?.let { return it.id }
        val order = categories.maxOfOrNull { it.sortOrder }?.plus(1) ?: 0
        return db.categories().insert(
            CategoryEntity(
                name = FESTIVAL_CATEGORY,
                color = FESTIVAL_CATEGORY_COLOR,
                icon = "celebration",
                sortOrder = order,
            )
        )
    }

    suspend fun updateEvent(event: EventEntity) = db.events().update(event.copy(updatedAt = System.currentTimeMillis()))
    suspend fun updateEvents(events: List<EventEntity>) = db.events().updateAll(events)
    suspend fun resetSortOrder() = db.events().clearSortOrder(now())
    suspend fun deleteEvent(event: EventEntity) = db.events().delete(event)

    suspend fun addCategory(category: CategoryEntity): Long {
        val order = db.categories().all().maxOfOrNull { it.sortOrder } ?: 0
        return db.categories().insert(category.copy(sortOrder = order + 1))
    }

    suspend fun updateCategory(category: CategoryEntity) = db.categories().update(category)
    suspend fun updateCategories(categories: List<CategoryEntity>) = db.categories().updateAll(categories)

    /** 删除分类：旗下事件移入未分类 */
    suspend fun deleteCategory(category: CategoryEntity) {
        if (category.isSystem) return
        db.categories().deleteAndDetach(category)
    }

    suspend fun countInCategory(categoryId: Long): Int = db.events().countInCategory(categoryId)

    // ---------- 经期 ----------

    fun observePeriodCycles(): Flow<List<PeriodCycleEntity>> = db.periodCycles().observeAll()

    fun observePeriodCycles(eventId: Long): Flow<List<PeriodCycleEntity>> =
        db.periodCycles().observeByEvent(eventId)

    suspend fun periodCycles(eventId: Long): List<PeriodCycleEntity> =
        db.periodCycles().byEvent(eventId)

    /** 在单个事务内同时创建经期事件与第一条周期记录，杜绝孤立无周期记录的经期条目 */
    suspend fun addPeriodEventWithFirstCycle(event: EventEntity, startEpochDay: Long): Long =
        db.withTransaction {
            val id = addEvent(event.copy(dateEpochDay = startEpochDay))
            db.periodCycles().insert(
                PeriodCycleEntity(eventId = id, startEpochDay = startEpochDay, updatedAt = now())
            )
            id
        }

    /** 导出全库备份快照 */
    suspend fun exportBackup(): JinianriBackup = db.withTransaction {
        BackupCodec.fromEntities(
            categories = db.categories().all(),
            events = db.events().all(),
            cycles = db.periodCycles().all(),
            exportedAt = now(),
        )
    }

    /**
     * 恢复本地备份。
     * @param replaceExisting true = 清空后完全恢复；false = 保留当前数据，合并并去重导入
     * @return 实际导入的事件数
     */
    suspend fun restoreBackup(backup: JinianriBackup, replaceExisting: Boolean): Int =
        db.withTransaction {
            if (replaceExisting) {
                db.events().deleteAll()
                db.categories().deleteAllNonSystem()
            }
            val currentCats = db.categories().all()
            val catByName = currentCats.associateBy { it.name }.toMutableMap()
            var nextCatOrder = currentCats.maxOfOrNull { it.sortOrder } ?: 0
            val catIdMap = HashMap<Long, Long>()

            backup.categories.forEach { bCat ->
                if (bCat.isSystem) {
                    catIdMap[bCat.id] = JinianriDatabase.UNCATEGORIZED_ID
                } else {
                    val existing = catByName[bCat.name]
                    if (existing != null) {
                        catIdMap[bCat.id] = existing.id
                    } else {
                        nextCatOrder++
                        val insertedId = db.categories().insert(
                            CategoryEntity(
                                name = bCat.name,
                                color = bCat.color,
                                icon = bCat.icon,
                                sortOrder = nextCatOrder,
                                isSystem = false,
                            )
                        )
                        val entity = CategoryEntity(insertedId, bCat.name, bCat.color, bCat.icon, nextCatOrder, false)
                        catByName[bCat.name] = entity
                        catIdMap[bCat.id] = insertedId
                    }
                }
            }

            val existingEvents = db.events().all()
            var maxOrder = db.events().maxSortOrder()
            val eventIdMap = HashMap<Long, Long>()
            var importedCount = 0

            backup.events.forEach { bEv ->
                val mappedCategoryId = bEv.categoryId?.let { catIdMap[it] }
                val duplicate = if (replaceExisting) null else existingEvents.firstOrNull { ex ->
                    ex.title == bEv.title &&
                        ex.dateEpochDay == bEv.dateEpochDay &&
                        ex.kind == bEv.kind &&
                        ex.isLunar == bEv.isLunar &&
                        ex.lunarMonth == bEv.lunarMonth &&
                        ex.lunarDay == bEv.lunarDay &&
                        ex.rule == bEv.rule
                }
                if (duplicate != null) {
                    eventIdMap[bEv.id] = duplicate.id
                } else {
                    val order = if (replaceExisting) bEv.sortOrder else maxOrder?.let { it + 1 }?.also { maxOrder = it }
                    val ts = now()
                    val newEventId = db.events().insert(
                        EventEntity(
                            title = bEv.title,
                            dateEpochDay = bEv.dateEpochDay,
                            isLunar = bEv.isLunar,
                            lunarMonth = bEv.lunarMonth,
                            lunarDay = bEv.lunarDay,
                            rule = bEv.rule,
                            repeatYearly = bEv.repeatYearly,
                            countUp = bEv.countUp,
                            categoryId = mappedCategoryId,
                            sortOrder = order,
                            iconKey = bEv.iconKey,
                            remindDaysBefore = bEv.remindDaysBefore,
                            note = bEv.note,
                            kind = bEv.kind,
                            cycleLengthDays = bEv.cycleLengthDays,
                            periodLengthDays = bEv.periodLengthDays,
                            createdAt = if (bEv.createdAt > 0) bEv.createdAt else ts,
                            updatedAt = ts,
                        )
                    )
                    eventIdMap[bEv.id] = newEventId
                    importedCount++
                }
            }

            val existingCyclesByEvent = db.periodCycles().all().groupBy { it.eventId }
            val updatedPeriodEvents = HashSet<Long>()
            backup.periodCycles.forEach { bCycle ->
                val mappedEventId = eventIdMap[bCycle.eventId] ?: return@forEach
                val alreadyHasStart = existingCyclesByEvent[mappedEventId]
                    .orEmpty()
                    .any { it.startEpochDay == bCycle.startEpochDay }
                if (!alreadyHasStart) {
                    val ts = now()
                    db.periodCycles().insert(
                        PeriodCycleEntity(
                            eventId = mappedEventId,
                            startEpochDay = bCycle.startEpochDay,
                            endEpochDay = bCycle.endEpochDay,
                            note = bCycle.note,
                            createdAt = if (bCycle.createdAt > 0) bCycle.createdAt else ts,
                            updatedAt = ts,
                        )
                    )
                    updatedPeriodEvents.add(mappedEventId)
                }
            }
            updatedPeriodEvents.forEach { syncEventDate(it) }
            importedCount
        }

    /** 写入一条经期记录，并把所属事件的日期同步为最近一次开始日 */
    suspend fun addPeriodCycle(cycle: PeriodCycleEntity): Long = db.withTransaction {
        val id = db.periodCycles().insert(cycle.copy(updatedAt = now()))
        syncEventDate(cycle.eventId)
        id
    }

    suspend fun updatePeriodCycle(cycle: PeriodCycleEntity) = db.withTransaction {
        db.periodCycles().update(cycle.copy(updatedAt = now()))
        syncEventDate(cycle.eventId)
    }

    suspend fun deletePeriodCycle(cycle: PeriodCycleEntity) = db.withTransaction {
        db.periodCycles().delete(cycle)
        syncEventDate(cycle.eventId)
    }

    /**
     * 开始一次经期。
     *
     * @param closePreviousAt 上一条未结束记录的结束日（epochDay）；null = 保持未结束
     */
    suspend fun startPeriod(eventId: Long, startEpochDay: Long, closePreviousAt: Long?): Long =
        db.withTransaction {
            if (closePreviousAt != null) {
                db.periodCycles().byEvent(eventId)
                    .filter { it.endEpochDay == null && it.startEpochDay < startEpochDay }
                    .forEach {
                        db.periodCycles().update(
                            it.copy(endEpochDay = closePreviousAt, updatedAt = now())
                        )
                    }
            }
            val id = db.periodCycles().insert(
                PeriodCycleEntity(eventId = eventId, startEpochDay = startEpochDay)
            )
            syncEventDate(eventId)
            id
        }

    /** 结束当前未结束的经期记录；没有可结束的记录时返回 false */
    suspend fun endPeriod(eventId: Long, endEpochDay: Long): Boolean = db.withTransaction {
        val open = db.periodCycles().byEvent(eventId)
            .filter { it.endEpochDay == null && it.startEpochDay <= endEpochDay }
            .maxByOrNull { it.startEpochDay } ?: return@withTransaction false
        db.periodCycles().update(open.copy(endEpochDay = endEpochDay, updatedAt = now()))
        true
    }

    /**
     * 把事件日期同步为最近一次经期开始日。
     * 首页排序与农历页的事件点读的都是 dateEpochDay，不同步会停在旧日期。
     */
    private suspend fun syncEventDate(eventId: Long) {
        val latest = db.periodCycles().byEvent(eventId).maxByOrNull { it.startEpochDay } ?: return
        db.events().byId(eventId)?.let { event ->
            if (event.dateEpochDay != latest.startEpochDay) {
                db.events().update(
                    event.copy(dateEpochDay = latest.startEpochDay, updatedAt = now())
                )
            }
        }
    }

    private fun now(): Long = System.currentTimeMillis()

    companion object {
        /** 节日导入落到的分类名 */
        const val FESTIVAL_CATEGORY = "节日"

        /** 节日分类默认色（中国红） */
        private const val FESTIVAL_CATEGORY_COLOR = 0xFFE53935
    }
}
