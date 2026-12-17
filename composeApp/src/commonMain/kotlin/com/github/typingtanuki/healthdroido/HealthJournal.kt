package com.github.typingtanuki.healthdroido

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class JournalMetricSummary(
    val minimum: Double,
    val average: Double,
    val maximum: Double,
)

data class JournalSparklinePoint(
    val minimum: Double,
    val average: Double,
    val maximum: Double,
)

data class JournalVitalSummary(
    val title: String,
    val unit: String,
    val source: HealthMeasurementSource,
    val summary: JournalMetricSummary,
    val sampleCount: Int,
)

fun formatJournalMetricRange(
    name: String,
    summary: JournalMetricSummary,
    unit: String,
    precision: Int = 0,
): String {
    val values =
        listOf(summary.minimum, summary.average, summary.maximum)
            .joinToString("/") { "%.${precision}f".format(it) }
    return "$name: $values${if (unit == "%") unit else " $unit"}"
}

fun isFutureJournalDate(
    date: LocalDate,
    today: LocalDate,
): Boolean = date.isAfter(today)

data class JournalLine(
    val text: String,
    val category: HealthCategory? = null,
    val widgetTitle: String? = null,
    val sparkline: List<JournalSparklinePoint?> = emptyList(),
    val medicationDose: MedicationDoseOccurrence? = null,
)

data class JournalDay(
    val date: LocalDate,
    val lines: List<JournalLine>,
    val sleepMinutes: Long? = null,
    val workoutMetrics: List<WorkoutMetricObservation> = emptyList(),
    val bodyMetrics: List<BodyMetricObservation> = emptyList(),
    val vitalMetrics: List<JournalVitalSummary> = emptyList(),
)

fun mergeCachedJournalDay(
    prior: JournalDay?,
    incoming: JournalDay,
    refreshedTitles: Set<String>,
): JournalDay {
    fun metricTitle(metric: String) =
        when (metric) {
            "Power (W)" -> "Workout power"
            "Cadence (rpm)" -> "Cycling cadence"
            "Speed (m/s)" -> "Workout speed"
            "Running cadence (steps/min)" -> "Running cadence"
            "Average heart rate (bpm)" -> "Workout heart rate"
            "Elapsed pace (min/km)" -> "Workout elapsed pace"
            else -> null
        }
    return JournalDay(
        incoming.date,
        prior?.lines.orEmpty().filterNot { it.widgetTitle in refreshedTitles } +
            incoming.lines.filter { it.widgetTitle in refreshedTitles },
        if ("Last sleep" in refreshedTitles) incoming.sleepMinutes else prior?.sleepMinutes,
        prior?.workoutMetrics.orEmpty().filterNot { metricTitle(it.metric) in refreshedTitles } +
            incoming.workoutMetrics.filter { metricTitle(it.metric) in refreshedTitles },
        prior?.bodyMetrics.orEmpty().filterNot { it.title in refreshedTitles } +
            incoming.bodyMetrics.filter { it.title in refreshedTitles },
        prior?.vitalMetrics.orEmpty().filterNot { it.title in refreshedTitles } +
            incoming.vitalMetrics.filter { it.title in refreshedTitles },
    )
}

data class MedicationDoseOccurrence(
    val medicationId: String,
    val date: LocalDate,
    val time: String,
    val status: MedicationDoseStatus,
    val recorded: Boolean,
    val scheduled: Boolean,
)

fun journalDetailWidget(
    widgets: List<Pair<HealthCategory, HealthWidget>>,
    line: JournalLine,
): Pair<HealthCategory, HealthWidget>? =
    line.widgetTitle?.let { title -> widgets.firstOrNull { it.first == line.category && it.second.title == title } }

fun journalBucketDate(
    date: LocalDate,
    time: LocalTime,
): LocalDate = if (time < LocalTime.of(6, 0)) date.minusDays(1) else date

fun journalTimeSlices(
    date: LocalDate,
    zone: ZoneId,
): List<Pair<Instant, Instant>> {
    val start = date.atStartOfDay(zone).toInstant()
    val end = date.plusDays(1).atStartOfDay(zone).toInstant()
    return buildList {
        var sliceStart = start
        while (sliceStart < end) {
            val sliceEnd = minOf(sliceStart.plusSeconds(3600), end)
            add(sliceStart to sliceEnd)
            sliceStart = sliceEnd
        }
    }
}

fun journalSparklineValues(values: List<JournalSparklinePoint?>): List<JournalSparklinePoint?>? =
    values.takeIf { it.count { value -> value != null } >= 2 }

