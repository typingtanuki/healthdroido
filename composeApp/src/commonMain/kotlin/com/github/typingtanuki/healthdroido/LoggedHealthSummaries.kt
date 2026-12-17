package com.github.typingtanuki.healthdroido

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class LoggedDailyAmount(
    val date: LocalDate,
    val value: Double,
)

fun sumLoggedDailyAmounts(
    firstDate: LocalDate,
    days: Int,
    records: List<LoggedDailyAmount>,
): Map<LocalDate, Double> =
    records
        .filter {
            it.value.isFinite() &&
                it.value >= 0.0 &&
                it.date >= firstDate &&
                it.date < firstDate.plusDays(days.toLong())
        }.groupBy { it.date }
        .mapValues { (_, values) -> values.sumOf { it.value } }

internal fun loggedTimeBin(
    start: Instant,
    end: Instant,
    zone: ZoneId,
    binHours: Int = 6,
): Int? {
    if (binHours <= 0 || 24 % binHours != 0 || end < start) return null
    val effectiveEnd = if (end == start) end else end.minusNanos(1)
    val localStart = start.atZone(zone)
    val localEnd = effectiveEnd.atZone(zone)
    if (localStart.toLocalDate() != localEnd.toLocalDate()) return null
    val startBin = localStart.hour / binHours
    return startBin.takeIf { it == localEnd.hour / binHours }
}

internal data class LoggedCaffeineInterval(
    val source: String,
    val start: Instant,
    val end: Instant,
    val milligrams: Double,
)

internal data class LoggedSleepInterval(
    val source: String,
    val start: Instant,
    val end: Instant,
)

internal data class CaffeineTimingSleepComparison(
    val caffeineSource: String,
    val sleepSource: String,
    val earlierNights: Int,
    val earlierMeanSleepMinutes: Double,
    val laterNights: Int,
    val laterMeanSleepMinutes: Double,
)

internal data class CaffeineTimingSleepCoverage(
    val caffeineSource: String,
    val sleepSource: String,
    val earlierNights: Int,
    val laterNights: Int,
)

internal data class CaffeineTimingSleepSummary(
    val comparisons: List<CaffeineTimingSleepComparison>,
    val sourcePairCoverage: List<CaffeineTimingSleepCoverage>,
)

internal fun compareLoggedCaffeineTimingWithSleep(
    caffeine: List<LoggedCaffeineInterval>,
    sleep: List<LoggedSleepInterval>,
    firstSleepDate: LocalDate,
    days: Int,
    zone: ZoneId,
    minimumNightsPerGroup: Int = 5,
): List<CaffeineTimingSleepComparison> =
    summarizeLoggedCaffeineTimingWithSleep(
        caffeine,
        sleep,
        firstSleepDate,
        days,
        zone,
        minimumNightsPerGroup,
    ).comparisons

internal fun summarizeLoggedCaffeineTimingWithSleep(
    caffeine: List<LoggedCaffeineInterval>,
    sleep: List<LoggedSleepInterval>,
    firstSleepDate: LocalDate,
    days: Int,
    zone: ZoneId,
    minimumNightsPerGroup: Int = 5,
): CaffeineTimingSleepSummary {
    if (days <= 0 || minimumNightsPerGroup <= 0) return CaffeineTimingSleepSummary(emptyList(), emptyList())
    val endSleepDate = firstSleepDate.plusDays(days.toLong())
    val mainSessions =
        sleep
            .asSequence()
            .filter {
                val date = it.start.atZone(zone).toLocalDate()
                val duration = Duration.between(it.start, it.end)
                date >= firstSleepDate &&
                    date < endSleepDate &&
                    duration >= Duration.ofHours(2) &&
                    duration <= Duration.ofHours(16)
            }.distinctBy { Triple(it.source, it.start, it.end) }
            .groupBy { it.source to it.start.atZone(zone).toLocalDate() }
            .values
            .mapNotNull { sessions -> sessions.maxByOrNull { Duration.between(it.start, it.end) } }
    val earlierBySource = mutableMapOf<Pair<String, String>, MutableMap<LocalDate, Long>>()
    val laterBySource = mutableMapOf<Pair<String, String>, MutableMap<LocalDate, Long>>()
    mainSessions.forEach { session ->
        val earlierStart = session.start.minus(Duration.ofHours(8))
        val laterStart = session.start.minus(Duration.ofHours(4))
        val caffeineRecord =
            caffeine
                .asSequence()
                .filter {
                    it.source.isNotBlank() &&
                        it.milligrams.isFinite() &&
                        it.milligrams > 0.0 &&
                        it.end >= it.start &&
                        it.end > earlierStart &&
                        it.start < session.start
                }.maxByOrNull { it.end }
                ?: return@forEach
        val timing =
            when {
                caffeineRecord.start >= laterStart && caffeineRecord.end <= session.start -> 1
                caffeineRecord.start >= earlierStart && caffeineRecord.end <= laterStart -> 0
                else -> return@forEach
            }
        val key = caffeineRecord.source to session.source
        val date = session.start.atZone(zone).toLocalDate()
        val durationMinutes = Duration.between(session.start, session.end).toMinutes()
        val target = if (timing == 0) earlierBySource else laterBySource
        target.getOrPut(key) { mutableMapOf() }[date] = durationMinutes
    }
    val sourcePairCoverage =
        (earlierBySource.keys + laterBySource.keys).distinct().map { key ->
            CaffeineTimingSleepCoverage(
                key.first,
                key.second,
                earlierBySource[key].orEmpty().size,
                laterBySource[key].orEmpty().size,
            )
        }
    val comparisons =
        sourcePairCoverage.mapNotNull { coverage ->
            if (coverage.earlierNights < minimumNightsPerGroup ||
                coverage.laterNights < minimumNightsPerGroup
            ) {
                return@mapNotNull null
            }
            val key = coverage.caffeineSource to coverage.sleepSource
            CaffeineTimingSleepComparison(
                coverage.caffeineSource,
                coverage.sleepSource,
                coverage.earlierNights,
                earlierBySource.getValue(key).values.average(),
                coverage.laterNights,
                laterBySource.getValue(key).values.average(),
            )
        }
    return CaffeineTimingSleepSummary(comparisons, sourcePairCoverage)
}
