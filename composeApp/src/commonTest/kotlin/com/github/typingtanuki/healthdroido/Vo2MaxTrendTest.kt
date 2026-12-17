package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Vo2MaxTrendTest {
    @Test
    fun historyPreservesGapsAndGroupsMeasurementsByDateAndSource() {
        val firstDate = LocalDate.parse("2026-10-01")
        val bars =
            vo2MaxHistoryBars(
                firstDate,
                3,
                listOf(
                    Vo2MaxMeasurement(firstDate, 40.0, "watch"),
                    Vo2MaxMeasurement(firstDate, 44.0, "phone"),
                    Vo2MaxMeasurement(firstDate.plusDays(2), Double.NaN, "bad"),
                ),
            )

        assertEquals(3, bars.size)
        assertTrue(bars[0].hasValue)
        assertEquals(40f, bars[0].min)
        assertEquals(44f, bars[0].max)
        assertEquals("Mixed sources: phone, watch", bars[0].sourceSummary)
        assertFalse(bars[1].hasValue)
        assertFalse(bars[2].hasValue)
    }
}
