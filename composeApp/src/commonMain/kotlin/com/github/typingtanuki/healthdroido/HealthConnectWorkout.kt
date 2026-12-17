package com.github.typingtanuki.healthdroido

data class HealthConnectWorkoutSummary(
    val id: String,
    val type: String,
    val title: String?,
    val startLabel: String,
    val endLabel: String,
    val durationMinutes: Long,
    val distanceKilometers: Double?,
    val energyKilocalories: Double?,
    val source: String,
    val startTimeMillis: Long,
    val plannedExerciseSessionId: String? = null,
    val laps: List<HealthConnectWorkoutLap> = emptyList(),
    val segments: List<HealthConnectWorkoutSegment> = emptyList(),
)

data class HealthConnectWorkoutLap(
    val number: Int,
    val startLabel: String,
    val endLabel: String,
    val durationSeconds: Long,
    val lengthMeters: Double?,
)

data class HealthConnectWorkoutSegment(
    val type: String,
    val startLabel: String,
    val endLabel: String,
    val durationSeconds: Long,
    val repetitions: Int?,
    val weightKilograms: Double?,
    val setIndex: Int?,
    val rateOfPerceivedExertion: Float?,
)

data class HealthConnectPlannedWorkoutSummary(
    val id: String,
    val type: String,
    val title: String?,
    val startLabel: String,
    val hasExplicitTime: Boolean,
    val durationMinutes: Long,
    val source: String,
    val blockCount: Int,
    val stepCount: Int,
    val completedExerciseSessionId: String?,
)

sealed interface PlannedWorkoutCompletion {
    data object Unknown : PlannedWorkoutCompletion

    data object ConflictingLinks : PlannedWorkoutCompletion

    data object LinkedSessionUnavailable : PlannedWorkoutCompletion

    data class Linked(
        val session: HealthConnectWorkoutSummary,
    ) : PlannedWorkoutCompletion
}

fun resolvePlannedWorkoutCompletion(
    plan: HealthConnectPlannedWorkoutSummary,
    sessions: List<HealthConnectWorkoutSummary>,
): PlannedWorkoutCompletion {
    var linkedSessionId = plan.completedExerciseSessionId?.takeIf(String::isNotBlank)
    var conflictingLinks = false
    for (session in sessions) {
        if (session.plannedExerciseSessionId != plan.id || session.id.isBlank()) continue
        if (linkedSessionId == null) {
            linkedSessionId = session.id
        } else if (linkedSessionId != session.id) {
            conflictingLinks = true
        }
    }
    if (conflictingLinks) return PlannedWorkoutCompletion.ConflictingLinks
    val id = linkedSessionId ?: return PlannedWorkoutCompletion.Unknown
    val session = sessions.firstOrNull { it.id == id } ?: return PlannedWorkoutCompletion.LinkedSessionUnavailable
    return PlannedWorkoutCompletion.Linked(session)
}
