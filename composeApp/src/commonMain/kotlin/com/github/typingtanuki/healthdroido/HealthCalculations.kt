package com.github.typingtanuki.healthdroido

import java.time.Duration
import java.time.Instant
import java.time.LocalDate

data class HealthyWeightRange(val minimumKg: Double, val maximumKg: Double)

fun calculateBmi(weightKg: Double, heightMeters: Double): Double? {
    if (!weightKg.isFinite() || !heightMeters.isFinite() || weightKg <= 0.0 || heightMeters <= 0.0) return null
    val bmi = weightKg / (heightMeters * heightMeters)
    return bmi.takeIf { it.isFinite() && it > 0.0 }
}

fun calculateHealthyWeightRange(heightMeters: Double): HealthyWeightRange? {
    if (!heightMeters.isFinite() || heightMeters <= 0.0) return null
    val heightSquared = heightMeters * heightMeters
    if (!heightSquared.isFinite() || heightSquared <= 0.0) return null
    val minimumKg = 18.5 * heightSquared
    val maximumKg = 24.9 * heightSquared
    if (!minimumKg.isFinite() || !maximumKg.isFinite()) return null
    return HealthyWeightRange(minimumKg, maximumKg)
}

fun adultBmiReferenceLabel(bmi: Double): String = when {
    !bmi.isFinite() || bmi <= 0.0 -> "Unavailable"
    bmi < 18.5 -> "Below adult reference"
    bmi < 25.0 -> "Within adult reference"
    bmi < 30.0 -> "Above adult reference"
    else -> "Obesity range"
}

fun calculatePulsePressure(systolicMmHg: Double, diastolicMmHg: Double): Double = systolicMmHg - diastolicMmHg

fun dailyRangeBars(firstDay: LocalDate, days: Int, valuesByDay: Map<LocalDate, List<Float>>): List<HistoryBar> =
    (0 until days.coerceAtLeast(0)).map { offset ->
        val values = valuesByDay[firstDay.plusDays(offset.toLong())].orEmpty().filter(Float::isFinite)
        if (values.isEmpty()) HistoryBar(0f, 0f, hasValue = false)
        else HistoryBar(values.min(), values.max(), average = values.average().toFloat())
    }

fun activityIntensityHistory(firstDay: LocalDate, days: Int, valuesByDay: Map<LocalDate, Long>): List<HistoryBar> =
    (0 until days.coerceAtLeast(0)).map { offset ->
        valuesByDay[firstDay.plusDays(offset.toLong())]?.let { HistoryBar(0f, it.toFloat()) }
            ?: HistoryBar(0f, 0f, hasValue = false)
    }

