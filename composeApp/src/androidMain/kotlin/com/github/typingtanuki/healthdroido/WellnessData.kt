package com.github.typingtanuki.healthdroido

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.os.Process
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private const val WELLNESS_PREFS = "wellness_counts"
private const val NOTIFICATION_COUNT_PREFIX = "notification_count_"

object WellnessData {
    fun hasUsageAccess(context: Context): Boolean =
        context.getSystemService(AppOpsManager::class.java).checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName,
        ) == AppOpsManager.MODE_ALLOWED

    fun hasNotificationAccess(context: Context): Boolean {
        val expected = ComponentName(context, WellnessNotificationListener::class.java)
        return Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            .orEmpty()
            .split(':')
            .mapNotNull(ComponentName::unflattenFromString)
            .contains(expected)
    }

    fun widgets(context: Context): List<HealthWidget> {
        val usageAccess = hasUsageAccess(context)
        val notificationAccess = hasNotificationAccess(context)
        val appUsage = if (usageAccess) runCatching { todayAppUsage(context) }.getOrDefault(emptyList()) else emptyList()
        val notifications = if (notificationAccess) NotificationCountStore.today(context) else null
        val screenTime = HealthWidget(
            "Screen time today",
            appUsage.takeIf { usageAccess }?.sumOf { it.timeMillis }?.let(::formatUsageDuration),
            if (usageAccess) "Across ${appUsage.size} apps" else "Allow Usage access to view daily and per-app time",
            usageAccess,
        )
        val notificationWidget = HealthWidget(
            "Notifications today",
            notifications?.let { "$it notifications" },
            if (notificationAccess) "Posts counted while access is enabled" else "Allow notification access to count new posts",
            notificationAccess,
        )
        return listOf(screenTime, notificationWidget) + appUsage.map { usage ->
            HealthWidget(
                title = appLabel(context, usage.packageName),
                value = formatUsageDuration(usage.timeMillis),
                supportingText = "Today",
                hasPermission = true,
            )
        }
    }

    private fun todayAppUsage(context: Context): List<AppUsageSummary> {
        val zone = ZoneId.systemDefault()
        val start = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = System.currentTimeMillis()
        val stats = context.getSystemService(UsageStatsManager::class.java)
            .queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
            .orEmpty()
            .filterNot { it.packageName == context.packageName }
            .map { AppUsageSummary(it.packageName, it.totalTimeInForeground) }
        return aggregateAppUsage(stats)
    }

    private fun appLabel(context: Context, packageName: String): String = runCatching {
        context.packageManager.getApplicationLabel(
            context.packageManager.getApplicationInfo(packageName, 0),
        ).toString()
    }.getOrDefault(packageName.substringAfterLast('.'))
}

private object NotificationCountStore {
    fun record(context: Context, packageName: String, postTime: Long) {
        if (packageName == context.packageName) return
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(postTime).atZone(zone).toLocalDate()
        val prefs = context.getSharedPreferences(WELLNESS_PREFS, Context.MODE_PRIVATE)
        val key = NOTIFICATION_COUNT_PREFIX + date
        val today = LocalDate.now(zone)
        val editor = prefs.edit().putInt(key, prefs.getInt(key, 0) + 1)
        if (prefs.getString("last_pruned_date", null) != today.toString()) {
            staleCountKeys(prefs.all.keys, today).forEach(editor::remove)
            editor.putString("last_pruned_date", today.toString())
        }
        editor.apply()
    }

    fun today(context: Context): Int {
        val today = LocalDate.now(ZoneId.systemDefault())
        val prefs = context.getSharedPreferences(WELLNESS_PREFS, Context.MODE_PRIVATE)
        val staleKeys = staleCountKeys(prefs.all.keys, today)
        if (staleKeys.isNotEmpty()) {
            val editor = prefs.edit()
            staleKeys.forEach(editor::remove)
            editor.apply()
        }
        return prefs.getInt(NOTIFICATION_COUNT_PREFIX + today, 0)
    }

    private fun staleCountKeys(keys: Set<String>, today: LocalDate): List<String> {
        val firstKeptDate = today.minusDays(29)
        return keys.filter { key ->
            key.startsWith(NOTIFICATION_COUNT_PREFIX) && runCatching {
                LocalDate.parse(key.removePrefix(NOTIFICATION_COUNT_PREFIX)).isBefore(firstKeptDate)
            }.getOrDefault(true)
        }
    }
}

class WellnessNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        NotificationCountStore.record(this, sbn.packageName, sbn.postTime)
    }
}
