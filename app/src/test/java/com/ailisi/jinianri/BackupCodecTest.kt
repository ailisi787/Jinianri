package com.ailisi.jinianri

import com.ailisi.jinianri.data.BackupCategory
import com.ailisi.jinianri.data.BackupCodec
import com.ailisi.jinianri.data.BackupEvent
import com.ailisi.jinianri.data.BackupPeriodCycle
import com.ailisi.jinianri.data.EventEntity
import com.ailisi.jinianri.data.JinianriBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupCodecTest {

    @Test
    fun `JSON 备份序列化与反序列化保持字段完整`() {
        val original = JinianriBackup(
            version = JinianriBackup.CURRENT_VERSION,
            exportedAt = 1_797_000_000_000L,
            categories = listOf(
                BackupCategory(id = 1L, name = "未分类", color = 0xFF79747E, icon = "category", sortOrder = 0, isSystem = true),
                BackupCategory(id = 5L, name = "恋爱", color = 0xFFE91E63, icon = "favorite", sortOrder = 4, isSystem = false),
            ),
            events = listOf(
                BackupEvent(
                    id = 10L,
                    title = "在一起纪念",
                    dateEpochDay = 20_100L,
                    repeatYearly = true,
                    countUp = true,
                    categoryId = 5L,
                    iconKey = "two_hearts",
                    remindDaysBefore = 1,
                ),
                BackupEvent(
                    id = 11L,
                    title = "经期",
                    dateEpochDay = 20_500L,
                    repeatYearly = false,
                    kind = EventEntity.KIND_PERIOD,
                    cycleLengthDays = 28,
                    periodLengthDays = 5,
                ),
            ),
            periodCycles = listOf(
                BackupPeriodCycle(eventId = 11L, startEpochDay = 20_500L, endEpochDay = 20_504L, note = "正常"),
            ),
        )

        val encoded = BackupCodec.encode(original)
        val decoded = BackupCodec.decode(encoded)
        assertEquals(original, decoded)
    }

    @Test
    fun `不兼容版本号或空白事件标题拒绝恢复`() {
        val futureJson = BackupCodec.encode(
            JinianriBackup(version = 99, exportedAt = 1L)
        )
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode(futureJson)
        }

        val blankTitleJson = BackupCodec.encode(
            JinianriBackup(
                version = 1,
                exportedAt = 1L,
                events = listOf(BackupEvent(id = 1L, title = "   ", dateEpochDay = 20_000L)),
            )
        )
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode(blankTitleJson)
        }
    }
}
