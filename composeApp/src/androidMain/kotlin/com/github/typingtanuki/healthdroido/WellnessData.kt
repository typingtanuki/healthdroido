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
private const val APP_NOTIFICATION_COUNT_PREFIX = "notification_app_count_"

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
        val appUsage = if (usageAccess) runCatching { appUsage(context, 1) }.getOrDefault(emptyList()) else emptyList()
        val weeklyUsage = if (usageAccess) runCatching { appUsage(context, 7) }.getOrDefault(emptyList()) else emptyList()
        val notifications = if (notificationAccess) NotificationCountStore.today(context) else null
        val todayNoisyApps = if (notificationAccess) NotificationCountStore.apps(context, 1) else emptyList()
        val weeklyNoisyApps = if (notificationAccess) NotificationCountStore.apps(context, 7) else emptyList()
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
        val topApps = HealthWidget(
            title = "Top apps today",
            value = "Top ${minOf(appUsage.size, 5)}",
            supportingText = if (appUsage.isEmpty()) {
                if (usageAccess) "No app usage" else "Allow Usage access to view app time"
            } else null,
            hasPermission = usageAccess,
            hasData = appUsage.isNotEmpty(),
            barItems = appUsage.take(5).map { usage ->
                WellnessBarItem(
                    appLabel(context, usage.packageName),
                    formatUsageDuration(usage.timeMillis),
                    wellnessBarFraction(usage.timeMillis, appUsage.sumOf { it.timeMillis }),
                )
            },
        )
        val weeklyScreenTime = HealthWidget(
            "Screen time this week",
            weeklyUsage.takeIf { usageAccess }?.sumOf { it.timeMillis }?.let(::formatUsageDuration),
            if (usageAccess) "Last 7 days" else "Allow Usage access to view weekly time",
            usageAccess,
        )
        return listOf(
            screenTime,
            notificationWidget,
            topApps,
            weeklyScreenTime,
            noisyAppsWidget(context, "Noisiest apps today", todayNoisyApps, notificationAccess),
            noisyAppsWidget(context, "Noisiest apps this week", weeklyNoisyApps, notificationAccess),
        )
    }

    private fun noisyAppsWidget(
        context: Context,
        title: String,
        apps: List<AppCountSummary>,
        hasAccess: Boolean,
    ) = HealthWidget(
        title = title,
        value = "Top ${minOf(apps.size, 5)}",
        supportingText = if (apps.isEmpty()) {
            if (hasAccess) "No notifications counted" else "Allow notification access to count posts"
        } else null,
        hasPermission = hasAccess,
        hasData = apps.isNotEmpty(),
        barItems = apps.take(5).map { app ->
            WellnessBarItem(
                appLabel(context, app.packageName),
                "${app.count} notifications",
                wellnessBarFraction(app.count.toLong(), apps.sumOf { it.count }.toLong()),
            )
        },
    )

    private fun appUsage(context: Context, days: Long): List<AppUsageSummary> {
        val zone = ZoneId.systemDefault()
        val start = LocalDate.now(zone).minusDays(days - 1).atStartOfDay(zone).toInstant().toEpochMilli()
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
        val appKey = "$APP_NOTIFICATION_COUNT_PREFIX$date|$packageName"
        val editor = prefs.edit()
            .putInt(key, prefs.getInt(key, 0) + 1)
            .putInt(appKey, prefs.getInt(appKey, 0) + 1)
        if (prefs.getString("last_pruned_date", null) != today.toString()) {
            staleCountKeys(prefs.all.keys, today).forEach(editor::remove)
            editor.putString("last_pruned_date", today.toString())
        }
        editor.apply()
    }

    fun today(context: Context): Int {
        val today = LocalDate.now(ZoneId.systemDefault())
        val prefs = context.getSharedPreferences(WELLNESS_PREFS, Context.MODE_PRIVATE)
        prune(prefs, today)
        return prefs.getInt(NOTIFICATION_COUNT_PREFIX + today, 0)
    }

    fun apps(context: Context, days: Long): List<AppCountSummary> {
        val today = LocalDate.now(ZoneId.systemDefault())
        val prefs = context.getSharedPreferences(WELLNESS_PREFS, Context.MODE_PRIVATE)
        prune(prefs, today)
        val datePrefix = APP_NOTIFICATION_COUNT_PREFIX
        val firstDate = today.minusDays(days - 1).toString()
        val counts = prefs.all.mapNotNull { (key, value) ->
            if (!key.startsWith(datePrefix)) return@mapNotNull null
            val date = key.removePrefix(datePrefix).substringBefore('|')
            if (date < firstDate || date > today.toString()) return@mapNotNull null
            val packageName = key.substringAfter('|', "")
            (value as? Int)?.let { AppCountSummary(packageName, it) }
        }
        return aggregateAppCounts(counts)
    }

    private fun prune(prefs: android.content.SharedPreferences, today: LocalDate) {
        val staleKeys = staleCountKeys(prefs.all.keys, today)
        if (staleKeys.isNotEmpty()) {
            val editor = prefs.edit()
            staleKeys.forEach(editor::remove)
            editor.apply()
        }
    }

    private fun staleCountKeys(keys: Set<String>, today: LocalDate): List<String> {
        val firstKeptDate = today.minusDays(29)
        return keys.filter { key ->
            when {
                key.startsWith(NOTIFICATION_COUNT_PREFIX) -> runCatching {
                    LocalDate.parse(key.removePrefix(NOTIFICATION_COUNT_PREFIX)).isBefore(firstKeptDate)
                }.getOrDefault(true)
                key.startsWith(APP_NOTIFICATION_COUNT_PREFIX) -> runCatching {
                    LocalDate.parse(key.removePrefix(APP_NOTIFICATION_COUNT_PREFIX).substringBefore('|')).isBefore(firstKeptDate)
                }.getOrDefault(true)
                else -> false
            }
        }
    }
}

class WellnessNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        NotificationCountStore.record(this, sbn.packageName, sbn.postTime)
    }
}
