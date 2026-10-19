package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HealthJournalTest {
    @Test
    fun journalDaysAreLocalCalendarDaysWithHourlySparklineSlices() {
        val date = LocalDate.parse("2025-03-04")
        val slices = journalTimeSlices(date, ZoneId.of("UTC"))
        assertEquals(24, slices.size)
        assertEquals(date.atStartOfDay(ZoneId.of("UTC")).toInstant(), slices.first().first)
        assertEquals(date.plusDays(1).atStartOfDay(ZoneId.of("UTC")).toInstant(), slices.last().second)
        assertEquals(LocalDate.parse("2025-03-09"), journalWeekDates(LocalDate.parse("2025-03-03")).first())
        assertEquals(LocalDate.parse("2025-03-03"), journalWeekDates(LocalDate.parse("2025-03-03")).last())
    }

    @Test
    fun journalDaySlicesFollowDaylightSavingChangesAndPreserveGaps() {
        val zone = ZoneId.of("America/New_York")
        assertEquals(23, journalTimeSlices(LocalDate.parse("2025-03-09"), zone).size)
        assertEquals(25, journalTimeSlices(LocalDate.parse("2025-11-02"), zone).size)
        val first = JournalSparklinePoint(1.0, 1.0, 1.0)
        val last = JournalSparklinePoint(3.0, 3.0, 3.0)
        assertEquals(listOf(first, null, last), journalSparklineValues(listOf(first, null, last)))
        assertNull(journalSparklineValues(listOf(first, null)))
    }

    @Test
    fun cumulativeActivitySparklinesStartAtZeroAndCarryValuesAcrossMissingBins() {
        val points = journalCumulativeSparkline(listOf(null, 120.0, null, 45.0))!!
        assertEquals(listOf(0.0, 120.0, 120.0, 165.0), points.map { it.average })
        assertEquals(null, journalCumulativeSparkline(listOf(null, null)))
        assertEquals(listOf(0.0, 0.0, 2.0), journalCumulativeSparkline(listOf(null, -3.0, 2.0))?.map { it.average })
    }

    @Test
    fun earlyMorningNightDateAnchorRemainsAvailableForSleepSummaries() {
        val date = LocalDate.parse("2025-03-04")
        assertEquals(date.minusDays(1), journalBucketDate(date, LocalTime.of(5, 59)))
        assertEquals(date, journalBucketDate(date, LocalTime.of(6, 0)))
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
    fun journalKeepsDoseStatusesSeparateFromReminderSchedulesAndShowsCorrections() {
        val date = LocalDate.parse("2025-03-04")
        val entry = MedicationEntry(
            id = "med",
            name = "Medicine",
            amount = null,
            unit = null,
            directions = null,
            dispensedOn = null,
            pharmacy = null,
            useStatus = MedicationUseStatus.Current,
            reminderPlan = MedicationReminderPlan("2025-03-03", "2025-03-05", listOf("08:00", "20:00")),
            doseEvents = listOf(MedicationDoseEvent(date.toString(), "08:00", MedicationDoseStatus.Taken)),
        )

        val occurrences = journalMedicationDoseOccurrences(entry, date)

        assertEquals(listOf("08:00", "20:00"), occurrences.map { it.time })
        assertEquals(
            listOf(MedicationDoseStatus.Taken, MedicationDoseStatus.Unconfirmed),
            occurrences.map { it.status },
        )
        assertEquals(listOf(true, false), occurrences.map { it.recorded })
        assertTrue(occurrences.all { it.scheduled })
        val afterScheduleEdit = journalMedicationDoseOccurrences(
            entry.copy(reminderPlan = MedicationReminderPlan("2025-03-04", "2025-03-05", listOf("09:00"))),
            date,
        )
        assertEquals(listOf("08:00", "09:00"), afterScheduleEdit.map { it.time })
        assertEquals(listOf(false, true), afterScheduleEdit.map { it.scheduled })
        val afterScheduleStop = journalMedicationDoseOccurrences(entry.copy(reminderPlan = null), date)
        assertEquals(listOf("08:00"), afterScheduleStop.map { it.time })
        assertFalse(afterScheduleStop.single().scheduled)
        assertTrue(afterScheduleStop.single().recorded)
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
        val today = LocalDate.parse("2025-03-04")
        assertEquals(listOf("08:00", "20:00"), journalMedicationOccurrences(entry, today, today))
        assertEquals(emptyList(), journalMedicationOccurrences(entry, LocalDate.parse("2025-03-06"), today))
        assertEquals(
            listOf("08:00", "20:00"),
            journalMedicationOccurrences(entry.copy(remindersPaused = true), today, today),
        )
        assertEquals(
            emptyList(),
            journalMedicationOccurrences(entry.copy(remindersPaused = true), today.plusDays(1), today),
        )
    }
}
