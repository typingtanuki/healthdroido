package com.github.typingtanuki.healthdroido

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class StepTargetNotificationWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val settings = applicationContext.getSharedPreferences("healthdroido_settings", Context.MODE_PRIVATE)
        val target = settings.getLong("daily_steps_target", 0L)
        if (!settings.getBoolean(KEY_ENABLED, false) ||
            validateStepTarget(target) != null ||
            !notificationsAllowed(applicationContext)
        ) {
            return Result.success()
        }

        return try {
            if (HealthConnectClient.getSdkStatus(applicationContext, HEALTH_CONNECT_PACKAGE) !=
                HealthConnectClient.SDK_AVAILABLE
            ) {
                return Result.success()
            }
            val client = HealthConnectClient.getOrCreate(applicationContext)
            if (client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND) !=
                HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
            ) {
                return Result.success()
            }

            val permissions = client.permissionController.getGrantedPermissions()
            val stepPermission = HealthPermission.getReadPermission(StepsRecord::class)
            if (stepPermission !in permissions ||
                HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND !in permissions
            ) {
                return Result.success()
            }

            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val now = Instant.now()
            val start = today.atStartOfDay(zone).toInstant()
            val steps =
                client.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(start, now),
                    ),
                )[StepsRecord.COUNT_TOTAL]
            if (LocalDate.now(zone) != today) return Result.success()
            notifyIfTargetReached(applicationContext, steps, target, today)
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: SecurityException) {
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val KEY_ENABLED = "step_target_notifications_enabled"
        const val CHANNEL_ID = "step_target_notifications"
        const val STATE_PREFERENCES = "step_target_notifications_state"
        const val KEY_LAST_NOTIFIED_DATE = "last_notified_date"
        const val HEALTH_CONNECT_PACKAGE = "com.google.android.apps.healthdata"
        private const val NOTIFICATION_ID = 7310
        private val notificationLock = Any()

        fun notifyIfTargetReached(
            context: Context,
            steps: Long?,
            target: Long?,
            today: LocalDate,
        ) {
            val settings = context.getSharedPreferences("healthdroido_settings", Context.MODE_PRIVATE)
            if (!settings.getBoolean(KEY_ENABLED, false) || !notificationsAllowed(context)) return
            val state = context.getSharedPreferences(STATE_PREFERENCES, Context.MODE_PRIVATE)
            synchronized(notificationLock) {
                if (!shouldNotifyStepTarget(steps, target, today, state.getString(KEY_LAST_NOTIFIED_DATE, null)) ||
                    !settings.getBoolean(KEY_ENABLED, false) ||
                    !notificationsAllowed(context)
                ) {
                    return
                }
                val manager = context.getSystemService(NotificationManager::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    NotificationCategories.createGroups(manager)
                    NotificationCategories.createChannel(
                        manager,
                        CHANNEL_ID,
                        "Step target notifications",
                        NotificationManager.IMPORTANCE_DEFAULT,
                        NotificationCategories.PROGRESS,
                    )
                }
                val notification =
                    Notification
                        .Builder(context, CHANNEL_ID)
                        .setAppNotificationIcon(context)
                        .setContentTitle("Daily step target reached")
                        .setContentText("You’ve met your step goal for today.")
                        .setVisibility(Notification.VISIBILITY_PRIVATE)
                        .setAutoCancel(true)
                        .build()
                manager.notify(NOTIFICATION_ID, notification)
                state.edit().putString(KEY_LAST_NOTIFIED_DATE, today.toString()).apply()
            }
        }

        fun notificationsAllowed(context: Context): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            return manager.areNotificationsEnabled() &&
                (
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
                        manager.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE
                )
        }
    }
}

object StepTargetNotificationScheduler {
    private const val UNIQUE_WORK_NAME = "step-target-notification-check"

    fun sync(
        context: Context,
        shouldRun: Boolean,
    ) {
        val manager = WorkManager.getInstance(context)
        if (shouldRun) {
            val request = PeriodicWorkRequestBuilder<StepTargetNotificationWorker>(30, TimeUnit.MINUTES).build()
            manager.enqueueUniquePeriodicWork(UNIQUE_WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        } else {
            manager.cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}
