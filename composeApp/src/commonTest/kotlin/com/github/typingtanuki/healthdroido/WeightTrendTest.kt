package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WeightTrendTest {
    @Test
    fun usesOldestAndNewestMeasuredPointsAcrossIrregularIntervals() {
        val points = listOf(
            WeightTrendPoint(86_400_000L * 89, 80.0, "Scale A"),
            WeightTrendPoint(86_400_000L * 10, 82.0, "Scale B"),
            WeightTrendPoint(86_400_000L * 2, 81.0, "Scale A"),
        )

        val result = weightTrendChange(points)

        assertEquals(3, result?.measurementCount)
        assertEquals(86_400_000L * 2, result?.first?.timeMillis)
        assertEquals(86_400_000L * 89, result?.last?.timeMillis)
        assertEquals(-1.0, result?.kilograms)
        assertEquals("Scale A", result?.first?.source)
        assertEquals("Scale A", result?.last?.source)
    }

    @Test
    fun requiresTwoDistinctTimestampsAndIgnoresInvalidReadings() {
        val oneTimestamp = listOf(
            WeightTrendPoint(1L, 80.0, null),
            WeightTrendPoint(1L, 81.0, null),
        )
        val oneValidReading = listOf(
            WeightTrendPoint(1L, 80.0, null),
            WeightTrendPoint(2L, Double.NaN, null),
            WeightTrendPoint(3L, 0.0, null),
        )

        assertNull(weightTrendChange(oneTimestamp))
        assertNull(weightTrendChange(oneValidReading))
    }
}
