package com.github.typingtanuki.healthdroido

data class ForegroundAppUsageEvent(
    val packageName: String,
    val activityName: String,
    val timeMillis: Long,
    val foreground: Boolean,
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

    fun apply(event: ForegroundAppUsageEvent) {
        if (event.packageName == excludedPackage) return
        val activities = activeActivities.getOrPut(event.packageName) { mutableSetOf() }
        val wasActive = activities.isNotEmpty()
        if (event.foreground) activities.add(event.activityName) else activities.remove(event.activityName)
        val isActive = activities.isNotEmpty()
        if (wasActive != isActive) activePackageCount += if (isActive) 1 else -1
        if (activities.isEmpty()) activeActivities.remove(event.packageName)
    }

    val sortedEvents = events.asSequence()
        .filter { it.packageName != excludedPackage && it.timeMillis < endMillis }
        .sortedBy { it.timeMillis }
        .toList()
    sortedEvents.takeWhile { it.timeMillis < startMillis }.forEach(::apply)

    var activeSince = startMillis.takeIf { activePackageCount > 0 }
    var totalMillis = 0L
    sortedEvents.asSequence()
        .filter { it.timeMillis >= startMillis }
        .forEach { event ->
            val wasActive = activePackageCount > 0
            apply(event)
            val isActive = activePackageCount > 0
            if (!wasActive && isActive) {
                activeSince = event.timeMillis
            } else if (wasActive && !isActive) {
                totalMillis += (event.timeMillis - (activeSince ?: event.timeMillis)).coerceAtLeast(0L)
                activeSince = null
            }
        }
    if (activePackageCount > 0) {
        totalMillis += endMillis - (activeSince ?: startMillis)
    }
    return totalMillis.coerceIn(0L, endMillis - startMillis)
}
