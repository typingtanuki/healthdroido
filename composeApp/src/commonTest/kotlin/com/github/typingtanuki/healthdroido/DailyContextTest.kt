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
    fun contextSleepComparisonPairsOnlyExplicitAnswersAndRequiresFiveNightsPerGroup() {
        val start = LocalDate.parse("2026-01-01")
        val entries = (0L..11L).associate { offset ->
            val date = start.plusDays(offset)
            date to DailyContextEntry(date, stress = offset < 6)
        }
        val sleep = entries.keys.associateWith { 7.0 }

        val comparison = compareContextAndSleep(entries, sleep) { it.stress }

        assertEquals((0L..5L).map(start::plusDays), comparison?.yes?.dates)
        assertEquals((6L..11L).map(start::plusDays), comparison?.no?.dates)
        assertEquals(7.0, comparison?.yes?.meanSleepHours)
        assertEquals(7.0, comparison?.no?.meanSleepHours)
        assertEquals(null, compareContextAndSleep(entries, sleep - entries.keys.last() - entries.keys.elementAt(10)) { it.stress })
        assertEquals(null, compareContextAndSleep(entries, sleep) { null })
    }

    @Test
    fun aNoteCanBeSavedWithoutTreatingUnansweredFactorsAsNo() {
        val entry = DailyContextEntry(LocalDate.parse("2026-10-18"), note = "Travel day")

        assertTrue(dailyContextHasContent(entry))
        assertEquals("Illness: Not recorded", dailyContextSummary(entry).first())
        assertEquals("Note: Travel day", dailyContextSummary(entry).last())
    }
}
