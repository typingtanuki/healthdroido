package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class BodyMetricTrendTest {
    @Test
    fun mixedSourcesAreNotMergedIntoOneDailyRange() {
        val zone = ZoneId.of("UTC")
        val date = LocalDate.parse("2026-10-01")
        val observations =
            listOf(
                BodyMetricObservation(
                    "Body fat",
                    date
                        .atTime(8, 0)
                        .atZone(zone)
                        .toInstant()
                        .toEpochMilli(),
                    22.0,
                    "scale-a",
                ),
                BodyMetricObservation(
                    "Body fat",
                    date
                        .atTime(9, 0)
                        .atZone(zone)
                        .toInstant()
                        .toEpochMilli(),
                    24.0,
                    "scale-a",
                ),
                BodyMetricObservation(
                    "Body fat",
                    date
                        .atTime(10, 0)
                        .atZone(zone)
                        .toInstant()
                        .toEpochMilli(),
                    30.0,
                    "scale-b",
                ),
            )

        val bars = bodyMetricHistoryBars(observations, date, 2, zone)

        assertFalse(bars[0].hasValue)
        assertFalse(bars[1].hasValue)
        assertEquals(date.toString(), bars[0].label)
    }

    @Test
    fun sameSourceReadingsRemainAVisibleDatedRangeAndGapsStayBlank() {
        val zone = ZoneId.of("UTC")
        val date = LocalDate.parse("2026-10-01")
        val observations =
            listOf(
                BodyMetricObservation(
                    "Lean mass",
                    date
                        .atTime(8, 0)
                        .atZone(zone)
                        .toInstant()
                        .toEpochMilli(),
                    50.0,
                    "scale-a",
                ),
                BodyMetricObservation(
                    "Lean mass",
                    date
                        .atTime(10, 0)
                        .atZone(zone)
                        .toInstant()
                        .toEpochMilli(),
                    51.0,
                    "scale-a",
                ),
            )

        val bars = bodyMetricHistoryBars(observations, date, 2, zone)

        assertEquals(50f, bars[0].min)
        assertEquals(51f, bars[0].max)
        assertEquals("scale-a", bars[0].sourceSummary)
        assertFalse(bars[1].hasValue)
    }
}
