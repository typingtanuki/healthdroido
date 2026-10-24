package com.github.typingtanuki.healthdroido

import java.time.LocalDate

data class WorkoutMetricObservation(
    val activity: String,
    val source: String,
    val metric: String,
    val date: LocalDate,
    val sessionStartMillis: Long,
    val value: Double,
)

data class WorkoutMetricComparison(
    val activity: String,
    val source: String,
    val metric: String,
    val date: LocalDate,
    val value: Double,
    val baseline: Double,
    val baselineSessions: Int,
)

fun compareWorkoutMetrics(observations: List<WorkoutMetricObservation>): List<WorkoutMetricComparison> =
    observations.filter { it.value.isFinite() }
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
            )
        }
