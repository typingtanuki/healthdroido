package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DailyAverageHistoryTest {
    @Test
    fun rangesRecordedDaysAndKeepsMissingAndZeroDaysDistinct() {
        val firstDay = LocalDate.of(2026, 10, 1)
        val bars =
            dailyRangeBars(
                firstDay,
                3,
                mapOf(
                    firstDay to listOf(20f, 40f),
                    firstDay.plusDays(2) to listOf(0f),
                ),
            )

        assertEquals(20f, bars[0].min)
        assertEquals(30f, bars[0].average)
        assertEquals(40f, bars[0].max)
        assertFalse(bars[1].hasValue)
        assertEquals(0f, bars[2].min)
        assertEquals(0f, bars[2].average)
        assertEquals(0f, bars[2].max)
        assertTrue(bars[2].hasValue)
    }
}
