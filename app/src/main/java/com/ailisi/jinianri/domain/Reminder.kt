package com.ailisi.jinianri.domain

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ailisi.jinianri.JinianriApp
import com.ailisi.jinianri.MainActivity
import com.ailisi.jinianri.R
import com.ailisi.jinianri.data.EventEntity
import com.ailisi.jinianri.data.JinianriDatabase
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * 每天检查一次所有设置了提前提醒的事件，
 * 在「提前 N 天 ~ 次日补发窗口」内下发一次通知，并在本机记录已提醒标记避免重复或漏报。
 */
class ReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val db = JinianriDatabase.get(applicationContext)
        val today = LocalDate.now()
        val prefs = applicationContext.getSharedPreferences(PeriodReminderWorker.PREFS_NAME, Context.MODE_PRIVATE)
        val events = db.events().observeAll().first()

        for (event in events) {
            // 经期条目的提醒由 PeriodReminderWorker 负责，这里跳过，
            // 否则会按「每年重复」的口径算出一个错误的日期
            if (event.kind == EventEntity.KIND_PERIOD) continue
            val remind = event.remindDaysBefore ?: continue
            val timing = DateEngine.timingOf(
                dateEpochDay = event.dateEpochDay,
                repeatYearly = event.repeatYearly,
                isLunar = event.isLunar,
                lunarMonth = event.lunarMonth,
                lunarDay = event.lunarDay,
                rule = event.rule,
                today = today,
            )
            val minWindow = (remind.toLong() - 1L).coerceAtLeast(0L)
            if (timing.daysUntil !in minWindow..remind.toLong()) continue

            val markerKey = markerKeyOf(event.id)
            val token = "${timing.nextDate.toEpochDay()}:$remind"
            if (prefs.getString(markerKey, null) == token) continue

            if (notify(event.id, event.title, timing.daysUntil)) {
                prefs.edit().putString(markerKey, token).apply()
            }
        }
        return Result.success()
    }

    private fun notify(eventId: Long, title: String, daysUntil: Long): Boolean {
        val context = applicationContext
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = context.getSystemService(NotificationManager::class.java)
                ?.getNotificationChannel(JinianriApp.REMINDER_CHANNEL_ID)
            if (channel == null || channel.importance == NotificationManager.IMPORTANCE_NONE) {
                return false
            }
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("eventId", eventId)
        }
        val notifyId = (EVENT_NOTIFY_OFFSET + (eventId and 0x7FFF_FFFFL)).toInt()
        val pending = PendingIntent.getActivity(
            context,
            notifyId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = if (daysUntil == 0L) "就是今天" else "还有 $daysUntil 天"
        val notification = NotificationCompat.Builder(context, JinianriApp.REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        return try {
            manager.notify(notifyId, notification)
            true
        } catch (_: SecurityException) {
            // 通知权限未授予时静默跳过，且不写去重标记，待授权后仍可提醒
            false
        }
    }

    companion object {
        private const val WORK_NAME = "jinianri_reminder_check"
        private const val IMMEDIATE_WORK_NAME = "jinianri_reminder_check_now"
        private const val EVENT_NOTIFY_OFFSET = 100_000L

        fun markerKeyOf(eventId: Long): String = "reminded_mark_$eventId"

        /**
         * 每天 09:00 检查一次；使用 KEEP 策略避免每次冷启动都把尚未跑完的 initialDelay 往前漂移。
         */
        fun schedule(context: Context) {
            val now = java.util.Calendar.getInstance()
            val target = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 9)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
            }
            if (target.before(now)) target.add(java.util.Calendar.DAY_OF_YEAR, 1)
            val initialDelay = target.timeInMillis - now.timeInMillis

            val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiresBatteryNotLow(false)
                        .build()
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        /** 新增或修改提醒事件后立刻触发一次检查（兼容今天过了 09:00 后新建当天提醒） */
        fun checkSoon(context: Context) {
            val request = OneTimeWorkRequestBuilder<ReminderWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }
}
