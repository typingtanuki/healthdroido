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
        val entries =
            (0L..11L).associate { offset ->
                val date = start.plusDays(offset)
                date to DailyContextEntry(date, stress = offset < 6)
            }
        val sleep = entries.keys.associateWith { 7.0 }

        val comparison = compareContextAndSleep(entries, sleep) { it.stress }

        assertEquals((0L..5L).map(start::plusDays), comparison?.yes?.dates)
        assertEquals((6L..11L).map(start::plusDays), comparison?.no?.dates)
        assertEquals(7.0, comparison?.yes?.meanSleepHours)
        assertEquals(7.0, comparison?.no?.meanSleepHours)
        assertEquals(
            null,
            compareContextAndSleep(entries, sleep - entries.keys.last() - entries.keys.elementAt(10)) {
                it.stress
            },
        )
        assertEquals(null, compareContextAndSleep(entries, sleep) { null })
    }

    @Test
    fun contextVitalComparisonUsesExplicitSameDateAnswersAndRecomputesAfterEdits() {
        val start = LocalDate.parse("2026-01-01")
        val source = HealthMeasurementSource("watch.app", deviceModel = "Watch A")
        val contexts =
            (0L..12L).associate { offset ->
                val date = start.plusDays(offset)
                date to
                    DailyContextEntry(
                        date,
                        stress =
                            when {
                                offset < 6 -> true
                                offset < 12 -> false
                                else -> null
                            },
                    )
            }
        val vitals =
            (0L..12L).associate { offset ->
                val date = start.plusDays(offset)
                date to
                    listOf(
                        JournalVitalSummary(
                            "Heart rate",
                            "bpm",
                            source,
                            JournalMetricSummary(59.0 + offset, 60.0 + offset, 61.0 + offset),
                            sampleCount = 2,
                        ),
                    )
            }

        fun compare(entries: Map<LocalDate, DailyContextEntry>) =
            compareContextAndVital(
                entries,
                vitals,
                "Heart rate",
                "Stress",
                "Yes",
                "No",
            ) { it.stress }

        val initial = compare(contexts).single()
        assertEquals(6, initial.yes.days)
        assertEquals(6, initial.no.days)
        assertEquals(62.5, initial.yes.mean)
        assertEquals(68.5, initial.no.mean)
        assertEquals(24, initial.yes.sampleCount + initial.no.sampleCount)

        val editedDate = start
        assertEquals(
            5,
            compare(contexts + (editedDate to contexts.getValue(editedDate).copy(stress = false))).single().yes.days,
        )
        assertTrue(compare(contexts - start - start.plusDays(1)).isEmpty())
    }

    @Test
    fun contextVitalComparisonNeverCombinesSourcesAcrossAnswerGroups() {
        val start = LocalDate.parse("2026-02-01")
        val watch = HealthMeasurementSource("watch.app", deviceModel = "Watch A")
        val ring = HealthMeasurementSource("ring.app", deviceModel = "Ring B")
        val contexts =
            (0L..11L).associate { offset ->
                val date = start.plusDays(offset)
                date to DailyContextEntry(date, illness = offset < 6)
            }
        val vitals =
            (0L..11L).associate { offset ->
                val date = start.plusDays(offset)
                val source = if (offset < 6) watch else ring
                date to listOf(JournalVitalSummary("RMSSD", "ms", source, JournalMetricSummary(30.0, 40.0, 50.0), 1))
            }

        assertTrue(compareContextAndVital(contexts, vitals, "RMSSD", "Illness", "Yes", "No") { it.illness }.isEmpty())
    }

    @Test
    fun energyComparisonGroupsOnlyLowAndHighRatings() {
        val date = LocalDate.parse("2026-10-18")
        assertEquals(true, contextEnergyComparisonAnswer(DailyContextEntry(date, energyRating = 1)))
        assertEquals(true, contextEnergyComparisonAnswer(DailyContextEntry(date, energyRating = 2)))
        assertEquals(null, contextEnergyComparisonAnswer(DailyContextEntry(date, energyRating = 3)))
        assertEquals(false, contextEnergyComparisonAnswer(DailyContextEntry(date, energyRating = 4)))
        assertEquals(false, contextEnergyComparisonAnswer(DailyContextEntry(date, energyRating = 5)))
        assertEquals(null, contextEnergyComparisonAnswer(DailyContextEntry(date)))
    }

    @Test
    fun energyAndSymptomsRemainOptionalUserEnteredContext() {
        val entry = DailyContextEntry(LocalDate.parse("2026-10-18"), note = "Headache", energyRating = 2)

        assertTrue(dailyContextHasContent(entry))
        assertEquals("Energy (self-reported): 2/5", dailyContextSummary(entry)[5])
        assertEquals("Note: Headache", dailyContextSummary(entry).last())
    }

    @Test
    fun aNoteCanBeSavedWithoutTreatingUnansweredFactorsAsNo() {
        val entry = DailyContextEntry(LocalDate.parse("2026-10-18"), note = "Travel day")

        assertTrue(dailyContextHasContent(entry))
        assertEquals("Illness: Not recorded", dailyContextSummary(entry).first())
        assertEquals("Note: Travel day", dailyContextSummary(entry).last())
    }
}
