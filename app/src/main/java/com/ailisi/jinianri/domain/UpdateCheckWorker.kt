package com.ailisi.jinianri.domain

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ailisi.jinianri.BuildConfig
import com.ailisi.jinianri.JinianriApp
import com.ailisi.jinianri.R
import java.util.concurrent.TimeUnit

/**
 * 检查 GitHub Releases 是否有比当前安装版本更新的版本。
 *
 * 启动时跑一次（6 小时内不重复），之后每天一次。只有发现新版本、且系统通知
 * 可用时才发本地通知；同一个版本只提醒一次。真正的「服务器推送」需要 FCM
 * 或自建推送服务，这里用 WorkManager 轮询实现等效的更新提醒。
 */
class UpdateCheckWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        synchronized(CHECK_LOCK) {
            val lastCheck = prefs.getLong(KEY_LAST_CHECK, 0L)
            if (now - lastCheck < MIN_CHECK_INTERVAL_MS) return Result.success()
            prefs.edit().putLong(KEY_LAST_CHECK, now).apply()
        }

        val update = UpdateChecker.latest() ?: return Result.success()

        if (!UpdateChecker.isNewer(update.versionName, BuildConfig.VERSION_NAME)) {
            return Result.success()
        }
        if (prefs.getString(KEY_NOTIFIED_VERSION, null) == update.versionName) {
            return Result.success()
        }
        if (!canNotify()) return Result.success()

        if (notify(update)) {
            prefs.edit().putString(KEY_NOTIFIED_VERSION, update.versionName).apply()
        }
        return Result.success()
    }

    private fun canNotify(): Boolean {
        val context = applicationContext
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = context.getSystemService(NotificationManager::class.java)
                ?.getNotificationChannel(JinianriApp.UPDATE_CHANNEL_ID)
            if (channel == null || channel.importance == NotificationManager.IMPORTANCE_NONE) {
                return false
            }
        }
        return true
    }

    private fun notify(update: AppUpdate): Boolean {
        val context = applicationContext
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(update.downloadUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pending = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, JinianriApp.UPDATE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("纪念日有新版本")
            .setContentText("v${update.versionName} 已发布，点击直接下载")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    companion object {
        private const val PREFS_NAME = "jinianri_ui"
        private const val KEY_LAST_CHECK = "last_update_check_at"
        private const val KEY_NOTIFIED_VERSION = "last_notified_update"
        private const val MIN_CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000L
        private const val NOTIFICATION_ID = 9001
        private const val WORK_NAME = "jinianri_update_check"
        private const val ONE_TIME_WORK_NAME = "jinianri_update_check_now"
        private val CHECK_LOCK = Any()

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val manager = WorkManager.getInstance(context)

            val periodic = PeriodicWorkRequestBuilder<UpdateCheckWorker>(1, TimeUnit.DAYS)
                .setConstraints(constraints)
                .setInitialDelay(2, TimeUnit.HOURS)
                .build()
            manager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodic,
            )

            // 每次启动尽早检查一次；已有未完成的检查时保留，不重复排队
            val oneTime = OneTimeWorkRequestBuilder<UpdateCheckWorker>()
                .setConstraints(constraints)
                .build()
            manager.enqueueUniqueWork(
                ONE_TIME_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                oneTime,
            )
        }
    }
}
