package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StepTargetNotificationsTest {
    private val today = LocalDate.parse("2026-10-21")

    @Test
    fun notifiesOnlyWhenValidTargetIsReachedAndNotAlreadyReportedToday() {
        assertTrue(shouldNotifyStepTarget(10_000, 10_000, today, null))
        assertFalse(shouldNotifyStepTarget(9_999, 10_000, today, null))
        assertFalse(shouldNotifyStepTarget(null, 10_000, today, null))
        assertFalse(shouldNotifyStepTarget(10_000, null, today, null))
        assertFalse(shouldNotifyStepTarget(10_000, 0, today, null))
        assertFalse(shouldNotifyStepTarget(10_000, 10_000, today, today.toString()))
        assertTrue(shouldNotifyStepTarget(10_000, 10_000, today, today.minusDays(1).toString()))
    }
}
