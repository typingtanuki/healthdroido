package com.github.typingtanuki.healthdroido

data class AppUsageSummary(val packageName: String, val timeMillis: Long)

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

