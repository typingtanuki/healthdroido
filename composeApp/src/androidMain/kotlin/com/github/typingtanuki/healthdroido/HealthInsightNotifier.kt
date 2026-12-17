package com.github.typingtanuki.healthdroido

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest
import java.time.Instant

internal object HealthInsightNotifier {
    private const val CHANNEL_ID = "health_insight_alerts"
    private const val NOTIFICATION_ID = 7311
    private const val HIGH_HEART_RATE_NOTIFICATION_ID = 7312
    private const val STATE_PREFERENCES = "health_insight_notification_state"
    private const val LAST_SIGNATURE = "last_signature"
    private const val LAST_HIGH_HEART_RATE_SIGNATURE = "last_high_heart_rate_signature"

    fun clearLastFinding(context: Context) {
        context
            .getSharedPreferences(STATE_PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .remove(LAST_SIGNATURE)
            .apply()
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }

    fun clearHighHeartRateWarning(context: Context) {
        context
            .getSharedPreferences(STATE_PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .remove(LAST_HIGH_HEART_RATE_SIGNATURE)
            .apply()
        context.getSystemService(NotificationManager::class.java).cancel(HIGH_HEART_RATE_NOTIFICATION_ID)
    }

    fun notifyHighHeartRateWarning(
        context: Context,
        reading: HeartRateReading?,
        thresholdBpm: Int?,
        now: Instant,
    ) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!isCurrentHeartRateAboveThreshold(reading, thresholdBpm, now)) {
            manager.cancel(HIGH_HEART_RATE_NOTIFICATION_ID)
            return
        }
        if (!notificationsAllowed(context)) return
        val currentReading = reading ?: return
        val threshold = thresholdBpm ?: return
        val state = context.getSharedPreferences(STATE_PREFERENCES, Context.MODE_PRIVATE)
        val signature = "$threshold:${currentReading.measuredAt}"
        if (state.getString(LAST_HIGH_HEART_RATE_SIGNATURE, null) == signature) return

        NotificationCategories.createGroups(manager)
        NotificationCategories.createChannel(
            manager,
            CHANNEL_ID,
            "Health trend alerts",
            NotificationManager.IMPORTANCE_DEFAULT,
            NotificationCategories.ALERT,
        )
        val intent =
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pendingIntent =
            PendingIntent.getActivity(
                context,
                HIGH_HEART_RATE_NOTIFICATION_ID,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val notification =
            Notification
                .Builder(context, CHANNEL_ID)
                .setAppNotificationIcon(context)
                .setContentTitle("Heart rate above your threshold")
                .setContentText("A recent Health Connect reading exceeded the bpm threshold you set.")
                .setStyle(
                    Notification.BigTextStyle().bigText(
                        "A recent Health Connect reading exceeded your personal threshold of $threshold bpm. This is a reading alert, not a diagnosis.",
                    ),
                ).setContentIntent(pendingIntent)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .build()
        manager.notify(HIGH_HEART_RATE_NOTIFICATION_ID, notification)
        state.edit().putString(LAST_HIGH_HEART_RATE_SIGNATURE, signature).apply()
    }

    fun notifyFindings(
        context: Context,
        findings: List<ReviewWidget>,
    ) {
        if (findings.isEmpty()) {
            clearLastFinding(context)
            return
        }
        val settings = context.getSharedPreferences("healthdroido_settings", Context.MODE_PRIVATE)
        if (!settings.getBoolean("health_insight_notifications_enabled", false) ||
            !notificationsAllowed(context)
        ) {
            return
        }

        val digestInput =
            findings
                .map { "${it.category.name}|${it.widget.title}|${it.reason}" }
                .sorted()
                .joinToString("\n")
        val signature =
            MessageDigest
                .getInstance("SHA-256")
                .digest(digestInput.toByteArray(Charsets.UTF_8))
                .joinToString("") { byte -> "%02x".format(byte) }
        val state = context.getSharedPreferences(STATE_PREFERENCES, Context.MODE_PRIVATE)
        if (state.getString(LAST_SIGNATURE, null) == signature) return

        val manager = context.getSystemService(NotificationManager::class.java)
        NotificationCategories.createGroups(manager)
        NotificationCategories.createChannel(
            manager,
            CHANNEL_ID,
            "Health trend alerts",
            NotificationManager.IMPORTANCE_DEFAULT,
            NotificationCategories.ALERT,
        )
        val intent =
            Intent(context, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
        val pendingIntent =
            PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val notification =
            Notification
                .Builder(context, CHANNEL_ID)
                .setAppNotificationIcon(context)
                .setContentTitle("Check your recent health trends")
                .setContentText(
                    "Repeated changes from your personal baseline were recorded. Review them in healthdroido.",
                ).setStyle(
                    Notification.BigTextStyle().bigText(
                        "Repeated changes from your personal baseline were recorded. This is not a diagnosis. Open healthdroido → More → For review for context.",
                    ),
                ).setContentIntent(pendingIntent)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .build()
        manager.notify(NOTIFICATION_ID, notification)
        state.edit().putString(LAST_SIGNATURE, signature).apply()
    }

    private fun notificationsAllowed(context: Context): Boolean {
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
