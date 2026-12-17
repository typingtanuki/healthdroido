package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class LoggedHealthSummariesTest {
    @Test
    fun sumsFiniteNonnegativeLoggedValuesAndDoesNotFillMissingDates() {
        val firstDate = LocalDate.parse("2026-10-01")
        val totals =
            sumLoggedDailyAmounts(
                firstDate,
                3,
                listOf(
                    LoggedDailyAmount(firstDate, 0.5),
                    LoggedDailyAmount(firstDate, 0.25),
                    LoggedDailyAmount(firstDate.plusDays(2), 1.0),
                    LoggedDailyAmount(firstDate.plusDays(1), 0.0),
                    LoggedDailyAmount(firstDate.plusDays(1), Double.NaN),
                    LoggedDailyAmount(firstDate.minusDays(1), 2.0),
                    LoggedDailyAmount(firstDate.plusDays(3), 2.0),
                ),
            )

        assertEquals(mapOf(firstDate to 0.75, firstDate.plusDays(1) to 0.0, firstDate.plusDays(2) to 1.0), totals)
    }

    @Test
    fun timeBinsKeepBoundaryRecordsWholeAndRejectStraddlingIntervals() {
        val zone = java.time.ZoneId.of("UTC")
        val day = LocalDate.parse("2026-10-01")
        val midnight = day.atStartOfDay(zone).toInstant()

        assertEquals(
            0,
            loggedTimeBin(midnight.plusSeconds(5 * 3600L), midnight.plusSeconds(6 * 3600L), zone),
        )
        assertEquals(
            1,
            loggedTimeBin(midnight.plusSeconds(6 * 3600L), midnight.plusSeconds(6 * 3600L), zone),
        )
        assertEquals(
            null,
            loggedTimeBin(midnight.plusSeconds(5 * 3600L + 59 * 60L), midnight.plusSeconds(6 * 3600L + 60), zone),
        )
        assertEquals(
            null,
            loggedTimeBin(
                midnight.plusSeconds(23 * 3600L + 50 * 60L),
                midnight.plusSeconds(24 * 3600L + 10 * 60L),
                zone,
            ),
        )
    }

    @Test
    fun caffeineSleepComparisonUsesOnlyUnambiguousLoggedTimingGroups() {
        val zone = java.time.ZoneId.of("UTC")
        val firstDate = LocalDate.parse("2026-10-01")
        val sleep =
            (0..11).map { index ->
                val start = firstDate.plusDays(index.toLong()).atTime(23, 0).toInstant(java.time.ZoneOffset.UTC)
                LoggedSleepInterval("sleep-source", start, start.plusSeconds(if (index < 5) 7 * 3600L else 6 * 3600L))
            }
        val caffeine =
            (0..9).map { index ->
                val start = sleep[index].start
                val offset = if (index < 5) 6 * 3600L else 2 * 3600L
                val eventStart = start.minusSeconds(offset)
                LoggedCaffeineInterval("nutrition-source", eventStart, eventStart.plusSeconds(15 * 60L), 50.0)
            } +
                listOf(
                    LoggedCaffeineInterval(
                        "nutrition-source",
                        sleep[10].start.minusSeconds(6 * 3600L),
                        sleep[10].start.minusSeconds(5 * 3600L + 45 * 60L),
                        50.0,
                    ),
                    LoggedCaffeineInterval(
                        "nutrition-source",
                        sleep[10].start.minusSeconds(4 * 3600L + 30 * 60L),
                        sleep[10].start.minusSeconds(3 * 3600L + 30 * 60L),
                        50.0,
                    ),
                    LoggedCaffeineInterval(
                        "nutrition-source",
                        sleep[11].start.minusSeconds(9 * 3600L),
                        sleep[11].start.minusSeconds(7 * 3600L),
                        50.0,
                    ),
                )

        val comparison = compareLoggedCaffeineTimingWithSleep(caffeine, sleep, firstDate, 12, zone).single()

        assertEquals(5, comparison.earlierNights)
        assertEquals(420.0, comparison.earlierMeanSleepMinutes)
        assertEquals(5, comparison.laterNights)
        assertEquals(360.0, comparison.laterMeanSleepMinutes)
        assertEquals(emptyList(), compareLoggedCaffeineTimingWithSleep(caffeine, sleep.take(9), firstDate, 12, zone))

        val partialSummary =
            summarizeLoggedCaffeineTimingWithSleep(
                caffeine.take(4) + caffeine.drop(5).take(4),
                sleep,
                firstDate,
                12,
                zone,
            )
        assertEquals(emptyList(), partialSummary.comparisons)
        assertEquals(4, partialSummary.sourcePairCoverage.single().earlierNights)
        assertEquals(4, partialSummary.sourcePairCoverage.single().laterNights)
    }
}
