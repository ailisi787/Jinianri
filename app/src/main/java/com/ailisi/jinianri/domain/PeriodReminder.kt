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
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

/**
 * 经期预计开始的提醒。
 *
 * 与事件提醒完全隔离：独立 worker、独立频道、独立通知 ID 命名空间，
 * 经期读取或计算出问题也不会影响已有的纪念日提醒。
 *
 * 窗口取「提前 N 天 ~ 预计日次日」：WorkManager 的周期任务不保证准点，
 * 设备休眠时可能延后执行，窗口留一天余量避免整天漏提醒。
 * 同一个预计开始日只提醒一次（用 SharedPreferences 记录）。
 */
class PeriodReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val db = JinianriDatabase.get(applicationContext)
        val today = LocalDate.now()
        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val periodEvents = db.events().observeAll().first()
            .filter { it.kind == EventEntity.KIND_PERIOD && it.remindDaysBefore != null }
        if (periodEvents.isEmpty()) return Result.success()

        val cyclesByEvent = db.periodCycles().all().groupBy { it.eventId }

        for (event in periodEvents) {
            val lead = event.remindDaysBefore ?: continue
            val prediction = PeriodEngine.predict(
                cycles = cyclesByEvent[event.id].orEmpty()
                    .map { PeriodCycle(it.startEpochDay, it.endEpochDay) },
                today = today,
                manualCycleDays = event.cycleLengthDays,
                manualPeriodDays = event.periodLengthDays,
                showFertility = false,
            )
            val expected = prediction.expectedStart ?: continue
            // 经期进行中不提醒
            if (prediction.ongoing) continue

            val daysUntil = ChronoUnit.DAYS.between(today, expected)
            if (daysUntil > lead || daysUntil < -1) continue

            val markerKey = "period_mark_${event.id}"
            if (prefs.getLong(markerKey, Long.MIN_VALUE) == expected.toEpochDay()) continue

            if (notify(event.id, event.title.ifBlank { "经期" }, daysUntil)) {
                prefs.edit().putLong(markerKey, expected.toEpochDay()).apply()
            }
        }
        return Result.success()
    }

    private fun notify(eventId: Long, title: String, daysUntil: Long): Boolean {
        val context = applicationContext
        // 通知被系统静默丢弃时 notify() 不会抛异常：先确认权限与频道状态，
        // 否则会写下「已提醒」标记，用户之后授权也收不到这一期的提醒
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = context.getSystemService(NotificationManager::class.java)
                ?.getNotificationChannel(JinianriApp.PERIOD_CHANNEL_ID)
            if (channel == null || channel.importance == NotificationManager.IMPORTANCE_NONE) {
                return false
            }
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("eventId", eventId)
        }
        val requestCode = (REQUEST_CODE_OFFSET + eventId).toInt()
        val pending = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = when {
            daysUntil > 0 -> "预计经期还有 $daysUntil 天"
            daysUntil == 0L -> "今天可能是预计开始日"
            else -> "预计经期已到，如已开始请记录"
        }
        val notification = NotificationCompat.Builder(context, JinianriApp.PERIOD_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        return try {
            manager.notify(-(eventId.toInt()) - 1, notification)
            true
        } catch (e: SecurityException) {
            // 通知权限未授予：不写去重标记，等用户授权后再提醒
            false
        }
    }

    companion object {
        const val PREFS_NAME = "jinianri_ui"
        private const val WORK_NAME = "jinianri_period_reminder_check"
        private const val IMMEDIATE_WORK_NAME = "jinianri_period_reminder_check_now"

        fun markerKeyOf(eventId: Long): String = "period_mark_$eventId"

        /** 通知 PendingIntent 的 request code 命名空间，避开事件提醒 */
        private const val REQUEST_CODE_OFFSET = 700_000L

        /** 每天 09:00 检查一次；用 KEEP 保持首次校准后的周期基准点，不随冷启动漂移 */
        fun schedule(context: Context) {
            val now = java.util.Calendar.getInstance()
            val target = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 9)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
            }
            if (target.before(now)) target.add(java.util.Calendar.DAY_OF_YEAR, 1)
            val initialDelay = target.timeInMillis - now.timeInMillis

            val request = PeriodicWorkRequestBuilder<PeriodReminderWorker>(1, TimeUnit.DAYS)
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

        fun checkSoon(context: Context) {
            val request = OneTimeWorkRequestBuilder<PeriodReminderWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }
}
