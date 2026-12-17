package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WeightTrendTest {
    @Test
    fun changeUsesOnlyTheLatestSourceAcrossIrregularIntervals() {
        val points =
            listOf(
                WeightTrendPoint(86_400_000L * 89, 80.0, "Scale A"),
                WeightTrendPoint(86_400_000L * 10, 82.0, "Scale B"),
                WeightTrendPoint(86_400_000L * 2, 81.0, "Scale A"),
            )

        val result = weightTrendChange(points)

        assertEquals(2, result?.measurementCount)
        assertEquals(86_400_000L * 2, result?.first?.timeMillis)
        assertEquals(86_400_000L * 89, result?.last?.timeMillis)
        assertEquals(-1.0, result?.kilograms)
        assertEquals("Scale A", result?.first?.source)
        assertEquals("Scale A", result?.last?.source)
    }

    @Test
    fun rollingMedianIsSevenLocalDaysAndKeepsSourcesSeparate() {
        val zone = ZoneId.of("UTC")
        val firstDay = LocalDate.parse("2026-10-01")

        fun point(
            dayOffset: Long,
            hour: Int,
            value: Double,
            source: String?,
        ) = WeightTrendPoint(
            firstDay
                .plusDays(dayOffset)
                .atTime(hour, 0)
                .atZone(zone)
                .toInstant()
                .toEpochMilli(),
            value,
            source,
            source,
        )
        val points =
            listOf(
                point(0, 8, 80.0, "scale-a"),
                point(0, 12, 90.0, "scale-a"),
                point(0, 12, 94.0, "scale-a"),
                point(0, 20, 100.0, "scale-a"),
                point(0, 9, 200.0, "scale-b"),
                point(0, 13, 210.0, "scale-b"),
                point(0, 21, 220.0, "scale-b"),
                point(7, 8, 500.0, "scale-a"),
                point(7, 9, 300.0, null),
            )

        val medians = rollingWeightMedians(points, zone)

        assertEquals(listOf("scale-a", "scale-b"), medians.map { it.sourceIdentity }.sorted())
        assertEquals(92.0, medians.single { it.sourceIdentity == "scale-a" }.kilograms)
        assertEquals(210.0, medians.single { it.sourceIdentity == "scale-b" }.kilograms)
        assertEquals(2, medians.size)
    }

    @Test
    fun requiresTwoDistinctSameSourceTimestampsAndIgnoresInvalidReadings() {
        val oneTimestamp =
            listOf(
                WeightTrendPoint(1L, 80.0, null, "scale-a"),
                WeightTrendPoint(1L, 81.0, null, "scale-a"),
            )
        val oneValidReading =
            listOf(
                WeightTrendPoint(1L, 80.0, null, "scale-a"),
                WeightTrendPoint(2L, Double.NaN, null, "scale-a"),
                WeightTrendPoint(3L, 0.0, null, "scale-a"),
            )
        val mixedSources =
            listOf(
                WeightTrendPoint(1L, 80.0, "Scale A", "scale-a"),
                WeightTrendPoint(2L, 81.0, "Scale B", "scale-b"),
            )

        assertNull(weightTrendChange(oneTimestamp))
        assertNull(weightTrendChange(oneValidReading))
        assertNull(weightTrendChange(mixedSources))
    }
}
