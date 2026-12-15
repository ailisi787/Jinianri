package com.ailisi.jinianri.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * 经期记录的写入校验（纯函数，便于单测）。
 *
 * 与 SQL 约束的分工：数据库只负责「同一开始日唯一」；
 * 其余规则（结束日、重叠、未结束记录、间隔过短）都在这里判定，
 * 由 ViewModel 在写库前调用。
 */
object PeriodRules {

    /** 单次经期允许记录的最长天数 */
    const val MAX_PERIOD_DAYS = 15

    /** 与上一条记录间隔少于这个天数时提示用户确认（可能是误触） */
    const val MIN_GAP_DAYS = 10

    /**
     * 校验一条记录能否写入。
     *
     * @param editing 编辑已有记录时传入原记录，用于排除自身
     * @return 错误文案；null = 通过
     */
    fun validate(
        start: LocalDate,
        end: LocalDate?,
        existing: List<PeriodCycle>,
        today: LocalDate,
        editing: PeriodCycle? = null,
    ): String? {
        if (start.isAfter(today)) return "开始日期不能晚于今天"
        if (end != null) {
            if (end.isBefore(start)) return "结束日期不能早于开始日期"
            if (end.isAfter(today)) return "结束日期不能晚于今天"
            val duration = ChronoUnit.DAYS.between(start, end) + 1
            // 已经存在的超长记录（例如忘了结束，后来补了一个结束日）允许继续编辑，
            // 否则这条记录连改备注都保存不了
            val originalDuration = editing?.endEpochDay
                ?.let { it - editing.startEpochDay + 1 }
            if (duration > MAX_PERIOD_DAYS &&
                (originalDuration == null || originalDuration <= MAX_PERIOD_DAYS)
            ) {
                return "单次经期不能超过 $MAX_PERIOD_DAYS 天"
            }
        }

        val others = existing.filter { it != editing }

        if (others.any { it.startEpochDay == start.toEpochDay() }) {
            return "这一天已经有记录了"
        }

        if (end == null && others.any { it.endEpochDay == null }) {
            return "还有一条未结束的记录，请先结束它"
        }

        val newStart = start.toEpochDay()
        // 未结束的记录隐含「开始日到今天」整段，不能只看开始那一天：
        // 否则把一条未结束记录的开始日改到更早，就会盖住后面的已结束记录。
        val newEnd = end?.toEpochDay() ?: maxOf(start.toEpochDay(), today.toEpochDay())
        val overlapped = others.any { cycle ->
            val otherStart = cycle.startEpochDay
            val otherEnd = cycle.endEpochDay ?: maxOf(cycle.startEpochDay, today.toEpochDay())
            newStart <= otherEnd && otherStart <= newEnd
        }
        if (overlapped) return "与已有的经期记录重叠"

        return null
    }

    /** 新记录与上一条是否间隔过短，需要二次确认 */
    fun isTooClose(
        start: LocalDate,
        existing: List<PeriodCycle>,
        editing: PeriodCycle? = null,
    ): Boolean {
        val previous = existing
            .filter { it != editing }
            .filter { it.startEpochDay < start.toEpochDay() }
            .maxByOrNull { it.startEpochDay }
            ?: return false
        val gapFromStart = start.toEpochDay() - previous.startEpochDay
        return gapFromStart < MIN_GAP_DAYS
    }
}
