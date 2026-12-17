package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PersonalBaselineComparisonTest {
    @Test
    fun personalBaselinesRespectPermissionCurrentValueAndSevenDayCoverage() {
        val firstDay = LocalDate.of(2026, 9, 1)
        val sparse = (0 until 6).associate { firstDay.plusDays(it.toLong()) to (60.0 + it) }

        assertEquals(
            BaselineUnavailableReason.PermissionDenied,
            compareWithPersonalBaseline(false, 70.0, sparse).unavailableReason,
        )
        assertEquals(
            BaselineUnavailableReason.CurrentMissing,
            compareWithPersonalBaseline(
                true,
                null,
                (0 until 30).associate {
                    firstDay.plusDays(it.toLong()) to 60.0
                },
            ).unavailableReason,
        )
        assertEquals(
            BaselineUnavailableReason.InsufficientBaseline,
            compareWithPersonalBaseline(true, 70.0, sparse).unavailableReason,
        )
    }

    @Test
    fun ignoresZeroAndInvalidMeasurementsAndUsesMedianOfDistinctBaselineDays() {
        val firstDay = LocalDate.of(2026, 9, 1)
        val baseline = (0 until 30).associate { firstDay.plusDays(it.toLong()) to (it + 1.0) }.toMutableMap()
        baseline[firstDay.plusDays(30)] = 0.0
        baseline[firstDay.plusDays(31)] = Double.NaN

        val result = compareWithPersonalBaseline(true, 35.0, baseline)

        assertEquals(PersonalBaselineComparison(35.0, 15.5, 30), result.comparison)
        assertNull(result.unavailableReason)
        assertEquals(
            BaselineUnavailableReason.CurrentMissing,
            compareWithPersonalBaseline(true, Double.POSITIVE_INFINITY, baseline).unavailableReason,
        )
    }

    @Test
    fun sleepWindowsAverageRecordedNightsAndKeepMissingNightsOutOfTheMean() {
        val comparison =
            compareSleepWindows(
                true,
                listOf(6.0, null, 8.0, 0.0, Double.NaN, null, null),
                listOf(5.0, 7.0, 9.0, null, null, null, null),
            )

        assertEquals(SleepWindowMean(7.0, 2), comparison.recent)
        assertEquals(SleepWindowMean(7.0, 3), comparison.previous)
        assertNull(comparison.unavailableReason)
    }

    @Test
    fun sleepComparisonRequiresPermissionAndRecordedNightsInBothWindows() {
        assertEquals(
            BaselineUnavailableReason.PermissionDenied,
            compareSleepWindows(false, listOf(8.0), listOf(7.0)).unavailableReason,
        )
        val missing = compareSleepWindows(true, listOf(0.0, Double.NaN), listOf(7.0))
        assertNull(missing.recent)
        assertEquals(SleepWindowMean(7.0, 1), missing.previous)
        assertEquals(BaselineUnavailableReason.MissingSleepWindow, missing.unavailableReason)
    }
}
