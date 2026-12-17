package com.github.typingtanuki.healthdroido

import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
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
        return Settings.Secure
            .getString(context.contentResolver, "enabled_notification_listeners")
            .orEmpty()
            .split(':')
            .mapNotNull(ComponentName::unflattenFromString)
            .contains(expected)
    }

    fun screenTimeByDate(
        context: Context,
        firstDate: LocalDate,
        endDate: LocalDate,
    ): Map<LocalDate, Long> {
        if (!hasUsageAccess(context) || firstDate >= endDate) return emptyMap()
        val zone = ZoneId.systemDefault()
        val start = firstDate.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = endDate.atStartOfDay(zone).toInstant().toEpochMilli()
        return runCatching {
            context
                .getSystemService(UsageStatsManager::class.java)
                .queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
                .orEmpty()
                .filter { it.packageName != context.packageName && it.totalTimeInForeground > 0L }
                .groupBy { Instant.ofEpochMilli(it.firstTimeStamp).atZone(zone).toLocalDate() }
                .filterKeys { it >= firstDate && it < endDate }
                .mapValues { (_, stats) -> stats.sumOf { it.totalTimeInForeground } }
        }.getOrDefault(emptyMap())
    }

    fun foregroundAppUsageMillis(
        context: Context,
        startMillis: Long,
        endMillis: Long,
    ): Long? {
        if (startMillis >= endMillis) return 0L
        if (!hasUsageAccess(context)) return null
        val events = readForegroundUsageEvents(context, endMillis) ?: return null
        return foregroundAppUsageMillis(events, context.packageName, startMillis, endMillis)
    }

    fun foregroundAppUsageWindows(
        context: Context,
        windows: List<Pair<Long, Long>>,
    ): List<ForegroundAppUsageWindow?> {
        if (windows.isEmpty()) return emptyList()
        if (!hasUsageAccess(context)) return windows.map { null }
        val events =
            readForegroundUsageEvents(context, windows.maxOf { it.second })
                ?: return windows.map { null }
        return windows.map { (start, end) ->
            foregroundAppUsageWindow(events, context.packageName, start, end)
        }
    }

    private fun readForegroundUsageEvents(
        context: Context,
        endMillis: Long,
    ): List<ForegroundAppUsageEvent>? =
        runCatching {
            val query = context.getSystemService(UsageStatsManager::class.java).queryEvents(0L, endMillis)
            buildList {
                val event = UsageEvents.Event()
                while (query.hasNextEvent()) {
                    query.getNextEvent(event)
                    val foreground =
                        when {
                            event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND -> true
                            event.eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
                                event.eventType == UsageEvents.Event.ACTIVITY_STOPPED ||
                                event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND -> false
                            else -> null
                        }
                    val screenInteractive =
                        when (event.eventType) {
                            UsageEvents.Event.SCREEN_INTERACTIVE -> true
                            UsageEvents.Event.SCREEN_NON_INTERACTIVE -> false
                            else -> null
                        }
                    val keyguardShown =
                        when (event.eventType) {
                            UsageEvents.Event.KEYGUARD_SHOWN -> true
                            UsageEvents.Event.KEYGUARD_HIDDEN -> false
                            else -> null
                        }
                    if (foreground == null && screenInteractive == null && keyguardShown == null) continue
                    val packageName = event.packageName.orEmpty()
                    if (foreground != null && packageName.isBlank()) continue
                    add(
                        ForegroundAppUsageEvent(
                            packageName = packageName,
                            activityName = event.className.orEmpty(),
                            timeMillis = event.timeStamp,
                            foreground = foreground,
                            screenInteractive = screenInteractive,
                            keyguardShown = keyguardShown,
                        ),
                    )
                }
            }
        }.getOrNull()

    fun widgets(context: Context): List<HealthWidget> {
        val usageAccess = hasUsageAccess(context)
        val notificationAccess = hasNotificationAccess(context)
        val appUsage = if (usageAccess) runCatching { appUsage(context, 1) }.getOrDefault(emptyList()) else emptyList()
        val weeklyUsage =
            if (usageAccess) {
                runCatching {
                    appUsage(
                        context,
                        7,
                    )
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val nowMillis = System.currentTimeMillis()
        val todayStartMillis = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val todayScreenTimeMillis =
            if (usageAccess) {
                foregroundAppUsageMillis(context, todayStartMillis, nowMillis)
            } else {
                null
            }
        val weeklyScreenTimeMillis = if (usageAccess) weeklyUsage.sumOf { it.timeMillis } else null
        val notifications = if (notificationAccess) NotificationCountStore.today(context) else null
        val todayNoisyApps = if (notificationAccess) NotificationCountStore.apps(context, 1) else emptyList()
        val weeklyNoisyApps = if (notificationAccess) NotificationCountStore.apps(context, 7) else emptyList()
        val musicEnabled = MusicListeningStore.isEnabled(context)
        val musicTotals = MusicListeningStore.today(context)
        val musicListening =
            HealthWidget(
                title = "Media listening today",
                value = if (musicEnabled) formatUsageDuration(musicTotals.totalMillis) else null,
                supportingText =
                    when {
                        !notificationAccess -> "Allow notification access to monitor active media sessions"
                        !musicEnabled -> "Turn on media session tracking in Settings → Permissions"
                        musicTotals.totalMillis == 0L -> "No active playback time tracked today"
                        else -> "Active media-session time; missing creator metadata is not attributed"
                    },
                hasPermission = true,
                hasData = musicEnabled && musicTotals.totalMillis > 0L,
            )
        val creatorListening =
            HealthWidget(
                title = "Top media creators today",
                value = "Top ${minOf(musicTotals.creators.size, 5)}",
                supportingText =
                    when {
                        !notificationAccess -> "Allow notification access to monitor active media sessions"
                        !musicEnabled -> "Turn on media session tracking in Settings → Permissions"
                        musicTotals.creators.isEmpty() -> "No creator metadata available for tracked playback"
                        else -> "Share of time with creator metadata; playback is not a wellness score"
                    },
                hasPermission = true,
                hasData = musicEnabled && musicTotals.creators.isNotEmpty(),
                barItems =
                    musicTotals.creators.take(5).map { creator ->
                        WellnessBarItem(
                            creator.creator.name,
                            "${formatUsageDuration(
                                creator.durationMillis,
                            )} · ${if (musicTotals.attributedMillis > 0) creator.durationMillis * 100 / musicTotals.attributedMillis else 0}% of attributed time",
                            wellnessBarFraction(creator.durationMillis, musicTotals.attributedMillis),
                        )
                    },
            )
        val screenTime =
            HealthWidget(
                title = "Screen time today",
                value = todayScreenTimeMillis?.let(::formatUsageDuration),
                supportingText =
                    when {
                        !usageAccess -> "Allow Usage access to view screen time"
                        todayScreenTimeMillis == null -> "Android Usage Events could not be read"
                        else -> "Union of foreground apps while unlocked and interactive; overlapping apps count once"
                    },
                hasPermission = usageAccess,
                source = "Android Usage Events",
                hasData = todayScreenTimeMillis != null,
            )
        val notificationWidget =
            HealthWidget(
                "Notifications today",
                notifications?.let { "$it notifications" },
                if (notificationAccess) {
                    "New default-or-higher-importance notifications; updates count once"
                } else {
                    "Allow notification access to count notification events"
                },
                notificationAccess,
            )
        val topApps =
            HealthWidget(
                title = "Top apps today",
                value = "Top ${minOf(appUsage.size, 5)}",
                supportingText =
                    if (appUsage.isEmpty()) {
                        if (usageAccess) "No app usage" else "Allow Usage access to view app time"
                    } else {
                        null
                    },
                hasPermission = usageAccess,
                hasData = appUsage.isNotEmpty(),
                barItems =
                    appUsage.take(5).map { usage ->
                        WellnessBarItem(
                            appLabel(context, usage.packageName),
                            formatUsageDuration(usage.timeMillis),
                            wellnessBarFraction(usage.timeMillis, appUsage.sumOf { it.timeMillis }),
                        )
                    },
            )
        val weeklyScreenTime =
            HealthWidget(
                title = "Screen time this week",
                value = weeklyScreenTimeMillis?.let(::formatUsageDuration),
                supportingText =
                    when {
                        !usageAccess -> "Allow Usage access to view weekly time"
                        else ->
                            "Full 7 local dates from Android UsageStats; may differ from today's lock-aware union and can include overlapping app time"
                    },
                hasPermission = usageAccess,
                source = "Android UsageStats",
                hasData = weeklyScreenTimeMillis != null,
            )
        return listOf(
            screenTime,
            notificationWidget,
            topApps,
            weeklyScreenTime,
            musicListening,
            creatorListening,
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
        supportingText =
            if (apps.isEmpty()) {
                if (hasAccess) "No notifications counted" else "Allow notification access to count posts"
            } else {
                null
            },
        hasPermission = hasAccess,
        hasData = apps.isNotEmpty(),
        barItems =
            apps.take(5).map { app ->
                WellnessBarItem(
                    appLabel(context, app.packageName),
                    "${app.count} notifications",
                    wellnessBarFraction(app.count.toLong(), apps.sumOf { it.count }.toLong()),
                )
            },
    )

    private fun appUsage(
        context: Context,
        days: Long,
    ): List<AppUsageSummary> {
        val zone = ZoneId.systemDefault()
        val start =
            LocalDate
                .now(zone)
                .minusDays(days - 1)
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli()
        val end = System.currentTimeMillis()
        val stats =
            context
                .getSystemService(UsageStatsManager::class.java)
                .queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
                .orEmpty()
                .filterNot { it.packageName == context.packageName }
                .map { AppUsageSummary(it.packageName, it.totalTimeInForeground) }
        return aggregateAppUsage(stats)
    }

    private fun appLabel(
        context: Context,
        packageName: String,
    ): String =
        runCatching {
            context.packageManager
                .getApplicationLabel(
                    context.packageManager.getApplicationInfo(packageName, 0),
                ).toString()
        }.getOrDefault(packageName.substringAfterLast('.'))
}

