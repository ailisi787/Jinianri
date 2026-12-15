package com.ailisi.jinianri.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * 本机可导出的明文 JSON 备份格式（用户主动导出用于换机或备份，不会自动上传云端）。
 */
@Serializable
data class JinianriBackup(
    val version: Int = CURRENT_VERSION,
    val exportedAt: Long,
    val categories: List<BackupCategory> = emptyList(),
    val events: List<BackupEvent> = emptyList(),
    val periodCycles: List<BackupPeriodCycle> = emptyList(),
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

@Serializable
data class BackupCategory(
    val id: Long,
    val name: String,
    val color: Long,
    val icon: String,
    val sortOrder: Int = 0,
    val isSystem: Boolean = false,
)

@Serializable
data class BackupEvent(
    val id: Long,
    val title: String,
    val dateEpochDay: Long,
    val isLunar: Boolean = false,
    val lunarMonth: Int = 0,
    val lunarDay: Int = 0,
    val rule: String = "",
    val repeatYearly: Boolean = true,
    val countUp: Boolean = false,
    val categoryId: Long? = null,
    val sortOrder: Int? = null,
    val iconKey: String = "",
    val remindDaysBefore: Int? = null,
    val note: String = "",
    val kind: Int = EventEntity.KIND_EVENT,
    val cycleLengthDays: Int = 0,
    val periodLengthDays: Int = 0,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

@Serializable
data class BackupPeriodCycle(
    val eventId: Long,
    val startEpochDay: Long,
    val endEpochDay: Long? = null,
    val note: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

object BackupCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(backup: JinianriBackup): String = json.encodeToString(backup)

    fun decode(raw: String): JinianriBackup {
        val parsed = json.decodeFromString<JinianriBackup>(raw)
        require(parsed.version in 1..JinianriBackup.CURRENT_VERSION) {
            "不支持的备份版本：${parsed.version}"
        }
        require(parsed.events.none { it.title.isBlank() }) {
            "备份文件存在无效事件标题"
        }
        return parsed
    }

    fun fromEntities(
        categories: List<CategoryEntity>,
        events: List<EventEntity>,
        cycles: List<PeriodCycleEntity>,
        exportedAt: Long = System.currentTimeMillis(),
    ): JinianriBackup = JinianriBackup(
        version = JinianriBackup.CURRENT_VERSION,
        exportedAt = exportedAt,
        categories = categories.map {
            BackupCategory(
                id = it.id,
                name = it.name,
                color = it.color,
                icon = it.icon,
                sortOrder = it.sortOrder,
                isSystem = it.isSystem,
            )
        },
        events = events.map {
            BackupEvent(
                id = it.id,
                title = it.title,
                dateEpochDay = it.dateEpochDay,
                isLunar = it.isLunar,
                lunarMonth = it.lunarMonth,
                lunarDay = it.lunarDay,
                rule = it.rule,
                repeatYearly = it.repeatYearly,
                countUp = it.countUp,
                categoryId = it.categoryId,
                sortOrder = it.sortOrder,
                iconKey = it.iconKey,
                remindDaysBefore = it.remindDaysBefore,
                note = it.note,
                kind = it.kind,
                cycleLengthDays = it.cycleLengthDays,
                periodLengthDays = it.periodLengthDays,
                createdAt = it.createdAt,
                updatedAt = it.updatedAt,
            )
        },
        periodCycles = cycles.map {
            BackupPeriodCycle(
                eventId = it.eventId,
                startEpochDay = it.startEpochDay,
                endEpochDay = it.endEpochDay,
                note = it.note,
                createdAt = it.createdAt,
                updatedAt = it.updatedAt,
            )
        },
    )
}
