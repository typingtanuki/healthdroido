package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AutoActivityTest {
    @Test
    fun detectsMultiKilometerWalkWithFiveMinuteLocationSamples() {
        val points = (0..7).map { index ->
            TrackPoint(index * 0.00386, 0.0, index * 5 * 60_000L)
        }

        val activity = detectFinishedActivities(points, nowMillis = 65 * 60_000L).single()

        assertEquals("Walk", activity.type)
        assertTrue(activity.distanceMeters >= 3_000.0)
    }

    @Test
    fun overlappingActivityIntervalsMarkPointsWithoutQuadraticSearch() {
        val points = (0..100).map { TrackPoint(0.0, 0.0, it.toLong()) }
        val activities = listOf(
            AutoActivity("outer", "Walk", 10L, 90L, 1.0),
            AutoActivity("inner", "Walk", 20L, 30L, 1.0),
        )

        assertEquals((0..100).map { it in 10..90 }, markTrackPointsHandled(points, activities).map { it.handled })
    }

    @Test
    fun detectsMovingSegmentOnlyAfterThirtyMinuteStop() {
        val points = (0..11).map { index ->
            TrackPoint(index * 0.0003, 0.0, index * 5 * 60_000L, index * 4.0)
        }

        assertTrue(detectFinishedActivities(points, 11 * 5 * 60_000L + 29 * 60_000L).isEmpty())
        val activity = detectFinishedActivities(points, 11 * 5 * 60_000L + 30 * 60_000L).single()
        assertEquals("Walk", activity.type)
        assertEquals(11.0, activity.elevationGainMeters)
    }
}
