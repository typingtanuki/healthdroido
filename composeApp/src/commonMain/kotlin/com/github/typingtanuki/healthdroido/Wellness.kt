package com.github.typingtanuki.healthdroido

import java.time.Duration
import java.time.Instant

data class HealthSourceReading(
    val sourceId: String,
    val sourceLabel: String,
    val measuredAt: Instant,
    val value: String,
    val conversionNote: String? = null,
    val timestampLabel: String? = null,
)

data class AppUsageSummary(val packageName: String, val timeMillis: Long)
data class AppCountSummary(val packageName: String, val count: Int)

fun isNewNotificationKey(activeKeys: MutableSet<String>, key: String): Boolean = activeKeys.add(key)

fun shouldCountNotification(
    isAmbient: Boolean,
    isOngoing: Boolean,
    importance: Int,
    minimumImportance: Int,
    alreadyActive: Boolean,
): Boolean = !isAmbient && !isOngoing && importance >= minimumImportance && !alreadyActive

fun nearbyHealthSourceReadings(primary: HealthSourceReading, candidates: List<HealthSourceReading>): List<HealthSourceReading> {
    val matching = candidates.filter {
        it.sourceId != primary.sourceId && Duration.between(primary.measuredAt, it.measuredAt).abs() <= Duration.ofMinutes(5)
    }
    return if (matching.isEmpty()) emptyList() else (listOf(primary) + matching).sortedBy { it.measuredAt }
}

fun wellnessBarFraction(value: Long, total: Long): Float =
    if (total <= 0L) 0f else (value.toDouble() / total).toFloat().coerceIn(0f, 1f)

fun healthSourceLabel(packageName: String, installedLabel: String?): String = when {
    packageName.isBlank() -> "Unknown source"
    packageName in setOf("com.android.healthconnect", "com.google.android.apps.healthdata") -> "Health Connect"
    !installedLabel.isNullOrBlank() && installedLabel != packageName -> installedLabel
    packageName.contains("garmin", ignoreCase = true) -> "Garmin Connect"
    else -> packageName
}

fun aggregateAppCounts(counts: List<AppCountSummary>): List<AppCountSummary> =
    counts.groupBy { it.packageName }
        .map { (packageName, entries) -> AppCountSummary(packageName, entries.sumOf { it.count }) }
        .filter { it.count > 0 }
        .sortedByDescending { it.count }

fun aggregateAppUsage(usages: List<AppUsageSummary>): List<AppUsageSummary> =
    usages.groupBy { it.packageName }
        .map { (packageName, entries) -> AppUsageSummary(packageName, entries.sumOf { it.timeMillis }) }
        .filter { it.timeMillis > 0L }
        .sortedByDescending { it.timeMillis }

fun formatUsageDuration(timeMillis: Long): String {
    val duration = timeMillis.coerceAtLeast(0L)
    val minutes = duration / 60_000
    if (minutes == 0L && duration > 0L) return "<1 min"
    return if (minutes < 60) "$minutes min" else "${minutes / 60}h ${minutes % 60}m"
}