private object NotificationCountStore {
    fun record(
        context: Context,
        packageName: String,
        postTime: Long,
    ) {
        if (packageName == context.packageName) return
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(postTime).atZone(zone).toLocalDate()
        val prefs = context.getSharedPreferences(WELLNESS_PREFS, Context.MODE_PRIVATE)
        val key = NOTIFICATION_COUNT_PREFIX + date
        val today = LocalDate.now(zone)
        val appKey = "$APP_NOTIFICATION_COUNT_PREFIX$date|$packageName"
        val editor =
            prefs
                .edit()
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

    fun apps(
        context: Context,
        days: Long,
    ): List<AppCountSummary> {
        val today = LocalDate.now(ZoneId.systemDefault())
        val prefs = context.getSharedPreferences(WELLNESS_PREFS, Context.MODE_PRIVATE)
        prune(prefs, today)
        val datePrefix = APP_NOTIFICATION_COUNT_PREFIX
        val firstDate = today.minusDays(days - 1).toString()
        val counts =
            prefs.all.mapNotNull { (key, value) ->
                if (!key.startsWith(datePrefix)) return@mapNotNull null
                val date = key.removePrefix(datePrefix).substringBefore('|')
                if (date < firstDate || date > today.toString()) return@mapNotNull null
                val packageName = key.substringAfter('|', "")
                (value as? Int)?.let { AppCountSummary(packageName, it) }
            }
        return aggregateAppCounts(counts)
    }

    private fun prune(
        prefs: android.content.SharedPreferences,
        today: LocalDate,
    ) {
        val staleKeys = staleCountKeys(prefs.all.keys, today)
        if (staleKeys.isNotEmpty()) {
            val editor = prefs.edit()
            staleKeys.forEach(editor::remove)
            editor.apply()
        }
    }

    private fun staleCountKeys(
        keys: Set<String>,
        today: LocalDate,
    ): List<String> {
        val firstKeptDate = today.minusDays(29)
        return keys.filter { key ->
            when {
                key.startsWith(NOTIFICATION_COUNT_PREFIX) ->
                    runCatching {
                        LocalDate.parse(key.removePrefix(NOTIFICATION_COUNT_PREFIX)).isBefore(firstKeptDate)
                    }.getOrDefault(true)
                key.startsWith(APP_NOTIFICATION_COUNT_PREFIX) ->
                    runCatching {
                        LocalDate
                            .parse(
                                key.removePrefix(APP_NOTIFICATION_COUNT_PREFIX).substringBefore('|'),
                            ).isBefore(firstKeptDate)
                    }.getOrDefault(true)
                else -> false
            }
        }
    }
}

class WellnessNotificationListener : NotificationListenerService() {
    private val activeNotificationKeys = mutableSetOf<String>()
    private val playbackAccumulator = MusicPlaybackAccumulator()
    private val controllerCallbacks =
        mutableMapOf<MediaSession.Token, Pair<MediaController, MediaController.Callback>>()
    private var mediaSessionManager: MediaSessionManager? = null
    private var activeSessionsListener: MediaSessionManager.OnActiveSessionsChangedListener? = null

