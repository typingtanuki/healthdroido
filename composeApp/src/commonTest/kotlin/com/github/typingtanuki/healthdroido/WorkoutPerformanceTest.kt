package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WorkoutPerformanceTest {
    @Test
    fun comparesLatestOnlyWithThreeEarlierSessionsOfSameTypeAndSource() {
        val start = LocalDate.parse("2026-01-01")
        val observations = (0..3).map { index ->
            WorkoutMetricObservation("Cycling", "watch", "Power", start.plusDays(index.toLong()), index.toLong() * 1000L, 100.0 + index)
        } + listOf(
            WorkoutMetricObservation("Running", "watch", "Power", start.plusDays(4), 4000, 400.0),
            WorkoutMetricObservation("Cycling", "phone", "Power", start.plusDays(5), 5000, 500.0),
        )

        val comparison = compareWorkoutMetrics(observations).single()

        assertEquals("Cycling", comparison.activity)
        assertEquals("watch", comparison.source)
        assertEquals(103.0, comparison.value)
        assertEquals(101.0, comparison.baseline)
        assertEquals(3, comparison.baselineSessions)
    }

    @Test
    fun requiresFourDistinctSessionStartsAndIgnoresNonFiniteValues() {
        val date = LocalDate.parse("2026-01-01")
        val entries = (0..2).map { index ->
            WorkoutMetricObservation("Cycling", "watch", "Power", date.plusDays(index.toLong()), index * 1000L, 100.0)
        }

        assertNull(compareWorkoutMetrics(entries + entries.last().copy(sessionStartMillis = 2000)).singleOrNull())
        assertNull(compareWorkoutMetrics(entries + entries.last().copy(date = date.plusDays(3), sessionStartMillis = 3000, value = Double.NaN)).singleOrNull())
    }
}
