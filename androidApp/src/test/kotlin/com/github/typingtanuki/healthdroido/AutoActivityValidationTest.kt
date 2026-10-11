package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AutoActivityValidationTest {
    @Test
    fun acceptsOrderedActivityWithPositiveDistance() {
        assertEquals(null, validateAutoActivity(1_000L, 2_000L, 500.0))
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
