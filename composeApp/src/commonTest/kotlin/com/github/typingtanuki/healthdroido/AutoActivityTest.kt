package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AutoActivityTest {
    @Test
    fun detectsMovingSegmentOnlyAfterThirtyMinuteStop() {
        val points = (0..11).map { index ->
            TrackPoint(index * 0.0003, 0.0, index * 5 * 60_000L)
        }

        assertTrue(detectFinishedActivities(points, 11 * 5 * 60_000L + 29 * 60_000L).isEmpty())
        assertEquals("Walk", detectFinishedActivities(points, 11 * 5 * 60_000L + 30 * 60_000L).single().type)
    }
}