fun sleepTimingVariability(sessions: List<SleepTimingSession>, firstDay: LocalDate, days: Int): SleepTimingVariability {
    val endDay = firstDay.plusDays(days.toLong())
    val nights = sessions.filter {
        val night = journalBucketDate(it.start.toLocalDate(), it.start.toLocalTime())
        it.end.isAfter(it.start) && !night.isBefore(firstDay) && night.isBefore(endDay)
    }.groupBy { journalBucketDate(it.start.toLocalDate(), it.start.toLocalTime()) }
        .map { (_, night) -> night.minOf { it.start }.toLocalTime() to night.maxOf { it.end }.toLocalTime() }
    if (nights.size < 3) return SleepTimingVariability(nights.size, null, null)

    fun mad(values: List<java.time.LocalTime>, noonAnchored: Boolean): Double {
        val minutes = values.map { time ->
            val minuteOfDay = time.hour * 60 + time.minute
            if (noonAnchored) ((minuteOfDay - 720 + 1440) % 1440).toDouble() else minuteOfDay.toDouble()
        }
        val median = minutes.sorted().let { sorted ->
            if (sorted.size % 2 == 0) (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
            else sorted[sorted.size / 2]
        }
        val deviations = minutes.map { kotlin.math.abs(it - median) }.sorted()
        return deviations.let { sorted ->
            if (sorted.size % 2 == 0) (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
            else sorted[sorted.size / 2]
        }
    }
    return SleepTimingVariability(nights.size, mad(nights.map { it.first }, true), mad(nights.map { it.second }, false))
}

fun activitySleepContext(
    firstNight: LocalDate,
    nights: Int,
    sleepSessions: List<Pair<Instant, Instant>>,
    workoutSessions: List<Pair<Instant, Instant>>,
    zone: java.time.ZoneId,
): List<ActivitySleepDay> {
    val sleepByDate = sleepSessions.groupBy {
        val start = it.first.atZone(zone)
        journalBucketDate(start.toLocalDate(), start.toLocalTime())
    }
    val workoutsByDate = workoutSessions.groupBy { it.first.atZone(zone).toLocalDate() }
    fun minutes(intervals: List<Pair<Instant, Instant>>?): Long? = intervals?.let { values ->
        sumNonOverlappingDurations(values.distinct()).toMinutes()
    }
    return (0 until nights.coerceAtLeast(0)).map { offset ->
        val sleepDate = firstNight.plusDays(offset.toLong())
        ActivitySleepDay(sleepDate, minutes(sleepByDate[sleepDate]), minutes(workoutsByDate[sleepDate.minusDays(1)]))
    }
}

fun summarizeWeeklyWorkouts(
    sessions: List<Pair<Instant, Instant>>,
    weekStart: Instant,
    weekEnd: Instant,
    zone: java.time.ZoneId,
): WeeklyWorkoutSummary {
    val intervals = sessions.filter { (start, end) -> !start.isBefore(weekStart) && start.isBefore(weekEnd) && end.isAfter(start) }
        .distinct()
        .map { (start, end) -> start to minOf(end, weekEnd) }
    return WeeklyWorkoutSummary(
        sessionCount = intervals.size,
        activeDays = intervals.map { it.first.atZone(zone).toLocalDate() }.distinct().size,
        durationMinutes = sumNonOverlappingDurations(intervals).toMinutes(),
    )
}

fun weeklyActivityDays(
    firstDay: LocalDate,
    stepsByDay: Map<LocalDate, Long>,
    intensityByDay: Map<LocalDate, Long>,
): List<WeeklyActivityDay> = (0 until 7).map { offset ->
    val day = firstDay.plusDays(offset.toLong())
    WeeklyActivityDay(day, stepsByDay[day], intensityByDay[day])
}

enum class BaselineUnavailableReason { PermissionDenied, CurrentMissing, InsufficientBaseline, MissingSleepWindow }

data class PersonalBaselineComparison(val current: Double, val median: Double, val baselineDays: Int)
data class PersonalBaselineResult(
    val comparison: PersonalBaselineComparison?,
    val baselineDays: Int,
    val unavailableReason: BaselineUnavailableReason?,
)
data class WeeklyActivityDay(val date: LocalDate, val steps: Long?, val intensityMinutes: Long?)
data class SleepTimingSession(val start: java.time.LocalDateTime, val end: java.time.LocalDateTime)
data class SleepTimingVariability(val recordedNights: Int, val bedtimeMadMinutes: Double?, val wakeMadMinutes: Double?)
data class WeeklyWorkoutSummary(val sessionCount: Int, val activeDays: Int, val durationMinutes: Long)
data class ActivitySleepDay(val sleepDate: LocalDate, val sleepMinutes: Long?, val priorWorkoutMinutes: Long?)

data class SleepWindowMean(val averageHours: Double, val recordedNights: Int)

fun sleepNeedsReview(recent: SleepWindowMean?, previous: SleepWindowMean?): Boolean =
    recent != null && previous != null && recent.recordedNights >= 5 && previous.recordedNights >= 5 &&
        recent.averageHours <= previous.averageHours - 2.0

fun hrvNeedsReview(currentMean: Double?, baselineMedian: Double?, baselineDays: Int, currentReadings: Int): Boolean =
    currentMean != null && baselineMedian != null && currentMean.isFinite() && baselineMedian.isFinite() &&
        currentMean > 0.0 && baselineMedian > 0.0 && baselineDays >= 14 && currentReadings >= 3 &&
        (currentMean <= baselineMedian * 0.5 || currentMean >= baselineMedian * 1.5)

data class SleepBaselineResult(
    val recent: SleepWindowMean?,
    val previous: SleepWindowMean?,
    val unavailableReason: BaselineUnavailableReason?,
)

fun meanPositiveMeasurements(values: Iterable<Double>): Double? {
    val valid = values.filter { it.isFinite() && it > 0.0 }
    return valid.takeIf { it.isNotEmpty() }?.average()?.takeIf { it.isFinite() && it > 0.0 }
}

fun compareWithPersonalBaseline(
    hasPermission: Boolean,
    currentValue: Double?,
    baselineByDay: Map<LocalDate, Double>,
): PersonalBaselineResult {
    if (!hasPermission) return PersonalBaselineResult(null, 0, BaselineUnavailableReason.PermissionDenied)
    val baseline = baselineByDay.values.filter { it.isFinite() && it > 0.0 }.sorted()
    val current = currentValue?.takeIf { it.isFinite() && it > 0.0 }
        ?: return PersonalBaselineResult(null, baseline.size, BaselineUnavailableReason.CurrentMissing)
    if (baseline.size < 7) {
        return PersonalBaselineResult(null, baseline.size, BaselineUnavailableReason.InsufficientBaseline)
    }
    val middle = baseline.size / 2
    val median = if (baseline.size % 2 == 0) baseline[middle - 1] / 2 + baseline[middle] / 2 else baseline[middle]
    return PersonalBaselineResult(PersonalBaselineComparison(current, median, baseline.size), baseline.size, null)
}

fun sumNonOverlappingDurations(intervals: List<Pair<Instant, Instant>>): Duration {
    var current: Pair<Instant, Instant>? = null
    var total = Duration.ZERO
    intervals.filter { it.second.isAfter(it.first) }.sortedBy { it.first }.forEach { next ->
        val active = current
        if (active == null) {
            current = next
        } else if (!next.first.isAfter(active.second)) {
            current = active.first to maxOf(active.second, next.second)
        } else {
            total = total.plus(Duration.between(active.first, active.second))
            current = next
        }
    }
    return current?.let { total.plus(Duration.between(it.first, it.second)) } ?: total
}

fun averageRecordedSleepNights(hoursByNight: List<Double?>): SleepWindowMean? {
    val nights = hoursByNight.filterNotNull().filter { it.isFinite() && it > 0.0 }
    if (nights.isEmpty()) return null
    return SleepWindowMean(nights.average(), nights.size)
}

fun compareSleepWindows(
    hasPermission: Boolean,
    recentNights: List<Double?>,
    previousNights: List<Double?>,
): SleepBaselineResult {
    if (!hasPermission) return SleepBaselineResult(null, null, BaselineUnavailableReason.PermissionDenied)
    val recent = averageRecordedSleepNights(recentNights)
    val previous = averageRecordedSleepNights(previousNights)
    return if (recent == null || previous == null) {
        SleepBaselineResult(recent, previous, BaselineUnavailableReason.MissingSleepWindow)
    } else {
        SleepBaselineResult(recent, previous, null)
    }
}

fun summarizeHistorySources(sources: List<String?>): String? {
    val known = sources.filterNotNull().map(String::trim).filter(String::isNotEmpty).distinct().sorted()
    return when (known.size) {
        0 -> null
        1 -> known.single()
        else -> "Mixed sources: ${known.joinToString()}"
    }
}

data class WorkoutSessionWindow(val start: Instant, val end: Instant, val source: String)
data class TimedWorkoutMetric(val start: Instant, val end: Instant, val source: String, val value: Double)

fun sumUnambiguousSessionMetric(
    session: WorkoutSessionWindow,
    sessions: List<WorkoutSessionWindow>,
    records: List<TimedWorkoutMetric>,
): Double? {
    val candidates = records.filter { record ->
        record.source == session.source && !record.start.isBefore(session.start) && !record.end.isAfter(session.end) &&
            sessions.count { other ->
                other.source == record.source && !record.start.isBefore(other.start) && !record.end.isAfter(other.end)
            } == 1
    }.distinctBy { it.start to it.end }
    val nonOverlapping = candidates.filterIndexed { index, record ->
        candidates.indices.none { otherIndex ->
            otherIndex != index && record.start < candidates[otherIndex].end &&
                candidates[otherIndex].start < record.end
        }
    }
    return nonOverlapping.takeIf { it.isNotEmpty() }?.sumOf { it.value }
}

data class SleepStageInterval(val stage: String, val start: Instant, val end: Instant)
data class SleepStageTotal(val stage: String, val duration: Duration)

fun summarizeSleepStages(
    sessionStart: Instant,
    sessionEnd: Instant,
    intervals: List<SleepStageInterval>,
): List<SleepStageTotal> {
    if (!sessionEnd.isAfter(sessionStart)) return emptyList()
    var cursor = sessionStart
    val totals = linkedMapOf<String, Duration>()
    intervals.sortedWith(compareBy<SleepStageInterval> { it.start }.thenBy { it.end }.thenBy { it.stage }).forEach { interval ->
        val start = maxOf(sessionStart, cursor, interval.start)
        val end = minOf(sessionEnd, interval.end)
        if (end.isAfter(start)) {
            val duration = Duration.between(start, end)
            totals[interval.stage] = totals[interval.stage]?.plus(duration) ?: duration
            cursor = end
        }
    }
    return totals.map { (stage, duration) -> SleepStageTotal(stage, duration) }
}