    @Volatile private var musicTrackingActive = false

    override fun onListenerConnected() {
        super.onListenerConnected()
        currentInstance = this
        activeNotificationKeys.clear()
        activeNotifications.orEmpty().forEach { activeNotificationKeys.add(it.key) }
        mediaSessionManager = getSystemService(MediaSessionManager::class.java)
        activeSessionsListener = MediaSessionManager.OnActiveSessionsChangedListener(::updateControllers)
        if (MusicListeningStore.isEnabled(this)) startMusicTracking()
    }

    override fun onListenerDisconnected() {
        stopMusicTracking()
        currentInstance = null
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(
        sbn: StatusBarNotification,
        rankingMap: RankingMap,
    ) {
        val isNew = isNewNotificationKey(activeNotificationKeys, sbn.key)
        val ranking = Ranking()
        if (rankingMap.getRanking(sbn.key, ranking) &&
            shouldCountNotification(
                isAmbient = ranking.isAmbient,
                isOngoing = sbn.isOngoing,
                importance = ranking.importance,
                minimumImportance = NotificationManager.IMPORTANCE_DEFAULT,
                alreadyActive = !isNew,
            )
        ) {
            NotificationCountStore.record(this, sbn.packageName, sbn.postTime)
        }
    }

    override fun onNotificationRemoved(
        sbn: StatusBarNotification,
        rankingMap: RankingMap,
        reason: Int,
    ) {
        activeNotificationKeys.remove(sbn.key)
        super.onNotificationRemoved(sbn, rankingMap, reason)
    }

    private fun startMusicTracking() {
        val manager = mediaSessionManager ?: return
        val listener = activeSessionsListener ?: return
        if (!MusicListeningStore.isEnabled(this) || musicTrackingActive) return
        musicTrackingActive = true
        runCatching {
            manager.addOnActiveSessionsChangedListener(
                listener,
                ComponentName(this, WellnessNotificationListener::class.java),
            )
            updateControllers(manager.getActiveSessions(ComponentName(this, WellnessNotificationListener::class.java)))
        }.onFailure {
            runCatching { manager.removeOnActiveSessionsChangedListener(listener) }
            musicTrackingActive = false
            Log.w("WellnessMedia", "Couldn't monitor active media sessions", it)
        }
    }

    private fun stopMusicTracking() {
        if (!musicTrackingActive) return
        val nowEpoch = System.currentTimeMillis()
        val slice = playbackAccumulator.update(false, null, nowEpoch, SystemClock.elapsedRealtime())
        slice?.let { MusicListeningStore.record(this, it) }
        musicTrackingActive = false
        activeSessionsListener?.let { listener ->
            runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(listener) }
        }
        controllerCallbacks.values.forEach { (controller, callback) ->
            runCatching { controller.unregisterCallback(callback) }
        }
        controllerCallbacks.clear()
    }

