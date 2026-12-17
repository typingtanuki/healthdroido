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
    fun cacheRefreshReplacesOnlySyncedMetricsAndKeepsOtherCachedData() {
        val date = LocalDate.parse("2025-03-04")
        val oldSleep = JournalLine("Sleep: 7h", HealthCategory.Sleep, "Last sleep")
        val oldSteps = JournalLine("Steps: 5000", HealthCategory.Activity, "Steps today")
        val prior =
            JournalDay(
                date,
                listOf(oldSleep, oldSteps),
                sleepMinutes = 420,
                workoutMetrics =
                    listOf(
                        WorkoutMetricObservation("Cycling", "watch", "Power (W)", date, 1, 210.0),
                        WorkoutMetricObservation("Running", "watch", "Speed (m/s)", date, 1, 3.0),
                        WorkoutMetricObservation("Running", "watch", "Running cadence (steps/min)", date, 1, 170.0),
                    ),
                bodyMetrics = listOf(BodyMetricObservation("Weight", 1, 70.0, "watch")),
                vitalMetrics =
                    listOf(
                        JournalVitalSummary(
                            "Heart rate",
                            "bpm",
                            HealthMeasurementSource("watch"),
                            JournalMetricSummary(50.0, 60.0, 70.0),
                            3,
                        ),
                    ),
            )
        val incoming =
            JournalDay(
                date,
                listOf(JournalLine("Sleep: 8h", HealthCategory.Sleep, "Last sleep")),
                sleepMinutes = 480,
                workoutMetrics =
                    listOf(
                        WorkoutMetricObservation("Cycling", "watch", "Power (W)", date, 2, 215.0),
                        WorkoutMetricObservation("Running", "watch", "Speed (m/s)", date, 2, 3.2),
                        WorkoutMetricObservation("Running", "watch", "Running cadence (steps/min)", date, 2, 175.0),
                    ),
                bodyMetrics = listOf(BodyMetricObservation("Weight", 2, 69.0, "watch")),
                vitalMetrics =
                    listOf(
                        JournalVitalSummary(
                            "Heart rate",
                            "bpm",
                            HealthMeasurementSource("watch"),
                            JournalMetricSummary(51.0, 61.0, 71.0),
                            4,
                        ),
                    ),
            )

        val refreshed =
            mergeCachedJournalDay(
                prior,
                incoming,
                setOf("Last sleep", "Workout power", "Workout speed", "Running cadence", "Weight", "Heart rate"),
            )

        assertEquals(listOf("Steps: 5000", "Sleep: 8h"), refreshed.lines.map { it.text })
        assertEquals(480, refreshed.sleepMinutes)
        assertEquals(420, mergeCachedJournalDay(prior, incoming, emptySet()).sleepMinutes)
        assertEquals(
            mapOf("Power (W)" to 215.0, "Speed (m/s)" to 3.2, "Running cadence (steps/min)" to 175.0),
            refreshed.workoutMetrics.associate { it.metric to it.value },
        )
        assertEquals(
            mapOf("Power (W)" to 210.0, "Speed (m/s)" to 3.0, "Running cadence (steps/min)" to 170.0),
            mergeCachedJournalDay(prior, incoming, emptySet()).workoutMetrics.associate { it.metric to it.value },
        )
        assertEquals(69.0, refreshed.bodyMetrics.single().value)
        assertEquals(70.0, mergeCachedJournalDay(prior, incoming, emptySet()).bodyMetrics.single().value)
        assertEquals(
            61.0,
            refreshed.vitalMetrics
                .single()
                .summary.average,
        )
        assertEquals(
            60.0,
            mergeCachedJournalDay(prior, incoming, emptySet())
                .vitalMetrics
                .single()
                .summary.average,
        )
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
        val entry =
            MedicationEntry(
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
        val afterScheduleEdit =
            journalMedicationDoseOccurrences(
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
        val entry =
            MedicationEntry(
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