fun journalCumulativeSparkline(values: List<Double?>): List<JournalSparklinePoint>? {
    if (values.none { it != null }) return null
    var total = 0.0
    return values.map { value ->
        total += value?.takeIf { it.isFinite() && it > 0 } ?: 0.0
        JournalSparklinePoint(total, total, total)
    }
}

fun journalWeekStart(date: LocalDate): LocalDate =
    date.with(
        java.time.temporal.TemporalAdjusters
            .previousOrSame(java.time.DayOfWeek.MONDAY),
    )

fun journalWeekDates(weekStart: LocalDate): List<LocalDate> = (0..6).map { weekStart.plusDays((6 - it).toLong()) }

private val overnightVitalTitles =
    setOf("Heart rate", "Heart-rate variability", "Oxygen saturation", "Respiratory rate")

fun journalVitalLines(
    days: List<JournalDay>,
    date: LocalDate,
): List<JournalLine> =
    days
        .firstOrNull { it.date == date }
        ?.lines
        .orEmpty()
        .filter { line ->
            line.category == HealthCategory.Vitals &&
                line.widgetTitle in overnightVitalTitles &&
                line.sparkline.count { it != null } >= 2
        }.map { it.copy(text = it.widgetTitle.orEmpty()) }

fun journalOvernightLines(
    days: List<JournalDay>,
    nightDate: LocalDate,
    zone: ZoneId,
): List<JournalLine> {
    val night = days.firstOrNull { it.date == nightDate }?.lines.orEmpty()
    val morning = days.firstOrNull { it.date == nightDate.plusDays(1) }?.lines.orEmpty()
    val nightLines = night.associateBy { it.category to it.widgetTitle }
    val morningLines = morning.associateBy { it.category to it.widgetTitle }

    fun overnightSlices(
        date: LocalDate,
        line: JournalLine?,
        evening: Boolean,
    ): List<JournalSparklinePoint?> {
        if (line == null) return emptyList()
        val sparkline = line.sparkline
        return journalTimeSlices(date, zone)
            .withIndex()
            .filter { (_, slice) ->
                val localTime = slice.first.atZone(zone).toLocalTime()
                if (evening) localTime >= LocalTime.of(18, 0) else localTime < LocalTime.of(6, 0)
            }.map { (index, _) -> sparkline.getOrNull(index) }
    }
    return (nightLines.keys + morningLines.keys).mapNotNull { key ->
        if (key.first != HealthCategory.Vitals || key.second !in overnightVitalTitles) return@mapNotNull null
        val prior = nightLines[key]
        val current = morningLines[key]
        val line = current ?: prior ?: return@mapNotNull null
        line
            .copy(
                text = line.widgetTitle.orEmpty(),
                sparkline =
                    overnightSlices(nightDate, prior, evening = true) +
                        overnightSlices(nightDate.plusDays(1), current, evening = false),
            ).takeIf { it.sparkline.count { point -> point != null } >= 2 }
    }
}

fun journalMedicationOccurrences(
    entry: MedicationEntry,
    date: LocalDate,
    today: LocalDate = LocalDate.now(),
): List<String> {
    val plan = entry.reminderPlan ?: return emptyList()
    val withinPlan = date >= LocalDate.parse(plan.startDate) && date <= LocalDate.parse(plan.endDate)
    return if (withinPlan && (date <= today || medicationReminderEligible(entry, date))) plan.times else emptyList()
}

fun journalMedicationDoseOccurrences(
    entry: MedicationEntry,
    date: LocalDate,
): List<MedicationDoseOccurrence> {
    val scheduled = journalMedicationOccurrences(entry, date).toSet()
    val logged = entry.doseEvents.filter { it.date == date.toString() }.map { it.time }
    return (scheduled + logged).distinct().sorted().map { time ->
        val inPlan =
            entry.reminderPlan?.let { plan ->
                time in plan.times && date >= LocalDate.parse(plan.startDate) && date <= LocalDate.parse(plan.endDate)
            } == true
        val savedStatus = entry.doseEvents.lastOrNull { it.date == date.toString() && it.time == time }
        MedicationDoseOccurrence(
            medicationId = entry.id,
            date = date,
            time = time,
            status = savedStatus?.status ?: MedicationDoseStatus.Unconfirmed,
            recorded = savedStatus != null,
            scheduled = inPlan,
        )
    }
}

fun summarizeJournalMeasurements(values: Iterable<Double>): JournalMetricSummary? {
    val valid = values.filter(Double::isFinite)
    if (valid.isEmpty()) return null
    return JournalMetricSummary(valid.min(), valid.average(), valid.max())
}
