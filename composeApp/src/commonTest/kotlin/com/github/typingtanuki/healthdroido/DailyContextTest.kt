package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DailyContextTest {
    @Test
    fun distinguishesAnUnansweredFactorFromAnExplicitNo() {
        val entry = DailyContextEntry(LocalDate.parse("2026-10-18"), illness = false)

        assertEquals("Illness: No", dailyContextSummary(entry).first())
        assertEquals("Stress: Not recorded", dailyContextSummary(entry)[1])
        assertTrue(dailyContextHasContent(entry))
        assertFalse(dailyContextHasContent(DailyContextEntry(entry.date)))
    }

    @Test
    fun aNoteCanBeSavedWithoutTreatingUnansweredFactorsAsNo() {
        val entry = DailyContextEntry(LocalDate.parse("2026-10-18"), note = "Travel day")

        assertTrue(dailyContextHasContent(entry))
        assertEquals("Illness: Not recorded", dailyContextSummary(entry).first())
        assertEquals("Note: Travel day", dailyContextSummary(entry).last())
    }
}
