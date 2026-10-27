package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals

class DurationFormattingTest {
    @Test
    fun formatsShortDurationsAsMinutesAndSeconds() {
        assertEquals("0m 1s", formatDurationSeconds(1))
        assertEquals("0m 59s", formatDurationSeconds(59))
        assertEquals("1m 0s", formatDurationSeconds(60))
        assertEquals("1m 1s", formatDurationSeconds(61))
        assertEquals("59m 59s", formatDurationSeconds(3599))
    }

    @Test
    fun formatsLongDurationsAsHoursAndMinutes() {
        assertEquals("1h 0m", formatDurationSeconds(3600))
        assertEquals("1h 1m", formatDurationSeconds(3660))
        assertEquals("24h 1m", formatDurationMinutes(1441))
        assertEquals("7h 24m", formatDurationHours(7.4))
    }

    @Test
    fun clampsNegativeAndNonFiniteDurations() {
        assertEquals("0m 0s", formatDurationSeconds(-1))
        assertEquals("0m 0s", formatDurationHours(-1.0))
        assertEquals("0m 0s", formatDurationHours(Double.NaN))
    }
}
