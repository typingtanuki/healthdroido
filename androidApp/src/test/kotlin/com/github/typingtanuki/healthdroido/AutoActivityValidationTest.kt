package com.github.typingtanuki.healthdroido

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AutoActivityValidationTest {
    @Test
    fun limitsOptionalActivityNotesToFiveHundredCharacters() {
        assertEquals("note", limitActivityContextNote("note"))
        assertEquals(500, limitActivityContextNote("n".repeat(501)).length)
    }

    @Test
    fun validatesDailyStepTargets() {
        assertNull(validateStepTarget(1L))
        assertNull(validateStepTarget(100_000L))
        assertEquals(null, validateStepTarget(10_000L))
        assertTrue(validateStepTarget(0L) != null)
        assertTrue(validateStepTarget(100_001L) != null)
    }

    @Test
    fun acceptsOrderedActivityWithPositiveDistance() {
        assertEquals(null, validateAutoActivity(1_000L, 2_000L, 500.0))
    }

    @Test
    fun readsAllPagesAndStopsAtTheLastToken() =
        runBlocking {
            val receivedTokens = mutableListOf<String?>()
            val records =
                readAllHealthRecords { token ->
                    receivedTokens += token
                    if (token == null) {
                        HealthRecordsPage(listOf(1, 2), "next")
                    } else {
                        HealthRecordsPage(listOf(3), null)
                    }
                }

            assertEquals(listOf(1, 2, 3), records)
            assertEquals(listOf(null, "next"), receivedTokens)
        }

    @Test
    fun workoutSamplingIsFasterThanPassiveTracking() {
        assertEquals(30_000L, locationIntervalMillis(workoutActive = true))
        assertEquals(300_000L, locationIntervalMillis(workoutActive = false))
    }

    @Test
    fun rejectsInvalidDurationAndDistance() {
        assertEquals("End time must be after start time.", validateAutoActivity(2_000L, 1_000L, 500.0))
        assertTrue(validateAutoActivity(1_000L, 2_000L, Double.NaN) != null)
        assertTrue(validateAutoActivity(1_000L, 2_000L, 0.0) != null)
        assertTrue(validateAutoActivity(1_000L, 2_000L, 1_000_001.0) != null)
        assertNull(validateAutoActivity(1_000L, 2_000L, 1_000_000.0))
        assertTrue(validateAutoActivity(null, 2_000L, 500.0) != null)
        assertTrue(validateAutoActivity(1_000L, 1_000L, 500.0) != null)
    }

    @Test
    fun rejectsRepeatedHealthConnectPageTokens() {
        runBlocking {
            assertFailsWith<IllegalStateException> {
                readAllHealthRecords { token -> HealthRecordsPage(listOf(token ?: "first"), "repeat") }
            }
        }
    }

    @Test
    fun readsRecordsAcrossEmptyIntermediatePages() =
        runBlocking {
            val tokens = mutableListOf<String?>()
            val records =
                readAllHealthRecords { token ->
                    tokens += token
                    when (token) {
                        null -> HealthRecordsPage(listOf(1), "empty")
                        "empty" -> HealthRecordsPage(emptyList(), "last")
                        else -> HealthRecordsPage(listOf(2), null)
                    }
                }

            assertEquals(listOf(1, 2), records)
            assertEquals(listOf(null, "empty", "last"), tokens)
        }

    @Test
    fun detectsWalkRunAndCycleFromTypicalIntervalSpeed() {
        fun detectType(degreesPerFiveMinutes: Double) =
            detectFinishedActivities(
                (0..2).map { index ->
                    TrackPoint(index * degreesPerFiveMinutes, 0.0, index * 5 * 60_000L)
                },
                nowMillis = 40 * 60_000L,
            ).single().type

        assertEquals("Walk", detectType(0.006))
        assertEquals("Run", detectType(0.007))
        assertEquals("Cycle", detectType(0.012))
    }

    @Test
    fun marksGpsSamplesInActivityWindowAsHandled() {
        val points = (0..4).map { TrackPoint(0.0, 0.0, it * 5L) }
        val activity = AutoActivity("id", "Walk", 5L, 15L, 400.0)

        assertEquals(
            listOf(false, true, true, true, false),
            markTrackPointsHandled(points, listOf(activity)).map { it.handled },
        )
    }

    @Test
    fun detectedActivityGpsIsHandledForSubsequentSearch() {
        val points = (0..2).map { index -> TrackPoint(index * 0.005, 0.0, index * 5 * 60_000L) }
        val activity = detectFinishedActivities(points, 40 * 60_000L).single()

        assertTrue(detectFinishedActivities(markTrackPointsHandled(points, listOf(activity)), 40 * 60_000L).isEmpty())
    }

    @Test
    fun handledSamplesAreSkippedWithoutBridgingAcrossThem() {
        val points =
            (0..5).map { index ->
                TrackPoint(index * 0.005, 0.0, index * 5 * 60_000L, handled = index in 2..3)
            }

        assertTrue(detectFinishedActivities(points, 55 * 60_000L).isEmpty())
    }

    @Test
    fun ignoresShortMovementAndPointsOlderThanOneDay() {
        val shortMovement = (0..2).map { index -> TrackPoint(index * 0.0001, 0.0, index * 5 * 60_000L) }
        val shortDuration =
            listOf(
                TrackPoint(0.0, 0.0, 0L),
                TrackPoint(0.005, 0.0, 5 * 60_000L),
            )
        val validMovement = (0..2).map { index -> TrackPoint(index * 0.005, 0.0, index * 5 * 60_000L) }

        assertTrue(detectFinishedActivities(shortMovement, 40 * 60_000L).isEmpty())
        assertTrue(detectFinishedActivities(shortDuration, 35 * 60_000L).isEmpty())
        assertTrue(detectFinishedActivities(validMovement, 24 * 60 * 60_000L + 40 * 60_000L).isEmpty())
    }
}
