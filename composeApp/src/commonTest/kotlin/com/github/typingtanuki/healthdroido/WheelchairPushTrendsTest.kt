package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals

class WheelchairPushTrendsTest {
    @Test
    fun keepsSourcesSeparateAndMissingDatesUnknown() {
        val dates = listOf("2026-11-10", "2026-11-11", "2026-11-12")
        val trends =
            wheelchairPushSourceTrends(
                dates,
                listOf(
                    WheelchairPushReading("2026-11-10", 12, "source.a"),
                    WheelchairPushReading("2026-11-10", 8, "source.a"),
                    WheelchairPushReading("2026-11-12", 5, "source.a"),
                    WheelchairPushReading("2026-11-11", 30, "source.b"),
                    WheelchairPushReading("2026-11-09", 100, "source.a"),
                ),
            )

        assertEquals(listOf("source.a", "source.b"), trends.map { it.sourceId })
        assertEquals(listOf(20L, null, 5L), trends[0].days.map { it.count })
        assertEquals(2, trends[0].recordedDays)
        assertEquals(25L, trends[0].recordedPushes)
        assertEquals(listOf(null, 30L, null), trends[1].days.map { it.count })
        assertEquals(1, trends[1].recordedDays)
        assertEquals(30L, trends[1].recordedPushes)
    }

    @Test
    fun returnsNoSourceTrendWhenNoRecordsFallInWindow() {
        val trends =
            wheelchairPushSourceTrends(
                localDates = listOf("2026-11-10"),
                readings = listOf(WheelchairPushReading("2026-11-09", 1, "source.a")),
            )

        assertEquals(emptyList(), trends)
    }
}
