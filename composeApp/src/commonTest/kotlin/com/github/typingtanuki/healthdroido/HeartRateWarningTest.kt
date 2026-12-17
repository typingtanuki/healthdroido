package com.github.typingtanuki.healthdroido

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HeartRateWarningTest {
    @Test
    fun warnsOnlyForRecentReadingsStrictlyAboveConfiguredThreshold() {
        val now = Instant.parse("2026-12-14T12:00:00Z")

        assertTrue(isCurrentHeartRateAboveThreshold(HeartRateReading(121, now), 120, now))
        assertFalse(isCurrentHeartRateAboveThreshold(HeartRateReading(120, now), 120, now))
        assertTrue(isCurrentHeartRateAboveThreshold(HeartRateReading(121, now.minusSeconds(900)), 120, now))
        assertFalse(isCurrentHeartRateAboveThreshold(HeartRateReading(121, now.minusSeconds(901)), 120, now))
        assertFalse(isCurrentHeartRateAboveThreshold(HeartRateReading(121, now.plusSeconds(1)), 120, now))
        assertFalse(isCurrentHeartRateAboveThreshold(HeartRateReading(121, now), null, now))
        assertFalse(isCurrentHeartRateAboveThreshold(HeartRateReading(121, now), 39, now))
        assertFalse(isCurrentHeartRateAboveThreshold(HeartRateReading(121, now), 251, now))
    }
}