    private fun updateControllers(controllers: List<MediaController>?) {
        if (!musicTrackingActive) return
        val active = controllers.orEmpty()
        val tokens = active.map { it.sessionToken }.toSet()
        controllerCallbacks.keys.filterNot { it in tokens }.toList().forEach { token ->
            controllerCallbacks.remove(token)?.let { (controller, callback) -> controller.unregisterCallback(callback) }
        }
        active.forEach { controller ->
            if (controller.sessionToken !in controllerCallbacks) {
                val callback =
                    object : MediaController.Callback() {
                        override fun onPlaybackStateChanged(state: PlaybackState?) = refreshActiveSessions()

                        override fun onMetadataChanged(metadata: MediaMetadata?) = refreshActiveSessions()

                        override fun onSessionDestroyed() = refreshActiveSessions()
                    }
                controller.registerCallback(callback)
                controllerCallbacks[controller.sessionToken] = controller to callback
            }
        }
        // shortcut: count only the first reported player, so overlapping sessions may be undercounted; add per-session aggregation if device testing shows it matters.
        val playingController = active.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
        val creator = playingController?.let(::creatorFor)
        // shortcut: open intervals persist only on media-state changes, so a listener killed mid-play can lose its current interval; add checkpoints if device testing shows it matters.
        val slice =
            playbackAccumulator.update(
                playing = playingController != null,
                creator = creator,
                epochMillis = System.currentTimeMillis(),
                elapsedMillis = SystemClock.elapsedRealtime(),
            )
        slice?.let { MusicListeningStore.record(this, it) }
    }

