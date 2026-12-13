package com.ailisi.jinianri

import com.ailisi.jinianri.domain.PeriodCycle
import com.ailisi.jinianri.domain.PeriodDayType
import com.ailisi.jinianri.domain.PeriodEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PeriodEngineTest {

    private val today = LocalDate.of(2026, 9, 20)

    private fun cycle(start: LocalDate, days: Long? = 5): PeriodCycle =
        PeriodCycle(
            startEpochDay = start.toEpochDay(),
            endEpochDay = days?.let { start.plusDays(it - 1).toEpochDay() },
        )

    // ---------- 空数据与默认值 ----------

    @Test
    fun `没有记录时不做预测`() {
        val p = PeriodEngine.predict(emptyList(), today)
        assertFalse(p.hasData)
        assertNull(p.expectedStart)
        assertNull(p.ovulationDate)
        assertEquals(PeriodEngine.DEFAULT_CYCLE_DAYS, p.cycleLengthDays)
        assertEquals(PeriodEngine.DEFAULT_PERIOD_DAYS, p.periodLengthDays)
        assertFalse(p.cycleFromHistory)
    }

    @Test
    fun `单条记录用默认周期推算下次与排卵日`() {
        val start = LocalDate.of(2026, 9, 1)
        val p = PeriodEngine.predict(listOf(cycle(start)), today)
        assertEquals(start.plusDays(28), p.expectedStart)
        assertEquals(0L, p.lateDays)
        assertFalse(p.cycleFromHistory)
        assertEquals(LocalDate.of(2026, 9, 15), p.ovulationDate)
        assertEquals(LocalDate.of(2026, 9, 10), p.fertileStart)
        assertEquals(LocalDate.of(2026, 9, 15), p.fertileEnd)
    }

    // ---------- 周期长度 ----------

    @Test
    fun `三个 28 天周期推出 28 天`() {
        val cycles = listOf(
            cycle(LocalDate.of(2026, 7, 1)),
            cycle(LocalDate.of(2026, 7, 29)),
            cycle(LocalDate.of(2026, 8, 26)),
        )
        val p = PeriodEngine.predict(cycles, today)
        assertEquals(28, p.cycleLengthDays)
        assertTrue(p.cycleFromHistory)
        assertEquals(LocalDate.of(2026, 9, 23), p.expectedStart)
    }

    @Test
    fun `偶数个间隔取中间两个的平均`() {
        val cycles = listOf(
            cycle(LocalDate.of(2026, 5, 1)),
            cycle(LocalDate.of(2026, 5, 31)), // 30
            cycle(LocalDate.of(2026, 6, 28)), // 28
        )
        // 只有两个间隔 30 / 28 → 中位数 29
        val p = PeriodEngine.predict(cycles, today)
        assertEquals(29, p.cycleLengthDays)
    }

    @Test
    fun `离群的超长间隔不把预测拉偏`() {
        val cycles = listOf(
            cycle(LocalDate.of(2026, 3, 1)),
            cycle(LocalDate.of(2026, 3, 29)),  // 28
            cycle(LocalDate.of(2026, 4, 26)),  // 28
            cycle(LocalDate.of(2026, 6, 25)),  // 60（漏记）
            cycle(LocalDate.of(2026, 7, 23)),  // 28
        )
        val p = PeriodEngine.predict(cycles, today)
        assertEquals(28, p.cycleLengthDays)
    }

    @Test
    fun `手动周期优先于历史`() {
        val cycles = listOf(
            cycle(LocalDate.of(2026, 8, 1)),
            cycle(LocalDate.of(2026, 8, 29)),
        )
        val p = PeriodEngine.predict(cycles, today, manualCycleDays = 35)
        assertEquals(35, p.cycleLengthDays)
        assertFalse(p.cycleFromHistory)
        assertEquals(LocalDate.of(2026, 10, 3), p.expectedStart)
    }

    // ---------- 经期天数 ----------

    @Test
    fun `经期天数取已结束记录的中位数`() {
        val cycles = listOf(
            cycle(LocalDate.of(2026, 7, 1), 5),
            cycle(LocalDate.of(2026, 7, 29), 6),
            cycle(LocalDate.of(2026, 8, 26), 7),
        )
        val p = PeriodEngine.predict(cycles, today)
        assertEquals(6, p.periodLengthDays)
        assertTrue(p.periodFromHistory)
    }

    // ---------- 推迟 ----------

    @Test
    fun `推迟时 expectedStart 不前滚`() {
        val start = LocalDate.of(2026, 8, 20) // 预计 9/17
        val p = PeriodEngine.predict(listOf(cycle(start)), today)
        assertEquals(LocalDate.of(2026, 9, 17), p.expectedStart)
        assertEquals(3L, p.lateDays)
        assertNull(p.ovulationDate) // 推迟时不展示排卵
    }

    // ---------- 进行中 ----------

    @Test
    fun `未结束的记录算进行中`() {
        val start = LocalDate.of(2026, 9, 18)
        val p = PeriodEngine.predict(listOf(cycle(start, days = null)), today)
        assertTrue(p.ongoing)
        assertEquals(3L, p.ongoingDay)
        assertFalse(p.ongoingTooLong)
    }

    @Test
    fun `未结束记录不是最后一条时仍按它自己算进行中`() {
        val cycles = listOf(
            PeriodCycle(
                startEpochDay = LocalDate.of(2026, 9, 1).toEpochDay(),
                endEpochDay = null,
            ),
            PeriodCycle(
                startEpochDay = LocalDate.of(2026, 9, 10).toEpochDay(),
                endEpochDay = LocalDate.of(2026, 9, 14).toEpochDay(),
            ),
        )
        val p = PeriodEngine.predict(cycles, today)
        assertTrue(p.ongoing) // 由 9/1 那条决定
        assertEquals(20L, p.ongoingDay)
    }

    @Test
    fun `进行中超过 15 天要提示`() {
        val start = LocalDate.of(2026, 9, 1)
        val p = PeriodEngine.predict(listOf(cycle(start, days = null)), today)
        assertTrue(p.ongoingTooLong)
        assertEquals(20L, p.ongoingDay)
    }

    // ---------- 排卵与易孕 ----------

    @Test
    fun `有历史且未推迟时给出排卵和易孕期`() {
        val cycles = listOf(
            cycle(LocalDate.of(2026, 8, 5)),
            cycle(LocalDate.of(2026, 9, 2)),
        )
        val p = PeriodEngine.predict(cycles, today)
        assertEquals(28, p.cycleLengthDays)
        assertEquals(LocalDate.of(2026, 9, 30), p.expectedStart)
        assertEquals(LocalDate.of(2026, 9, 16), p.ovulationDate)
        assertEquals(LocalDate.of(2026, 9, 11), p.fertileStart)
        assertEquals(LocalDate.of(2026, 9, 16), p.fertileEnd)
    }

    @Test
    fun `关闭生育相关展示后没有排卵`() {
        val cycles = listOf(
            cycle(LocalDate.of(2026, 8, 5)),
            cycle(LocalDate.of(2026, 9, 2)),
        )
        val p = PeriodEngine.predict(cycles, today, showFertility = false)
        assertNull(p.ovulationDate)
        assertNull(p.fertileStart)
    }

    @Test
    fun `周期不规律会被标记`() {
        val cycles = listOf(
            cycle(LocalDate.of(2026, 5, 1)),
            cycle(LocalDate.of(2026, 5, 21)),  // 20
            cycle(LocalDate.of(2026, 7, 10)),  // 50
            cycle(LocalDate.of(2026, 7, 30)),  // 20
        )
        val p = PeriodEngine.predict(cycles, today)
        assertTrue(p.irregular)
    }

    // ---------- 日历标记 ----------

    @Test
    fun `已记录优先于预测`() {
        val start = LocalDate.of(2026, 9, 18)
        val cycles = listOf(cycle(start, 5))
        val p = PeriodEngine.predict(cycles, today)
        assertEquals(PeriodDayType.RECORDED, PeriodEngine.dayType(start, cycles, p, today))
        assertEquals(
            PeriodDayType.RECORDED,
            PeriodEngine.dayType(start.plusDays(4), cycles, p, today)
        )
    }

    @Test
    fun `进行中只画到今天且不超过 15 天`() {
        val start = LocalDate.of(2026, 9, 10)
        val cycles = listOf(cycle(start, days = null))
        val p = PeriodEngine.predict(cycles, today)
        assertEquals(PeriodDayType.ONGOING, PeriodEngine.dayType(today, cycles, p, today))
        // 第 16 天起不再涂色（今天是第 11 天，9/25 是第 16 天）
        assertEquals(
            PeriodDayType.NONE,
            PeriodEngine.dayType(start.plusDays(15), cycles, p, today)
        )
    }

    @Test
    fun `预测经期与排卵标记`() {
        val cycles = listOf(
            cycle(LocalDate.of(2026, 8, 5)),
            cycle(LocalDate.of(2026, 9, 2)),
        )
        val p = PeriodEngine.predict(cycles, today)
        val expected = p.expectedStart!!
        assertEquals(PeriodDayType.PREDICTED, PeriodEngine.dayType(expected, cycles, p, today))
        assertEquals(
            PeriodDayType.PREDICTED,
            PeriodEngine.dayType(expected.plusDays(4), cycles, p, today)
        )
        assertEquals(
            PeriodDayType.OVULATION,
            PeriodEngine.dayType(p.ovulationDate!!, cycles, p, today)
        )
        assertEquals(
            PeriodDayType.FERTILE,
            PeriodEngine.dayType(p.fertileStart!!, cycles, p, today)
        )
        assertEquals(
            PeriodDayType.NONE,
            PeriodEngine.dayType(expected.plusDays(6), cycles, p, today)
        )
    }

    // ---------- 跨月 / 跨年 / 闰年 ----------

    @Test
    fun `跨年预测`() {
        val start = LocalDate.of(2026, 12, 20)
        val p = PeriodEngine.predict(listOf(cycle(start)), LocalDate.of(2026, 12, 25))
        assertEquals(LocalDate.of(2027, 1, 17), p.expectedStart)
    }

    @Test
    fun `闰年二月`() {
        val start = LocalDate.of(2028, 1, 20)
        val p = PeriodEngine.predict(listOf(cycle(start)), LocalDate.of(2028, 2, 1))
        assertEquals(LocalDate.of(2028, 2, 17), p.expectedStart)
    }
}
