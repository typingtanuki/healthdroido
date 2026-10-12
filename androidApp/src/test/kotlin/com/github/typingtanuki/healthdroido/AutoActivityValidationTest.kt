package com.github.typingtanuki.healthdroido

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AutoActivityValidationTest {
    @Test
    fun validatesDailyStepTargets() {
        assertEquals(null, validateStepTarget(10_000L))
        assertTrue(validateStepTarget(0L) != null)
        assertTrue(validateStepTarget(100_001L) != null)
    }

    @Test
    fun acceptsOrderedActivityWithPositiveDistance() {
        assertEquals(null, validateAutoActivity(1_000L, 2_000L, 500.0))
    }

    @Test
    fun readsAllPagesAndStopsAtTheLastToken() = runBlocking {
        val receivedTokens = mutableListOf<String?>()
        val records = readAllHealthRecords { token ->
            receivedTokens += token
            if (token == null) HealthRecordsPage(listOf(1, 2), "next")
            else HealthRecordsPage(listOf(3), null)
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
    }
}
