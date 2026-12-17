package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals

class PlannedWorkoutCompletionTest {
    @Test
    fun matchesOnlyExplicitPlanAndSessionIds() {
        val planned = plan("plan-1", completedSessionId = "session-1")
        val completed = session("session-1", plannedSessionId = "plan-1")

        assertEquals(
            PlannedWorkoutCompletion.Linked(completed),
            resolvePlannedWorkoutCompletion(planned, listOf(completed)),
        )
    }

    @Test
    fun reportsUnknownWhenSameTypeAndTimeHaveNoExplicitLink() {
        val planned = plan("plan-1")
        val overlapping = session("session-1", plannedSessionId = null)

        assertEquals(PlannedWorkoutCompletion.Unknown, resolvePlannedWorkoutCompletion(planned, listOf(overlapping)))
    }

    @Test
    fun distinguishesMissingLinkedRecordFromNoCompletionLink() {
        val planned = plan("plan-1", completedSessionId = "session-not-returned")

        assertEquals(
            PlannedWorkoutCompletion.LinkedSessionUnavailable,
            resolvePlannedWorkoutCompletion(planned, emptyList()),
        )
    }

    @Test
    fun rejectsConflictingExplicitLinksRatherThanChoosingOne() {
        val planned = plan("plan-1", completedSessionId = "session-1")
        val reverseLink = session("session-2", plannedSessionId = "plan-1")

        assertEquals(
            PlannedWorkoutCompletion.ConflictingLinks,
            resolvePlannedWorkoutCompletion(planned, listOf(reverseLink)),
        )
    }

    private fun plan(
        id: String,
        completedSessionId: String? = null,
    ) = HealthConnectPlannedWorkoutSummary(
        id = id,
        type = "Running",
        title = null,
        startLabel = "Nov 19, 12:00",
        hasExplicitTime = true,
        durationMinutes = 45,
        source = "example",
        blockCount = 0,
        stepCount = 0,
        completedExerciseSessionId = completedSessionId,
    )

    private fun session(
        id: String,
        plannedSessionId: String?,
    ) = HealthConnectWorkoutSummary(
        id = id,
        type = "Running",
        title = null,
        startLabel = "Nov 19, 12:00",
        endLabel = "Nov 19, 12:45",
        durationMinutes = 45,
        distanceKilometers = null,
        energyKilocalories = null,
        source = "example",
        startTimeMillis = 0,
        plannedExerciseSessionId = plannedSessionId,
    )
}
