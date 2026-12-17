package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OvernightHrvTest {
    @Test
    fun usesCurrentNightAndMeanOfThePreviousFourteenRecordedSleepNights() {
        val firstNight = LocalDate.of(2026, 10, 1)
        val previous =
            (0 until OVERNIGHT_HRV_BASELINE_NIGHT_COUNT).map { offset ->
                SleepNightHrvSamples(firstNight.plusDays(offset.toLong()), listOf((20 + offset).toDouble()))
            }
        val currentNight = firstNight.plusDays(OVERNIGHT_HRV_BASELINE_NIGHT_COUNT.toLong())

        val summary = summarizeOvernightHrv(previous + SleepNightHrvSamples(currentNight, listOf(60.0, 80.0)))

        assertEquals(currentNight, summary.currentNight)
        assertEquals(70.0, summary.currentMeanMillis)
        assertEquals(2, summary.currentSampleCount)
        assertEquals(14, summary.previousSleepNights)
        assertEquals(14, summary.previousNightsWithHrv)
        assertEquals(14, summary.previousSampleCount)
        assertEquals(26.5, summary.previousMeanMillis)
    }

    @Test
    fun withholdsAverageWhenAnyOfThePrecedingFourteenSleepNightsLacksHrv() {
        val firstNight = LocalDate.of(2026, 10, 1)
        val previous =
            (0 until OVERNIGHT_HRV_BASELINE_NIGHT_COUNT).map { offset ->
                SleepNightHrvSamples(
                    firstNight.plusDays(offset.toLong()),
                    if (offset == 5) emptyList() else listOf((20 + offset).toDouble()),
                )
            }

        val summary =
            summarizeOvernightHrv(
                previous + SleepNightHrvSamples(firstNight.plusDays(14), listOf(55.0)),
            )

        assertEquals(14, summary.previousSleepNights)
        assertEquals(13, summary.previousNightsWithHrv)
        assertEquals(13, summary.previousSampleCount)
        assertNull(summary.previousMeanMillis)
    }

    @Test
    fun reportsInsufficientHistoryWithoutTreatingMissingNightsAsZero() {
        val date = LocalDate.of(2026, 10, 1)
        val summary =
            summarizeOvernightHrv(
                listOf(
                    SleepNightHrvSamples(date, listOf(40.0, Double.NaN, -1.0)),
                    SleepNightHrvSamples(date.plusDays(1), emptyList()),
                ),
            )

        assertEquals(date.plusDays(1), summary.currentNight)
        assertNull(summary.currentMeanMillis)
        assertEquals(1, summary.previousSleepNights)
        assertEquals(1, summary.previousNightsWithHrv)
        assertNull(summary.previousMeanMillis)
    }

    @Test
    fun arcClampsVisualValuesAndLabelsTheAverageMarker() {
        val meter = overnightHrvMeter(125.0, 50.0)

        assertEquals(HealthWidgetMeterStyle.Arc, meter?.style)
        assertEquals(1f, meter?.segments?.single()?.fraction)
        assertEquals(HealthWidgetMeterColor.Purple, meter?.segments?.single()?.color)
        assertEquals(0.5f, meter?.averageMarkerFraction)
        assertEquals("14-night avg: 50 ms", meter?.averageMarkerLabel)
        assertNull(overnightHrvMeter(Double.NaN, 50.0))
    }
}
