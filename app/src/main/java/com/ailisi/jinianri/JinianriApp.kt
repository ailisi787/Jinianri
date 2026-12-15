package com.ailisi.jinianri

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.ailisi.jinianri.data.JinianriDatabase
import com.ailisi.jinianri.data.JinianriRepository
import com.ailisi.jinianri.domain.PeriodReminderWorker
import com.ailisi.jinianri.domain.ReminderWorker
import com.ailisi.jinianri.domain.UpdateCheckWorker

class JinianriApp : Application() {
    /** 全局依赖容器 */
    lateinit var repository: JinianriRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = JinianriRepository(JinianriDatabase.get(this))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                "纪念日提醒",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "纪念日与生日的提前提醒"
            }
            manager.createNotificationChannel(channel)
            // 经期提醒用独立的中性频道：频道名在系统设置里任何人都看得到
            val periodChannel = NotificationChannel(
                PERIOD_CHANNEL_ID,
                "健康提醒",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "周期与健康状态提醒"
            }
            manager.createNotificationChannel(periodChannel)
            val updateChannel = NotificationChannel(
                UPDATE_CHANNEL_ID,
                "应用更新",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "发现新版本时提醒"
            }
            manager.createNotificationChannel(updateChannel)
        }
        ReminderWorker.schedule(this)
        PeriodReminderWorker.schedule(this)
        UpdateCheckWorker.schedule(this)
    }

    companion object {
        const val REMINDER_CHANNEL_ID = "jinianri_reminders"

        /** 经期提醒频道（中性名称，不含「经期」字样） */
        const val PERIOD_CHANNEL_ID = "jinianri_period_reminders"

        /** 版本更新提醒频道 */
        const val UPDATE_CHANNEL_ID = "jinianri_updates"
    }
}
