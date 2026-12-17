package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ActivityIntensityHistoryTest {
    @Test
    fun keepsMissingDaysDistinctFromRecordedZeroes() {
        val firstDay = LocalDate.of(2026, 10, 14)
        val bars =
            activityIntensityHistory(
                firstDay,
                3,
                mapOf(firstDay to 0L, firstDay.plusDays(2) to 25L),
            )

        assertEquals(3, bars.size)
        assertTrue(bars[0].hasValue)
        assertEquals(0f, bars[0].max)
        assertFalse(bars[1].hasValue)
        assertTrue(bars[2].hasValue)
        assertEquals(25f, bars[2].max)
    }
}
