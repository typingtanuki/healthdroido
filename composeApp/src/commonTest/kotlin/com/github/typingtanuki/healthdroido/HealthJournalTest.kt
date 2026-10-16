package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HealthJournalTest {
    @Test
    fun dayPartsCoverEveryLocalHourAtTheirBoundaries() {
        assertEquals(JournalPeriod.Night, journalPeriod(LocalTime.MIDNIGHT))
        assertEquals(JournalPeriod.Night, journalPeriod(LocalTime.of(5, 59)))
        assertEquals(JournalPeriod.Morning, journalPeriod(LocalTime.of(6, 0)))
        assertEquals(JournalPeriod.Morning, journalPeriod(LocalTime.of(11, 59)))
        assertEquals(JournalPeriod.Midday, journalPeriod(LocalTime.NOON))
        assertEquals(JournalPeriod.Midday, journalPeriod(LocalTime.of(14, 59)))
        assertEquals(JournalPeriod.Afternoon, journalPeriod(LocalTime.of(15, 0)))
        assertEquals(JournalPeriod.Afternoon, journalPeriod(LocalTime.of(19, 59)))
        assertEquals(JournalPeriod.Night, journalPeriod(LocalTime.of(20, 0)))
    }

    @Test
    fun weekDatesAreNewestFirstAndNightHandlesDstDay() {
        val week = journalWeekDates(LocalDate.parse("2025-03-03"))
        assertEquals(LocalDate.parse("2025-03-09"), week.first())
        assertEquals(LocalDate.parse("2025-03-03"), week.last())
        val night = journalPeriodIntervals(LocalDate.parse("2025-03-09"), JournalPeriod.Night, ZoneId.of("America/New_York"))
        assertEquals(2, night.size)
        assertEquals(9 * 60 * 60, night.sumOf { java.time.Duration.between(it.first, it.second).seconds })
    }

    @Test
    fun sleepIsAllocatedToLocalPartsWithoutDoubleCountingOverlaps() {
        val date = LocalDate.parse("2025-03-04")
        val zone = ZoneId.of("UTC")
        val sessions = listOf(
            java.time.Instant.parse("2025-03-04T00:30:00Z") to java.time.Instant.parse("2025-03-04T02:00:00Z"),
            java.time.Instant.parse("2025-03-04T01:00:00Z") to java.time.Instant.parse("2025-03-04T03:00:00Z"),
            java.time.Instant.parse("2025-03-04T20:00:00Z") to java.time.Instant.parse("2025-03-04T21:30:00Z"),
        )
        assertEquals(240, journalSleepMinutes(sessions, date, JournalPeriod.Night, zone))
        assertEquals(0, journalSleepMinutes(sessions, date, JournalPeriod.Morning, zone))
    }

    @Test
    fun metricFormattingUsesOneUnitAndFutureDatesAreIdentified() {
        val today = LocalDate.parse("2026-10-15")
        val summary = JournalMetricSummary(46.0, 55.0, 77.0)
        assertEquals("Heart rate: 46/55/77 bpm", formatJournalMetricRange("Heart rate", summary, "bpm"))
        assertEquals("Oxygen saturation: 46/55/77%", formatJournalMetricRange("Oxygen saturation", summary, "%"))
        assertEquals(true, isFutureJournalDate(today.plusDays(1), today))
        assertEquals(false, isFutureJournalDate(today, today))
    }

    @Test
    fun measurementSummaryUsesOnlyFiniteRecordedSamples() {
        assertEquals(null, summarizeJournalMeasurements(listOf(Double.NaN, Double.POSITIVE_INFINITY)))
        val summary = summarizeJournalMeasurements(listOf(3.0, Double.NaN, 9.0))!!
        assertEquals(3.0, summary.minimum)
        assertEquals(6.0, summary.average)
        assertEquals(9.0, summary.maximum)
        assertNull(summarizeJournalMeasurements(emptyList()))
    }

    @Test
    fun journalValueResolvesOnlyItsMatchingDashboardDetail() {
        val widget = HealthCategory.Vitals to HealthWidget("Heart rate", "72 bpm", null, true)
        val line = JournalLine("Heart rate · min / avg / max", HealthCategory.Vitals, "Heart rate")
        assertEquals(widget, journalDetailWidget(listOf(widget), line))
        assertNull(journalDetailWidget(listOf(widget), line.copy(category = HealthCategory.Body)))
        assertNull(journalDetailWidget(listOf(widget), JournalLine("Activity summary")))
    }

    @Test
    fun journalIncludesOnlyScheduledOccurrencesOnEligibleDates() {
        val entry = MedicationEntry(
            id = "med",
            name = "Medicine",
            amount = null,
            unit = null,
            directions = "take as directed",
            dispensedOn = null,
            pharmacy = null,
            useStatus = MedicationUseStatus.Current,
            reminderPlan = MedicationReminderPlan("2025-03-03", "2025-03-05", listOf("08:00", "20:00")),
        )
        assertEquals(listOf("08:00", "20:00"), journalMedicationOccurrences(entry, LocalDate.parse("2025-03-04")))
        assertEquals(emptyList(), journalMedicationOccurrences(entry, LocalDate.parse("2025-03-06")))
        assertEquals(emptyList(), journalMedicationOccurrences(entry.copy(remindersPaused = true), LocalDate.parse("2025-03-04")))
    }
}
