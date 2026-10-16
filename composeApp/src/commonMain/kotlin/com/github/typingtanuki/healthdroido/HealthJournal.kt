package com.github.typingtanuki.healthdroido

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

enum class JournalPeriod(val title: String) {
    Morning("Morning"),
    Midday("Mid-day"),
    Afternoon("Afternoon"),
    Night("Night"),
}

data class JournalMetricSummary(val minimum: Double, val average: Double, val maximum: Double)

fun formatJournalMetricRange(name: String, summary: JournalMetricSummary, unit: String, precision: Int = 0): String {
    val values = listOf(summary.minimum, summary.average, summary.maximum)
        .joinToString("/") { "%.${precision}f".format(it) }
    return "$name: $values${if (unit == "%") unit else " $unit"}"
}

fun isFutureJournalDate(date: LocalDate, today: LocalDate): Boolean = date.isAfter(today)
data class JournalLine(val text: String, val category: HealthCategory? = null, val widgetTitle: String? = null)
data class JournalChunk(val period: JournalPeriod, val lines: List<JournalLine>)
data class JournalDay(val date: LocalDate, val chunks: List<JournalChunk>)

fun journalDetailWidget(widgets: List<Pair<HealthCategory, HealthWidget>>, line: JournalLine): Pair<HealthCategory, HealthWidget>? =
    line.widgetTitle?.let { title -> widgets.firstOrNull { it.first == line.category && it.second.title == title } }

fun journalPeriod(time: LocalTime): JournalPeriod = when {
    time < LocalTime.of(6, 0) || time >= LocalTime.of(20, 0) -> JournalPeriod.Night
    time < LocalTime.NOON -> JournalPeriod.Morning
    time < LocalTime.of(15, 0) -> JournalPeriod.Midday
    else -> JournalPeriod.Afternoon
}

fun journalPeriodIntervals(date: LocalDate, period: JournalPeriod, zone: ZoneId): List<Pair<Instant, Instant>> {
    fun start(hour: Int) = date.atTime(hour, 0).atZone(zone).toInstant()
    return when (period) {
        JournalPeriod.Morning -> listOf(start(6) to start(12))
        JournalPeriod.Midday -> listOf(start(12) to start(15))
        JournalPeriod.Afternoon -> listOf(start(15) to start(20))
        JournalPeriod.Night -> listOf(
            date.atStartOfDay(zone).toInstant() to start(6),
            start(20) to date.plusDays(1).atStartOfDay(zone).toInstant(),
        )
    }
}

fun journalSleepMinutes(
    sessions: List<Pair<Instant, Instant>>,
    date: LocalDate,
    period: JournalPeriod,
    zone: ZoneId,
): Long {
    val intervals = journalPeriodIntervals(date, period, zone)
    val overlaps = sessions.flatMap { (sessionStart, sessionEnd) ->
        intervals.mapNotNull { (start, end) ->
            val clippedStart = maxOf(start, sessionStart)
            val clippedEnd = minOf(end, sessionEnd)
            (clippedStart to clippedEnd).takeIf { clippedStart < clippedEnd }
        }
    }
    return sumNonOverlappingDurations(overlaps).toMinutes()
}

fun journalWeekStart(date: LocalDate): LocalDate =
    date.with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))

fun journalWeekDates(weekStart: LocalDate): List<LocalDate> =
    (0..6).map { weekStart.plusDays((6 - it).toLong()) }

fun journalMedicationOccurrences(entry: MedicationEntry, date: LocalDate): List<String> =
    if (medicationReminderEligible(entry, date)) entry.reminderPlan?.times.orEmpty() else emptyList()

fun summarizeJournalMeasurements(values: Iterable<Double>): JournalMetricSummary? {
    val valid = values.filter(Double::isFinite)
    if (valid.isEmpty()) return null
    return JournalMetricSummary(valid.min(), valid.average(), valid.max())
}
