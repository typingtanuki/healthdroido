package com.github.typingtanuki.healthdroido

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.math.roundToInt

data class HealthyWeightRange(
    val minimumKg: Double,
    val maximumKg: Double,
)

fun calculateBmi(
    weightKg: Double,
    heightMeters: Double,
): Double? {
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

fun adultBmiReferenceLabel(bmi: Double): String =
    when {
        !bmi.isFinite() || bmi <= 0.0 -> "Unavailable"
        bmi < 18.5 -> "Below adult reference"
        bmi < 25.0 -> "Within adult reference"
        else -> "Above adult reference"
    }

fun calculatePulsePressure(
    systolicMmHg: Double,
    diastolicMmHg: Double,
): Double = systolicMmHg - diastolicMmHg

fun dailyRangeBars(
    firstDay: LocalDate,
    days: Int,
    valuesByDay: Map<LocalDate, List<Float>>,
): List<HistoryBar> =
    (0 until days.coerceAtLeast(0)).map { offset ->
        val values = valuesByDay[firstDay.plusDays(offset.toLong())].orEmpty().filter(Float::isFinite)
        if (values.isEmpty()) {
            HistoryBar(0f, 0f, hasValue = false)
        } else {
            HistoryBar(values.min(), values.max(), average = values.average().toFloat())
        }
    }

fun activityIntensityHistory(
    firstDay: LocalDate,
    days: Int,
    valuesByDay: Map<LocalDate, Long>,
): List<HistoryBar> =
    (0 until days.coerceAtLeast(0)).map { offset ->
        valuesByDay[firstDay.plusDays(offset.toLong())]?.let { HistoryBar(0f, it.toFloat()) }
            ?: HistoryBar(0f, 0f, hasValue = false)
    }

fun sleepTimingVariability(
    sessions: List<SleepTimingSession>,
    firstDay: LocalDate,
    days: Int,
): SleepTimingVariability {
    val endDay = firstDay.plusDays(days.toLong())
    val nights =
        sessions
            .filter {
                val night = journalBucketDate(it.start.toLocalDate(), it.start.toLocalTime())
                it.durationMinutes >= 120 && !night.isBefore(firstDay) && night.isBefore(endDay)
            }.groupBy { journalBucketDate(it.start.toLocalDate(), it.start.toLocalTime()) }
            .map { (_, night) -> night.minOf { it.start }.toLocalTime() to night.maxOf { it.end }.toLocalTime() }
    if (nights.size < 3) return SleepTimingVariability(nights.size, null, null)

    fun anchoredMinute(time: java.time.LocalTime) = (time.hour * 60 + time.minute - 720 + 1440) % 1440

    fun median(values: List<Double>): Double {
        val sorted = values.sorted()
        return if (sorted.size % 2 == 0) {
            (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        } else {
            sorted[sorted.size / 2]
        }
    }

    fun clockTime(minutes: Double): java.time.LocalTime {
        val minuteOfDay = (minutes.roundToInt() + 720 + 1440) % 1440
        return java.time.LocalTime.of(minuteOfDay / 60, minuteOfDay % 60)
    }

    fun mad(
        values: List<Double>,
        center: Double,
    ): Double = median(values.map { kotlin.math.abs(it - center) })

    val bedtimes = nights.map { anchoredMinute(it.first).toDouble() }
    val wakeTimes = nights.map { anchoredMinute(it.second).toDouble() }
    val bedtimeMedian = median(bedtimes)
    val wakeMedian = median(wakeTimes)
    return SleepTimingVariability(
        nights.size,
        mad(bedtimes, bedtimeMedian),
        mad(wakeTimes, wakeMedian),
        clockTime(bedtimeMedian),
        clockTime(wakeMedian),
    )
}

fun activitySleepContext(
    firstNight: LocalDate,
    nights: Int,
    sleepSessions: List<Pair<Instant, Instant>>,
    workoutSessions: List<Pair<Instant, Instant>>,
    zone: java.time.ZoneId,
): List<ActivitySleepDay> {
    val sleepByDate =
        sleepSessions.groupBy {
            val start = it.first.atZone(zone)
            journalBucketDate(start.toLocalDate(), start.toLocalTime())
        }
    val workoutsByDate = workoutSessions.groupBy { it.first.atZone(zone).toLocalDate() }

    fun minutes(intervals: List<Pair<Instant, Instant>>?): Long? =
        intervals?.let { values ->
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
    val intervals =
        sessions
            .filter { (start, end) ->
                !start.isBefore(weekStart) &&
                    start.isBefore(weekEnd) &&
                    end.isAfter(start)
            }.distinct()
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
): List<WeeklyActivityDay> =
    (0 until 7).map { offset ->
        val day = firstDay.plusDays(offset.toLong())
        WeeklyActivityDay(day, stepsByDay[day], intensityByDay[day])
    }

internal data class ActivityIntensityDay(
    val date: LocalDate,
    val moderateMinutes: Double?,
    val vigorousMinutes: Double?,
)

internal data class ActivityIntensityWeekSummary(
    val moderateMinutes: Double?,
    val moderateDays: Int,
    val vigorousMinutes: Double?,
    val vigorousDays: Int,
)

internal data class ActivityIntensityWeekdayCoverage(
    val dayOfWeek: DayOfWeek,
    val moderateDays: Int,
    val vigorousDays: Int,
    val expectedDays: Int,
)

internal fun summarizeActivityIntensityWeek(
    days: List<ActivityIntensityDay>,
    firstDay: LocalDate,
): ActivityIntensityWeekSummary {
    val week = (0L..6L).mapNotNull { offset -> days.firstOrNull { it.date == firstDay.plusDays(offset) } }
    val moderate = week.mapNotNull { it.moderateMinutes?.takeIf { value -> value.isFinite() && value >= 0.0 } }
    val vigorous = week.mapNotNull { it.vigorousMinutes?.takeIf { value -> value.isFinite() && value >= 0.0 } }
    return ActivityIntensityWeekSummary(
        moderate.sum().takeIf { moderate.isNotEmpty() },
        moderate.size,
        vigorous.sum().takeIf { vigorous.isNotEmpty() },
        vigorous.size,
    )
}

internal fun activityIntensityWeekdayCoverage(
    days: List<ActivityIntensityDay>,
): List<ActivityIntensityWeekdayCoverage> {
    val uniqueDays = days.distinctBy { it.date }
    return DayOfWeek.entries.map { weekday ->
        val matching = uniqueDays.filter { it.date.dayOfWeek == weekday }
        ActivityIntensityWeekdayCoverage(
            weekday,
            matching.count { it.moderateMinutes?.let { value -> value.isFinite() && value >= 0.0 } == true },
            matching.count { it.vigorousMinutes?.let { value -> value.isFinite() && value >= 0.0 } == true },
            matching.size,
        )
    }
}

internal const val WHO_ADULT_AEROBIC_MINIMUM_EQUIVALENT_MINUTES = 150.0
internal const val WHO_ADULT_AEROBIC_ADDITIONAL_BENEFIT_EQUIVALENT_MINUTES = 300.0

internal data class WhoAdultAerobicProgress(
    val equivalentMinutes: Double,
    val pairedDays: Int,
    val minimumMet: Boolean?,
)

internal fun whoAdultAerobicProgress(
    days: List<ActivityIntensityDay>,
    firstDay: LocalDate,
): WhoAdultAerobicProgress {
    val daysByDate = days.distinctBy { it.date }.associateBy { it.date }
    val pairedMinutes =
        (0L..6L).mapNotNull { offset ->
            val day = daysByDate[firstDay.plusDays(offset)] ?: return@mapNotNull null
            val moderate = day.moderateMinutes?.takeIf { it.isFinite() && it >= 0.0 } ?: return@mapNotNull null
            val vigorous = day.vigorousMinutes?.takeIf { it.isFinite() && it >= 0.0 } ?: return@mapNotNull null
            moderate + 2.0 * vigorous
        }
    return WhoAdultAerobicProgress(
        equivalentMinutes = pairedMinutes.sum(),
        pairedDays = pairedMinutes.size,
        minimumMet =
            if (pairedMinutes.size == 7) {
                pairedMinutes.sum() >= WHO_ADULT_AEROBIC_MINIMUM_EQUIVALENT_MINUTES
            } else {
                null
            },
    )
}

enum class BaselineUnavailableReason { PermissionDenied, CurrentMissing, InsufficientBaseline, MissingSleepWindow }

data class PersonalBaselineComparison(
    val current: Double,
    val median: Double,
    val baselineDays: Int,
)

data class PersonalBaselineResult(
    val comparison: PersonalBaselineComparison?,
    val baselineDays: Int,
    val unavailableReason: BaselineUnavailableReason?,
)

data class WeeklyActivityDay(
    val date: LocalDate,
    val steps: Long?,
    val intensityMinutes: Long?,
)

data class SleepTimingSession(
    val start: java.time.LocalDateTime,
    val end: java.time.LocalDateTime,
    val durationMinutes: Long = Duration.between(start, end).toMinutes(),
)

data class SleepTimingVariability(
    val recordedNights: Int,
    val bedtimeMadMinutes: Double?,
    val wakeMadMinutes: Double?,
    val typicalBedtime: java.time.LocalTime? = null,
    val typicalWakeTime: java.time.LocalTime? = null,
)

data class WeeklyWorkoutSummary(
    val sessionCount: Int,
    val activeDays: Int,
    val durationMinutes: Long,
)

data class ActivitySleepDay(
    val sleepDate: LocalDate,
    val sleepMinutes: Long?,
    val priorWorkoutMinutes: Long?,
)

data class SleepWindowMean(
    val averageHours: Double,
    val recordedNights: Int,
)

fun sleepNeedsReview(
    recent: SleepWindowMean?,
    previous: SleepWindowMean?,
): Boolean =
    recent != null &&
        previous != null &&
        recent.recordedNights >= 5 &&
        previous.recordedNights >= 5 &&
        recent.averageHours <= previous.averageHours - 2.0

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
    val current =
        currentValue?.takeIf { it.isFinite() && it > 0.0 }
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
    val known =
        sources
            .filterNotNull()
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinct()
            .sorted()
    return when (known.size) {
        0 -> null
        1 -> known.single()
        else -> "Mixed sources: ${known.joinToString()}"
    }
}

data class WorkoutSessionWindow(
    val start: Instant,
    val end: Instant,
    val source: String,
)

data class TimedWorkoutMetric(
    val start: Instant,
    val end: Instant,
    val source: String,
    val value: Double,
)

fun sumUnambiguousSessionMetric(
    session: WorkoutSessionWindow,
    sessions: List<WorkoutSessionWindow>,
    records: List<TimedWorkoutMetric>,
): Double? {
    val candidates =
        records
            .filter { record ->
                record.source == session.source &&
                    !record.start.isBefore(session.start) &&
                    !record.end.isAfter(session.end) &&
                    sessions.count { other ->
                        other.source == record.source &&
                            !record.start.isBefore(other.start) &&
                            !record.end.isAfter(other.end)
                    } == 1
            }.distinctBy { it.start to it.end }
    val nonOverlapping =
        candidates.filterIndexed { index, record ->
            candidates.indices.none { otherIndex ->
                otherIndex != index &&
                    record.start < candidates[otherIndex].end &&
                    candidates[otherIndex].start < record.end
            }
        }
    return nonOverlapping.takeIf { it.isNotEmpty() }?.sumOf { it.value }
}

data class SleepStageInterval(
    val stage: String,
    val start: Instant,
    val end: Instant,
)

data class SleepStageTotal(
    val stage: String,
    val duration: Duration,
)

data class SleepStageSummary(
    val totals: List<SleepStageTotal>,
    val sessionDuration: Duration,
    val coveredDuration: Duration,
) {
    val coverageFraction: Double
        get() =
            if (sessionDuration.isZero || sessionDuration.isNegative) {
                0.0
            } else {
                (coveredDuration.seconds.toDouble() / sessionDuration.seconds).coerceIn(0.0, 1.0)
            }

    fun recordedAwakeDuration(minimumCoverageFraction: Double = 0.8): Duration? {
        if (minimumCoverageFraction !in 0.0..1.0 || coverageFraction < minimumCoverageFraction) return null
        return totals.firstOrNull { it.stage == "Awake" }?.duration
    }
}

fun summarizeSleepStagesWithCoverage(
    sessionStart: Instant,
    sessionEnd: Instant,
    intervals: List<SleepStageInterval>,
): SleepStageSummary {
    if (!sessionEnd.isAfter(sessionStart)) return SleepStageSummary(emptyList(), Duration.ZERO, Duration.ZERO)
    val sessionDuration = Duration.between(sessionStart, sessionEnd)
    var cursor = sessionStart
    val totals = linkedMapOf<String, Duration>()
    intervals
        .sortedWith(compareBy<SleepStageInterval> { it.start }.thenBy { it.end }.thenBy { it.stage })
        .forEach { interval ->
            val start = maxOf(sessionStart, cursor, interval.start)
            val end = minOf(sessionEnd, interval.end)
            if (end.isAfter(start)) {
                val duration = Duration.between(start, end)
                totals[interval.stage] = totals[interval.stage]?.plus(duration) ?: duration
                cursor = end
            }
        }
    val stageTotals = totals.map { (stage, duration) -> SleepStageTotal(stage, duration) }
    return SleepStageSummary(
        stageTotals,
        sessionDuration,
        stageTotals.fold(Duration.ZERO) { total, stage ->
            total +
                stage.duration
        },
    )
}

fun summarizeSleepStages(
    sessionStart: Instant,
    sessionEnd: Instant,
    intervals: List<SleepStageInterval>,
): List<SleepStageTotal> = summarizeSleepStagesWithCoverage(sessionStart, sessionEnd, intervals).totals
