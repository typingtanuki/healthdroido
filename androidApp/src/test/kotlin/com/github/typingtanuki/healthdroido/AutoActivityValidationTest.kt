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
    fun rejectsInvalidDurationAndDistance() {
        assertEquals("End time must be after start time.", validateAutoActivity(2_000L, 1_000L, 500.0))
        assertTrue(validateAutoActivity(1_000L, 2_000L, Double.NaN) != null)
    }
}
