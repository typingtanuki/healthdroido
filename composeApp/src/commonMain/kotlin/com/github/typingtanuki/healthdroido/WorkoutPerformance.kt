package com.github.typingtanuki.healthdroido

import java.time.LocalDate

data class WorkoutMetricObservation(
    val activity: String,
    val source: String,
    val metric: String,
    val date: LocalDate,
    val sessionStartMillis: Long,
    val value: Double,
    val sessionDurationMinutes: Long? = null,
    val sampleCount: Int? = null,
)

data class WorkoutMetricComparison(
    val activity: String,
    val source: String,
    val metric: String,
    val date: LocalDate,
    val value: Double,
    val baseline: Double,
    val baselineSessions: Int,
    val sessionDurationMinutes: Long?,
    val baselineMeanDurationMinutes: Double?,
    val currentSampleCount: Int?,
    val baselineSampleCount: Int?,
)

fun compareWorkoutMetrics(observations: List<WorkoutMetricObservation>): List<WorkoutMetricComparison> =
    observations
        .filter { it.value.isFinite() && (it.sampleCount == null || it.sampleCount > 0) }
        .groupBy { Triple(it.activity, it.source, it.metric) }
        .mapNotNull { (key, entries) ->
            val sessions = entries.distinctBy { it.sessionStartMillis }.sortedBy { it.sessionStartMillis }
            if (sessions.size < 4) return@mapNotNull null
            val current = sessions.last()
            val baseline = sessions.dropLast(1).takeLast(3)
            WorkoutMetricComparison(
                key.first,
                key.second,
                key.third,
                current.date,
                current.value,
                baseline.map { it.value }.average(),
                baseline.size,
                current.sessionDurationMinutes,
                baseline.mapNotNull { it.sessionDurationMinutes }.takeIf { it.size == baseline.size }?.average(),
                current.sampleCount,
                baseline.mapNotNull { it.sampleCount }.takeIf { it.size == baseline.size }?.sum(),
            )
        }
