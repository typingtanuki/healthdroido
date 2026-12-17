package com.github.typingtanuki.healthdroido

import java.time.LocalDate

private const val MIN_PAIRED_WORKOUT_NIGHTS = 14
private const val MIN_WORKOUT_SLEEP_GROUP_NIGHTS = 5

data class WorkoutSleepObservation(
    val date: LocalDate,
    val sleepMinutes: Long,
    val hasRecordedWorkout: Boolean,
)

data class WorkoutSleepGroup(
    val nights: Int,
    val meanSleepHours: Double,
)

data class WorkoutSleepComparison(
    val pairedNights: Int,
    val recordedSleepNights: Int,
    val workoutDays: WorkoutSleepGroup,
    val noSessionDays: WorkoutSleepGroup,
)

fun compareWorkoutDaysAndSleep(
    observations: List<WorkoutSleepObservation>,
    recordedSleepNights: Int,
): WorkoutSleepComparison? {
    if (observations.any { it.sleepMinutes <= 0 } ||
        observations.map { it.date }.distinct().size != observations.size
    ) {
        return null
    }
    if (recordedSleepNights < observations.size ||
        observations.size < MIN_PAIRED_WORKOUT_NIGHTS ||
        observations.size * 2 < recordedSleepNights
    ) {
        return null
    }
    val workoutDays = observations.filter { it.hasRecordedWorkout }
    val noSessionDays = observations.filterNot { it.hasRecordedWorkout }
    if (workoutDays.size < MIN_WORKOUT_SLEEP_GROUP_NIGHTS ||
        noSessionDays.size < MIN_WORKOUT_SLEEP_GROUP_NIGHTS
    ) {
        return null
    }

    fun group(days: List<WorkoutSleepObservation>) =
        WorkoutSleepGroup(
            days.size,
            days
                .map {
                    it.sleepMinutes / 60.0
                }.average(),
        )
    return WorkoutSleepComparison(observations.size, recordedSleepNights, group(workoutDays), group(noSessionDays))
}
