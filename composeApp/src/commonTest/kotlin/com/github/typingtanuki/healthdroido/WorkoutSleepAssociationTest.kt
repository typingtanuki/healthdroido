package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WorkoutSleepAssociationTest {
    @Test
    fun comparesSleepOnRecordedWorkoutAndNoSessionDates() {
        val start = LocalDate.parse("2026-10-01")
        val observations =
            (0 until 14).map { index ->
                WorkoutSleepObservation(start.plusDays(index.toLong()), if (index < 7) 420L else 480L, index < 7)
            }

        val result = compareWorkoutDaysAndSleep(observations, recordedSleepNights = 20)!!

        assertEquals(14, result.pairedNights)
        assertEquals(7, result.workoutDays.nights)
        assertEquals(7, result.noSessionDays.nights)
        assertEquals(7.0, result.workoutDays.meanSleepHours)
        assertEquals(8.0, result.noSessionDays.meanSleepHours)
    }

    @Test
    fun requiresCoverageAndBothGroupsAndRejectsDuplicateOrInvalidDates() {
        val start = LocalDate.parse("2026-10-01")
        val observations =
            (0 until 14).map { index ->
                WorkoutSleepObservation(start.plusDays(index.toLong()), 420L, index < 7)
            }
        assertNull(compareWorkoutDaysAndSleep(observations, recordedSleepNights = 30))
        assertNull(compareWorkoutDaysAndSleep(observations.take(13), recordedSleepNights = 13))
        assertNull(compareWorkoutDaysAndSleep(observations + observations.first(), recordedSleepNights = 15))
        assertNull(
            compareWorkoutDaysAndSleep(observations + WorkoutSleepObservation(start.plusDays(14), 0L, false), 15),
        )
    }
}
