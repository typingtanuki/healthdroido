package com.github.typingtanuki.healthdroido

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WorkoutMetricAssignmentTest {
    @Test
    fun excludesRecordsSharedByOverlappingSessionsAndOverlappingMetricIntervals() {
        val start = Instant.EPOCH

        fun at(seconds: Long) = start.plusSeconds(seconds)
        val session = WorkoutSessionWindow(at(0), at(100), "source")
        val sessions = listOf(session, WorkoutSessionWindow(at(20), at(40), "source"))

        assertEquals(
            8.0,
            sumUnambiguousSessionMetric(
                session,
                sessions,
                listOf(
                    TimedWorkoutMetric(at(10), at(15), "source", 5.0),
                    TimedWorkoutMetric(at(25), at(30), "source", 7.0),
                    TimedWorkoutMetric(at(15), at(25), "source", 3.0),
                    TimedWorkoutMetric(at(50), at(70), "source", 10.0),
                    TimedWorkoutMetric(at(60), at(80), "source", 20.0),
                    TimedWorkoutMetric(at(5), at(10), "other source", 50.0),
                ),
            ),
        )
    }

    @Test
    fun missingWorkoutMetricsRemainUnavailable() {
        val start = Instant.EPOCH
        assertNull(
            sumUnambiguousSessionMetric(
                WorkoutSessionWindow(start, start.plusSeconds(60), "source"),
                emptyList(),
                emptyList(),
            ),
        )
    }
}
