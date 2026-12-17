package com.github.typingtanuki.healthdroido

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

class VitalHistoryTest {
    @Test
    fun historyKeepsEveryReadingAndLeavesMissingDatesEmpty() {
        val today = LocalDate.parse("2026-10-19")
        val first = VitalMeasurement(Instant.parse("2026-10-17T08:00:00Z"), "0.0 mmol/L", "Source A")
        val later = VitalMeasurement(Instant.parse("2026-10-17T12:00:00Z"), "5.2 mmol/L", "Source B")
        val days =
            vitalMeasurementHistory(
                listOf(later, first),
                today,
                3,
                ZoneId.of("UTC"),
            )

        assertEquals(listOf(today.minusDays(2), today.minusDays(1), today), days.map { it.date })
        assertEquals(listOf(first, later), days.first().measurements)
        assertEquals(emptyList(), days[1].measurements)
        assertEquals(emptyList(), days[2].measurements)
    }

    @Test
    fun historyBucketsMeasurementsByLocalDate() {
        val date = LocalDate.parse("2026-10-19")
        val reading = VitalMeasurement(Instant.parse("2026-10-19T02:00:00Z"), "120/80 mmHg", "Source")

        val days = vitalMeasurementHistory(listOf(reading), date, 2, ZoneId.of("America/Los_Angeles"))

        assertEquals(date.minusDays(1), days.first().date)
        assertEquals(listOf(reading), days.first().measurements)
        assertEquals(emptyList(), days.last().measurements)
    }
}
