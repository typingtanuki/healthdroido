package com.github.typingtanuki.healthdroido

data class AppUsageSummary(val packageName: String, val timeMillis: Long)
data class AppCountSummary(val packageName: String, val count: Int)

fun shouldCountNotification(isAmbient: Boolean): Boolean = !isAmbient

fun wellnessBarFraction(value: Long, total: Long): Float =
    if (total <= 0L) 0f else (value.toDouble() / total).toFloat().coerceIn(0f, 1f)

fun healthSourceLabel(packageName: String, installedLabel: String?): String = when {
    packageName in setOf("com.android.healthconnect", "com.google.android.apps.healthdata") -> "Health Connect"
    !installedLabel.isNullOrBlank() && installedLabel != packageName -> installedLabel
    packageName.contains("garmin", ignoreCase = true) -> "Garmin Connect"
    else -> packageName.substringAfterLast('.')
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

