package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ScreenTimeSleepTest {
    @Test
    fun comparesMedianScreenTimeGroupsWhenPairedCoverageIsAdequate() {
        val first = LocalDate.parse("2026-09-01")
        val screenTime = (0 until 20).associate { first.plusDays(it.toLong()) to (it + 1L) * 60 * 60_000 }
        val sleep = (0 until 20).associate { first.plusDays(it.toLong()) to (420L + it) }

        val comparison = compareScreenTimeAndSleep(screenTime, sleep)

        assertEquals(20, comparison.pairedDays)
        assertEquals(20, comparison.screenTimeDays)
        assertEquals(20, comparison.recordedSleepNights)
        assertEquals(10, comparison.lowerScreenTime?.days)
        assertEquals(10, comparison.higherScreenTime?.days)
        assertEquals(5.5 * 60 * 60_000, comparison.lowerScreenTime?.meanScreenTimeMillis)
        assertEquals(7.0 + 14.5 / 60.0, comparison.higherScreenTime!!.meanSleepHours, 1e-9)
        assertEquals(first, comparison.firstDate)
        assertEquals(first.plusDays(19), comparison.lastDate)
    }

    @Test
    fun requiresPairedDaysToCoverAtLeastHalfOfTheLargerDataset() {
        val first = LocalDate.parse("2026-09-01")
        val screenTime = (0 until 30).associate { first.plusDays(it.toLong()) to (it + 1L) * 60_000 }
        val sleep = (0 until 14).associate { first.plusDays(it.toLong()) to 420L }

        val comparison = compareScreenTimeAndSleep(screenTime, sleep)

        assertEquals(30, comparison.screenTimeDays)
        assertEquals(14, comparison.recordedSleepNights)
        assertEquals(14, comparison.pairedDays)
        assertNull(comparison.lowerScreenTime)
    }

    @Test
    fun leavesSparseCoverageOrUntieredTimesUncompared() {
        val first = LocalDate.parse("2026-09-01")
        val sparse = (0 until 13).associate { first.plusDays(it.toLong()) to 60_000L }
        val sleep = sparse.mapValues { 420L }
        val noVariation = (0 until 20).associate { first.plusDays(it.toLong()) to 60_000L }

        assertNull(compareScreenTimeAndSleep(sparse, sleep).lowerScreenTime)
        assertNull(compareScreenTimeAndSleep(noVariation, noVariation.mapValues { 420L }).higherScreenTime)
    }
}
