package com.ailisi.jinianri

import com.ailisi.jinianri.domain.PeriodCycle
import com.ailisi.jinianri.domain.PeriodRules
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PeriodRulesTest {

    private val today = LocalDate.of(2026, 9, 20)

    private fun cycle(start: LocalDate, end: LocalDate? = null) = PeriodCycle(
        startEpochDay = start.toEpochDay(),
        endEpochDay = end?.toEpochDay(),
    )

    @Test
    fun `正常记录通过`() {
        assertNull(
            PeriodRules.validate(
                start = LocalDate.of(2026, 9, 15),
                end = LocalDate.of(2026, 9, 19),
                existing = emptyList(),
                today = today,
            )
        )
    }

    @Test
    fun `开始日期不能晚于今天`() {
        assertNotNull(
            PeriodRules.validate(
                start = LocalDate.of(2026, 9, 21),
                end = null,
                existing = emptyList(),
                today = today,
            )
        )
    }

    @Test
    fun `结束日期不能早于开始`() {
        assertNotNull(
            PeriodRules.validate(
                start = LocalDate.of(2026, 9, 18),
                end = LocalDate.of(2026, 9, 17),
                existing = emptyList(),
                today = today,
            )
        )
    }

    @Test
    fun `结束日期不能晚于今天`() {
        assertNotNull(
            PeriodRules.validate(
                start = LocalDate.of(2026, 9, 18),
                end = LocalDate.of(2026, 9, 21),
                existing = emptyList(),
                today = today,
            )
        )
    }

    @Test
    fun `单次经期不能超过 15 天`() {
        assertNotNull(
            PeriodRules.validate(
                start = LocalDate.of(2026, 9, 1),
                end = LocalDate.of(2026, 9, 16),
                existing = emptyList(),
                today = today,
            )
        )
    }

    @Test
    fun `同一天不能重复记录`() {
        val existing = listOf(cycle(LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 5)))
        assertNotNull(
            PeriodRules.validate(
                start = LocalDate.of(2026, 8, 1),
                end = null,
                existing = existing,
                today = today,
            )
        )
    }

    @Test
    fun `与已有记录重叠时报错`() {
        val existing = listOf(cycle(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 5)))
        assertNotNull(
            PeriodRules.validate(
                start = LocalDate.of(2026, 9, 4),
                end = LocalDate.of(2026, 9, 8),
                existing = existing,
                today = today,
            )
        )
    }

    @Test
    fun `已有未结束记录时不能再开一条`() {
        val existing = listOf(cycle(LocalDate.of(2026, 9, 15)))
        assertNotNull(
            PeriodRules.validate(
                start = LocalDate.of(2026, 9, 19),
                end = null,
                existing = existing,
                today = today,
            )
        )
    }

    @Test
    fun `编辑自身时排除自己`() {
        val self = cycle(LocalDate.of(2026, 9, 15), LocalDate.of(2026, 9, 19))
        assertNull(
            PeriodRules.validate(
                start = LocalDate.of(2026, 9, 15),
                end = LocalDate.of(2026, 9, 19),
                existing = listOf(self),
                today = today,
                editing = self,
            )
        )
    }

    @Test
    fun `未结束记录不能盖住后面的已结束记录`() {
        val existing = listOf(
            cycle(LocalDate.of(2026, 9, 10), LocalDate.of(2026, 9, 14)),
        )
        // 未结束记录隐含 [开始日, 今天]，9/1 会把 9/10 那条盖住
        assertNotNull(
            PeriodRules.validate(
                start = LocalDate.of(2026, 9, 1),
                end = null,
                existing = existing,
                today = today,
            )
        )
    }

    @Test
    fun `已经超长的历史记录仍然可以保存`() {
        val existing = cycle(LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 25))
        assertNull(
            PeriodRules.validate(
                start = LocalDate.of(2026, 8, 1),
                end = LocalDate.of(2026, 8, 25),
                existing = listOf(existing),
                today = today,
                editing = existing,
            )
        )
    }

    @Test
    fun `间隔过短需要确认`() {
        val existing = listOf(cycle(LocalDate.of(2026, 9, 10), LocalDate.of(2026, 9, 14)))
        assertTrue(
            PeriodRules.isTooClose(LocalDate.of(2026, 9, 18), existing)
        )
        assertFalse(
            PeriodRules.isTooClose(LocalDate.of(2026, 10, 10), existing)
        )
    }
}