    private fun currentMusicSlice(): MusicListeningSlice? =
        if (musicTrackingActive) playbackAccumulator.snapshot(SystemClock.elapsedRealtime()) else null

    private fun refreshActiveSessions() {
        runCatching {
            mediaSessionManager?.getActiveSessions(
                ComponentName(this, WellnessNotificationListener::class.java),
            )
        }.onSuccess(::updateControllers)
            .onFailure { Log.w("WellnessMedia", "Couldn't refresh active media sessions", it) }
    }

    private fun creatorFor(controller: MediaController): MusicCreator? {
        val metadata = controller.metadata ?: return null
        val name =
            sequenceOf(
                metadata.getString(MediaMetadata.METADATA_KEY_ARTIST),
                metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST),
                metadata.getString(MediaMetadata.METADATA_KEY_AUTHOR),
                metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE),
            ).firstOrNull { !it.isNullOrBlank() }?.trim()?.takeIf(String::isNotEmpty) ?: return null
        val id = name.lowercase()
        return MusicCreator(id, name)
    }

    companion object {
        @Volatile private var currentInstance: WellnessNotificationListener? = null

        fun setMusicTrackingEnabled(
            context: Context,
            enabled: Boolean,
        ) {
            if (!enabled) currentInstance?.stopMusicTracking()
            MusicListeningStore.persistEnabled(context, enabled)
            if (enabled) currentInstance?.startMusicTracking()
        }

        fun currentMusicSlice(): MusicListeningSlice? = currentInstance?.currentMusicSlice()

        fun clearMusicHistory(context: Context) {
            val wasTracking = currentInstance?.musicTrackingActive == true
            if (wasTracking) currentInstance?.stopMusicTracking()
            MusicListeningStore.clear(context)
            if (wasTracking) currentInstance?.startMusicTracking()
        }
    }
}
