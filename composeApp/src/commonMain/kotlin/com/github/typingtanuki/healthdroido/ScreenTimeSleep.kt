package com.github.typingtanuki.healthdroido

import java.time.LocalDate

private const val MINIMUM_PAIRED_DAYS = 14
private const val MINIMUM_DAYS_PER_GROUP = 5

data class ScreenTimeSleepGroup(
    val meanScreenTimeMillis: Double,
    val meanSleepHours: Double,
    val days: Int,
)

data class ScreenTimeSleepComparison(
    val screenTimeDays: Int,
    val recordedSleepNights: Int,
    val pairedDays: Int,
    val firstDate: LocalDate?,
    val lastDate: LocalDate?,
    val lowerScreenTime: ScreenTimeSleepGroup?,
    val higherScreenTime: ScreenTimeSleepGroup?,
)

fun compareScreenTimeAndSleep(
    screenTimeByDate: Map<LocalDate, Long>,
    sleepMinutesByNight: Map<LocalDate, Long>,
): ScreenTimeSleepComparison {
    val screenTime = screenTimeByDate.filterValues { it > 0L }
    val sleep = sleepMinutesByNight.filterValues { it > 0L }
    val paired =
        (screenTime.keys intersect sleep.keys).sorted().map { date ->
            Triple(date, screenTime.getValue(date), sleep.getValue(date) / 60.0)
        }
    val empty =
        ScreenTimeSleepComparison(
            screenTime.size,
            sleep.size,
            paired.size,
            paired.firstOrNull()?.first,
            paired.lastOrNull()?.first,
            null,
            null,
        )
    if (paired.size < MINIMUM_PAIRED_DAYS || paired.size * 2 < maxOf(screenTime.size, sleep.size)) return empty

    val sortedTimes = paired.map { it.second }.sorted()
    val middle = sortedTimes.size / 2
    val median =
        if (sortedTimes.size % 2 == 0) {
            sortedTimes[middle - 1] / 2.0 + sortedTimes[middle] / 2.0
        } else {
            sortedTimes[middle].toDouble()
        }
    val lower = paired.filter { it.second < median }
    val higher = paired.filter { it.second >= median }
    if (lower.size < MINIMUM_DAYS_PER_GROUP || higher.size < MINIMUM_DAYS_PER_GROUP) return empty

    fun group(days: List<Triple<LocalDate, Long, Double>>) =
        ScreenTimeSleepGroup(
            days.map { it.second.toDouble() }.average(),
            days.map { it.third }.average(),
            days.size,
        )
    return empty.copy(lowerScreenTime = group(lower), higherScreenTime = group(higher))
}
