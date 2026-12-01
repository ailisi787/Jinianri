package com.ailisi.jinianri.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToLong

/** 一条经期记录（纯领域模型，与 Room 实体解耦） */
data class PeriodCycle(
    val startEpochDay: Long,
    val endEpochDay: Long? = null,
)

/** 日历上某一天的经期含义；优先级：已记录 > 进行中 > 预测 > 排卵 > 易孕 */
enum class PeriodDayType { NONE, RECORDED, ONGOING, PREDICTED, OVULATION, FERTILE }

/**
 * 经期预测结果。
 *
 * [expectedStart] 不会因为推迟而自动前滚 —— 推迟只体现在 [lateDays]，
 * 直到用户真正记录下一次开始。否则提醒会被悄悄跳过、日历也会把逾期标成未来。
 */
data class PeriodPrediction(
    /** 是否已有至少一条记录 */
    val hasData: Boolean,
    val lastStart: LocalDate?,
    /** 预计下次开始日；无记录时为 null */
    val expectedStart: LocalDate?,
    /** 已推迟天数，0 = 未推迟 */
    val lateDays: Long,
    val cycleLengthDays: Int,
    val periodLengthDays: Int,
    /** 周期长度是否来自历史记录（false = 默认值或手动设定） */
    val cycleFromHistory: Boolean,
    /** 经期天数是否来自历史记录 */
    val periodFromHistory: Boolean,
    /** 周期波动较大，预测仅供参考 */
    val irregular: Boolean,
    /** 当前是否处于经期（最后一条没有结束日） */
    val ongoing: Boolean,
    /** 进行中的第几天（1 起）；未进行中为 0 */
    val ongoingDay: Long,
    /** 进行中超过 15 天，应提示用户确认是否已结束 */
    val ongoingTooLong: Boolean,
    val ovulationDate: LocalDate?,
    val fertileStart: LocalDate?,
    val fertileEnd: LocalDate?,
) {
    /** 距下次开始还有几天；已推迟时为负数 */
    fun daysUntil(today: LocalDate): Long? =
        expectedStart?.let { ChronoUnit.DAYS.between(today, it) }
}

/**
 * 经期预测与日历标记。
 *
 * 与 [DateEngine] 一样是纯函数：只依赖 java.time，today 由调用方注入，便于单测。
 */
object PeriodEngine {

    const val DEFAULT_CYCLE_DAYS = 28
    const val DEFAULT_PERIOD_DAYS = 5

    /** 单次经期最长记录天数；超过视为异常，只提示不拦截 */
    const val MAX_PERIOD_DAYS = 15

    /** 可采信的开始→开始间隔 */
    private const val PLAUSIBLE_MIN_DAYS = 10L
    private const val PLAUSIBLE_MAX_DAYS = 120L

    /** 正常周期范围；超出时不再展示排卵/易孕 */
    private const val MIN_CYCLE_DAYS = 21
    private const val MAX_CYCLE_DAYS = 45

    /** 参与统计的最近周期数 */
    private const val MAX_SAMPLES = 6

    /** 波动超过这个天数就算不规律 */
    private const val IRREGULAR_SPREAD_DAYS = 9L

