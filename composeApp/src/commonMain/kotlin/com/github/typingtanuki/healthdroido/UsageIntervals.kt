package com.github.typingtanuki.healthdroido

data class ForegroundAppUsageEvent(
    val packageName: String,
    val activityName: String,
    val timeMillis: Long,
    val foreground: Boolean? = null,
    val screenInteractive: Boolean? = null,
    val keyguardShown: Boolean? = null,
)

data class ForegroundAppUsageWindow(
    val foregroundMillis: Long,
    val eventCount: Int,
)

fun foregroundAppUsageMillis(
    events: List<ForegroundAppUsageEvent>,
    excludedPackage: String,
    startMillis: Long,
    endMillis: Long,
): Long {
    if (startMillis >= endMillis) return 0L
    val activeActivities = mutableMapOf<String, MutableSet<String>>()
    var activePackageCount = 0
    var screenInteractive = true
    var keyguardShown = false

    fun isUsageActive() = activePackageCount > 0 && screenInteractive && !keyguardShown

    fun apply(event: ForegroundAppUsageEvent) {
        event.screenInteractive?.let { screenInteractive = it }
        event.keyguardShown?.let { keyguardShown = it }
        val foreground = event.foreground ?: return
        if (event.packageName == excludedPackage) return
        val activities = activeActivities.getOrPut(event.packageName) { mutableSetOf() }
        val wasActive = activities.isNotEmpty()
        if (foreground) activities.add(event.activityName) else activities.remove(event.activityName)
        val isActive = activities.isNotEmpty()
        if (wasActive != isActive) activePackageCount += if (isActive) 1 else -1
        if (activities.isEmpty()) activeActivities.remove(event.packageName)
    }

    val sortedEvents =
        events
            .asSequence()
            .filter { it.packageName != excludedPackage && it.timeMillis < endMillis }
            .sortedBy { it.timeMillis }
            .toList()
    sortedEvents.takeWhile { it.timeMillis < startMillis }.forEach(::apply)

    var activeSince = startMillis.takeIf { isUsageActive() }
    var totalMillis = 0L
    sortedEvents
        .asSequence()
        .filter { it.timeMillis >= startMillis }
        .forEach { event ->
            val wasActive = isUsageActive()
            apply(event)
            val isActive = isUsageActive()
            if (!wasActive && isActive) {
                activeSince = event.timeMillis
            } else if (wasActive && !isActive) {
                totalMillis += (event.timeMillis - (activeSince ?: event.timeMillis)).coerceAtLeast(0L)
                activeSince = null
            }
        }
    if (isUsageActive()) {
        totalMillis += endMillis - (activeSince ?: startMillis)
    }
    return totalMillis.coerceIn(0L, endMillis - startMillis)
}

fun foregroundAppUsageWindow(
    events: List<ForegroundAppUsageEvent>,
    excludedPackage: String,
    startMillis: Long,
    endMillis: Long,
): ForegroundAppUsageWindow? {
    if (startMillis >= endMillis) return null
    val transitionCount =
        events.count {
            it.packageName != excludedPackage &&
                it.foreground != null &&
                it.timeMillis >= startMillis &&
                it.timeMillis < endMillis
        }
    if (transitionCount == 0) return null
    return ForegroundAppUsageWindow(
        foregroundAppUsageMillis(events, excludedPackage, startMillis, endMillis),
        transitionCount,
    )
}
