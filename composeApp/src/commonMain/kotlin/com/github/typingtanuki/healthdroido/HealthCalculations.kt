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

fun dailyAverageBars(firstDay: LocalDate, days: Int, valuesByDay: Map<LocalDate, List<Float>>): List<HistoryBar> =
    (0 until days.coerceAtLeast(0)).map { offset ->
        val average = valuesByDay[firstDay.plusDays(offset.toLong())]?.takeIf { it.isNotEmpty() }?.average()?.toFloat()
        average?.let { HistoryBar(0f, it) } ?: HistoryBar(0f, 0f, hasValue = false)
    }

fun activityIntensityHistory(firstDay: LocalDate, days: Int, valuesByDay: Map<LocalDate, Long>): List<HistoryBar> =
    (0 until days.coerceAtLeast(0)).map { offset ->
        valuesByDay[firstDay.plusDays(offset.toLong())]?.let { HistoryBar(0f, it.toFloat()) }
            ?: HistoryBar(0f, 0f, hasValue = false)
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