    /**
     * @param manualCycleDays 用户手动设定的周期长度；0 = 按历史自动计算
     * @param manualPeriodDays 用户手动设定的经期天数；0 = 按历史自动计算
     * @param showFertility 是否展示排卵日 / 易孕期（关闭后只预测经期）
     */
    fun predict(
        cycles: List<PeriodCycle>,
        today: LocalDate,
        manualCycleDays: Int = 0,
        manualPeriodDays: Int = 0,
        showFertility: Boolean = true,
    ): PeriodPrediction {
        val sorted = cycles.sortedBy { it.startEpochDay }
        val lastStart = sorted.lastOrNull()?.let { LocalDate.ofEpochDay(it.startEpochDay) }
            ?: return emptyPrediction(manualCycleDays, manualPeriodDays)

        // 周期长度：手动 > 历史中位数 > 默认 28
        val intervals = sorted
            .map { LocalDate.ofEpochDay(it.startEpochDay) }
            .zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b) }
            .filter { it in PLAUSIBLE_MIN_DAYS..PLAUSIBLE_MAX_DAYS }
            .takeLast(MAX_SAMPLES)
        val historyCycle = median(intervals)?.toInt()
        val cycleFromHistory = manualCycleDays <= 0 && historyCycle != null
        // 保留钳制前的原始周期：排卵/易孕的安全门控要看真实估计，
        // 而不是被钳到 21..45 之后的值（否则 10 天和 50 天的周期都会“合格”）
        val rawCycle = when {
            manualCycleDays > 0 -> manualCycleDays
            historyCycle != null -> historyCycle
            else -> DEFAULT_CYCLE_DAYS
        }
        val cycleLength = rawCycle.coerceIn(MIN_CYCLE_DAYS, MAX_CYCLE_DAYS)

        // 经期天数：手动 > 历史已结束记录的中位数 > 默认 5
        val durations = sorted
            .mapNotNull { cycle -> cycle.endEpochDay?.let { it - cycle.startEpochDay + 1 } }
            .filter { it in 1..MAX_PERIOD_DAYS.toLong() }
            .takeLast(MAX_SAMPLES)
        // 只有一条记录时先不采信它的天数：第一次记录常常只记了一天，
        // 直接拿它当经期长度会把预测缩成 1 天。满两条后再按中位数走。
        val historyPeriod = if (durations.size >= 2) median(durations)?.toInt() else null
        val periodFromHistory = manualPeriodDays <= 0 && historyPeriod != null
        val periodLength = (when {
            manualPeriodDays > 0 -> manualPeriodDays
            historyPeriod != null -> historyPeriod
            else -> DEFAULT_PERIOD_DAYS
        }).coerceIn(1, MAX_PERIOD_DAYS)

        val expectedStart = lastStart.plusDays(cycleLength.toLong())
        val lateDays = ChronoUnit.DAYS.between(expectedStart, today).coerceAtLeast(0)

        // 未结束的记录按它自己的开始日算第几天，而不是假定它一定是最后一条
        val openCycle = sorted.lastOrNull { it.endEpochDay == null }
        val ongoing = openCycle != null
        val ongoingStart = openCycle?.let { LocalDate.ofEpochDay(it.startEpochDay) }
        val ongoingDay = if (ongoingStart != null) {
            (ChronoUnit.DAYS.between(ongoingStart, today) + 1).coerceAtLeast(0)
        } else 0L

        val irregular = intervals.size >= 3 &&
            (intervals.max() - intervals.min()) > IRREGULAR_SPREAD_DAYS

        // 排卵/易孕只在「有历史数据 + 周期在正常范围 + 未推迟」时展示。
        // 推迟或周期异常时继续画排卵期会误导用户。
        val fertilityAllowed = showFertility &&
            (cycleFromHistory || manualCycleDays > 0) &&
            rawCycle in MIN_CYCLE_DAYS..MAX_CYCLE_DAYS &&
            lateDays == 0L
        val ovulation = if (fertilityAllowed) expectedStart.minusDays(14) else null
        val fertileStart = ovulation?.minusDays(5)
        val fertileEnd = ovulation

        return PeriodPrediction(
            hasData = true,
            lastStart = lastStart,
            expectedStart = expectedStart,
            lateDays = lateDays,
            cycleLengthDays = cycleLength,
            periodLengthDays = periodLength,
            cycleFromHistory = cycleFromHistory,
            periodFromHistory = periodFromHistory,
            irregular = irregular,
            ongoing = ongoing,
            ongoingDay = ongoingDay,
            ongoingTooLong = ongoing && ongoingDay > MAX_PERIOD_DAYS,
            ovulationDate = ovulation,
            fertileStart = fertileStart,
            fertileEnd = fertileEnd,
        )
    }

    /** 某一天在日历上的标记 */
    fun dayType(
        date: LocalDate,
        cycles: List<PeriodCycle>,
        prediction: PeriodPrediction,
        today: LocalDate,
    ): PeriodDayType {
        val epoch = date.toEpochDay()

        // 1. 已记录的经期日
        for (cycle in cycles) {
            val end = cycle.endEpochDay ?: continue
            if (epoch >= cycle.startEpochDay && epoch <= end) return PeriodDayType.RECORDED
        }

        // 2. 进行中：只画到今天，且最多画 MAX_PERIOD_DAYS 天
        for (cycle in cycles) {
            if (cycle.endEpochDay != null) continue
            if (epoch < cycle.startEpochDay) continue
            val start = LocalDate.ofEpochDay(cycle.startEpochDay)
            val lastPainted = minOf(today, start.plusDays(MAX_PERIOD_DAYS - 1L))
            if (!date.isAfter(lastPainted)) return PeriodDayType.ONGOING
        }

        // 3. 预测的下一次经期
        val expected = prediction.expectedStart
        if (expected != null) {
            val predictedEnd = expected.plusDays(prediction.periodLengthDays - 1L)
            if (!date.isBefore(expected) && !date.isAfter(predictedEnd)) {
                return PeriodDayType.PREDICTED
            }
        }

        // 4. 排卵日与易孕期
        val ovulation = prediction.ovulationDate
        if (ovulation != null && date == ovulation) return PeriodDayType.OVULATION
        val fertileStart = prediction.fertileStart
        val fertileEnd = prediction.fertileEnd
        if (fertileStart != null && fertileEnd != null &&
            !date.isBefore(fertileStart) && !date.isAfter(fertileEnd)
        ) {
            return PeriodDayType.FERTILE
        }

        return PeriodDayType.NONE
    }

    private fun emptyPrediction(
        manualCycleDays: Int,
        manualPeriodDays: Int,
    ): PeriodPrediction {
        val cycleLength = if (manualCycleDays > 0) {
            manualCycleDays.coerceIn(MIN_CYCLE_DAYS, MAX_CYCLE_DAYS)
        } else DEFAULT_CYCLE_DAYS
        val periodLength = if (manualPeriodDays > 0) {
            manualPeriodDays.coerceIn(1, MAX_PERIOD_DAYS)
        } else DEFAULT_PERIOD_DAYS
        return PeriodPrediction(
            hasData = false,
            lastStart = null,
            expectedStart = null,
            lateDays = 0,
            cycleLengthDays = cycleLength,
            periodLengthDays = periodLength,
            cycleFromHistory = false,
            periodFromHistory = false,
            irregular = false,
            ongoing = false,
            ongoingDay = 0,
            ongoingTooLong = false,
            ovulationDate = null,
            fertileStart = null,
            fertileEnd = null,
        )
    }

    /** 中位数：比平均值更抗离群（一次漏记的长间隔不会把预测拉偏） */
    private fun median(values: List<Long>): Long? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) {
            sorted[mid]
        } else {
            ((sorted[mid - 1] + sorted[mid]) / 2.0).roundToLong()
        }
    }
}
