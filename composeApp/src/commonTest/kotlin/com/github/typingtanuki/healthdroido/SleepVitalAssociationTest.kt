package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SleepVitalAssociationTest {
    @Test
    fun overnightSessionStartUsesLocalSixToSixBoundary() {
        assertEquals(true, isOvernightSleepStart(LocalTime.of(5, 59)))
        assertEquals(false, isOvernightSleepStart(LocalTime.of(6, 0)))
        assertEquals(false, isOvernightSleepStart(LocalTime.of(17, 59)))
        assertEquals(true, isOvernightSleepStart(LocalTime.of(18, 0)))
    }

    @Test
    fun comparesOnlyWellCoveredUniquePairedNightsAndRetainsSources() {
        val start = LocalDate.parse("2026-10-01")
        val observations =
            (0 until 14).map { index ->
                SleepVitalObservation(
                    start.plusDays(index.toLong()),
                    sleepMinutes = if (index < 7) 360L else 480L,
                    vitalValue = if (index < 7) 35.0 else 45.0,
                    source = if (index % 2 == 0) "watch" else "phone",
                )
            }

        val result = compareSleepAndMorningVital(observations, recordedSleepNights = 20)!!

        assertEquals(14, result.pairedNights)
        assertEquals(7, result.shorterSleep.nights)
        assertEquals(7, result.longerSleep.nights)
        assertEquals(6.0, result.shorterSleep.meanSleepHours)
        assertEquals(35.0, result.shorterSleep.meanVitalValue)
        assertEquals("Mixed sources: phone, watch", result.shorterSleep.sources)
    }

    @Test
    fun excludesSparseCoverageInvalidValuesAndDuplicateDates() {
        val date = LocalDate.parse("2026-10-01")
        val observations =
            (0 until 12).map { index ->
                SleepVitalObservation(date.plusDays(index.toLong()), 420L, 60.0 + index, "watch")
            }
        assertNull(compareSleepAndMorningVital(observations, recordedSleepNights = 12))
        assertNull(compareSleepAndMorningVital(observations + observations.first(), recordedSleepNights = 13))
        assertNull(
            compareSleepAndMorningVital(
                observations + SleepVitalObservation(date.plusDays(12), 420L, Double.NaN, null),
                13,
            ),
        )
    }
}
