package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AutoActivityTest {
    @Test
    fun motionGatingStartsPassiveLocationOnlyOnMovementAndPreservesWorkoutAndWeather() {
        assertFalse(locationTrackingServiceRequired(false, false))
        assertTrue(locationTrackingServiceRequired(true, false))
        assertTrue(locationTrackingServiceRequired(false, true))
        assertTrue(locationTrackingServiceRequired(true, true))
        assertFalse(activityLocationUpdatesRequired(false, false, false, true))
        assertFalse(activityLocationUpdatesRequired(true, false, false, true))
        assertTrue(activityLocationUpdatesRequired(true, false, true, true))
        assertTrue(activityLocationUpdatesRequired(true, true, false, true))
        assertTrue(activityLocationUpdatesRequired(true, false, false, false))
        assertTrue(isWeatherLocationAccuracyAcceptable(1_000f))
        assertFalse(isTrackingLocationAccuracyAcceptable(1_000f))
        assertTrue(isWeatherLocationAccuracyAcceptable(MAX_WEATHER_LOCATION_ACCURACY_METERS))
        assertFalse(isWeatherLocationAccuracyAcceptable(MAX_WEATHER_LOCATION_ACCURACY_METERS + 1f))
        assertFalse(isWeatherLocationAccuracyAcceptable(Float.NaN))
    }

    @Test
    fun startupFailureDisablesActivityAndWorkoutTracking() {
        assertEquals(
            LocationTrackingState(enabled = false, running = false, workoutActive = false),
            locationTrackingStateAfterStartupFailure(),
        )
    }

    @Test
    fun detectsMultiKilometerWalkWithFiveMinuteLocationSamples() {
        val points =
            (0..7).map { index ->
                TrackPoint(index * 0.00386, 0.0, index * 5 * 60_000L)
            }

        val activity = detectFinishedActivities(points, nowMillis = 65 * 60_000L).single()

        assertEquals("Walk", activity.type)
        assertTrue(activity.distanceMeters >= 3_000.0)
    }

    @Test
    fun ignoresMovementAcrossLongLocationGap() {
        val points =
            listOf(
                TrackPoint(0.0, 0.0, 0L),
                TrackPoint(0.05, 0.0, 2 * 60 * 60_000L),
            )

        assertTrue(detectFinishedActivities(points, 3 * 60 * 60_000L).isEmpty())
    }

    @Test
    fun intermittentLocationJumpsDoNotBecomeRunningBasedOnMedianSegmentSpeed() {
        val positions = listOf(0, 1, 1, 1, 2, 2, 2, 3, 3, 3, 4, 4, 4)
        val points =
            positions.mapIndexed { index, position ->
                TrackPoint(position * 0.009, 0.0, index * 5 * 60_000L)
            }

        val activity = detectFinishedActivities(points, 100 * 60_000L).single()

        assertEquals("Walk", activity.type)
    }

    @Test
    fun isolatedGpsDistanceOutlierDoesNotClassifyAWalkAsRunningOrCycling() {
        val points =
            listOf(0.0, 0.003, 0.006, 0.060, 0.063).mapIndexed { index, latitude ->
                TrackPoint(latitude, 0.0, index * 5 * 60_000L)
            }

        val activity = detectFinishedActivities(points, nowMillis = 50 * 60_000L).single()

        assertEquals("Walk", activity.type)
    }

    @Test
    fun detectsMultiKilometerWalkWithModeratelyImpreciseLocationAndRejectsStationaryJitter() {
        val walk =
            (0..8).map { index ->
                TrackPoint(
                    latitude = index * 0.0036 + if (index % 2 == 0) 0.0004 else -0.0004,
                    longitude = 0.0,
                    timeMillis = index * 5 * 60_000L,
                    accuracyMeters = 100f,
                )
            }
        val now = 90 * 60_000L
        val activity = detectFinishedActivities(walk, now).single()
        assertEquals("Walk", activity.type)
        assertTrue(activity.distanceMeters >= 3_000.0)
        assertTrue(isTrackingLocationAccuracyAcceptable(MAX_TRACKING_LOCATION_ACCURACY_METERS))
        assertFalse(isTrackingLocationAccuracyAcceptable(MAX_TRACKING_LOCATION_ACCURACY_METERS + 1f))
        assertFalse(isTrackingLocationAccuracyAcceptable(Float.NaN))

        val stationaryJitter =
            (0..12).map { index ->
                TrackPoint(
                    latitude = if (index % 2 == 0) 0.0003 else -0.0003,
                    longitude = if (index % 3 == 0) 0.0003 else -0.0003,
                    timeMillis = index * 5 * 60_000L,
                    accuracyMeters = 100f,
                )
            }
        assertTrue(detectFinishedActivities(stationaryJitter, now).isEmpty())
    }

    @Test
    fun overlappingActivityIntervalsMarkPointsWithoutQuadraticSearch() {
        val points = (0..100).map { TrackPoint(0.0, 0.0, it.toLong()) }
        val activities =
            listOf(
                AutoActivity("outer", "Walk", 10L, 90L, 1.0),
                AutoActivity("inner", "Walk", 20L, 30L, 1.0),
            )

        assertEquals((0..100).map { it in 10..90 }, markTrackPointsHandled(points, activities).map { it.handled })
    }

    @Test
    fun detectsMovingSegmentOnlyAfterThirtyMinuteStop() {
        val points =
            (0..11).map { index ->
                TrackPoint(index * 0.0003, 0.0, index * 5 * 60_000L, index * 4.0)
            }

        assertTrue(detectFinishedActivities(points, 11 * 5 * 60_000L + 29 * 60_000L).isEmpty())
        val activity = detectFinishedActivities(points, 11 * 5 * 60_000L + 30 * 60_000L).single()
        assertEquals("Walk", activity.type)
        assertEquals(11.0, activity.elevationGainMeters)
        assertEquals(12, activity.graphSamples.size)
        assertEquals(null, activity.graphSamples.first().speedMetersPerSecond)
        assertTrue(
            activity.graphSamples.drop(1).all { it.speedMetersPerSecond != null && it.speedMetersPerSecond > 0.0 },
        )
        assertTrue(activity.graphSamples.all { it.altitudeMeters != null })
    }
}
