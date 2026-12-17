package com.github.typingtanuki.healthdroido

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class HealthDataQualityTest {
    private val source = HealthMeasurementSource("watch.app", deviceModel = "Watch A", recordingMethod = 1)
    private val zone = ZoneId.of("America/Los_Angeles")
    private val date = LocalDate.parse("2026-11-01")

    private fun observation(
        day: LocalDate,
        hour: Int,
        value: Double,
        source: HealthMeasurementSource = this.source,
    ) = HealthInsightObservation(day.atTime(hour, 0).atZone(zone).toInstant(), value, source)

    @Test
    fun comparesEquallyWeightedLocalDayMeansAgainstOneMatchingSource() {
        val baseline =
            (1L..7L).flatMap { offset ->
                val day = date.minusDays(offset)
                listOf(observation(day, 7, offset.toDouble()), observation(day, 9, offset * 3.0))
            }
        val today = listOf(observation(date, 7, 10.0), observation(date, 9, 12.0))
        val result = compareHealthInsightBaseline(baseline + today, date, 7, 7, zone)
        assertEquals(HealthInsightAvailability.Available, result.availability)
        assertEquals(11.0, result.current)
        assertEquals(8.0, result.baselineMedian)
        assertEquals(7, result.baselineDays)
        assertEquals(2, result.currentSampleCount)
    }

    @Test
    fun duplicateLateArrivingSamplesAndDaylightSavingChangesDoNotInventDays() {
        val sample = observation(LocalDate.parse("2026-10-24"), 23, 5.0)
        val lateArrival = sample.copy(recordModifiedAt = Instant.parse("2026-10-26T15:00:00Z"))
        val coverage =
            healthInsightCoverage(
                available = true,
                hasPermission = true,
                observations = listOf(sample, sample, lateArrival),
                now = Instant.parse("2026-10-27T20:00:00Z"),
                maxAge = Duration.ofDays(2),
                minimumMeasuredDates = 1,
                zone = zone,
            )

        assertEquals(HealthInsightAvailability.Stale, coverage.availability)
        assertEquals(1, coverage.recordCount)
        assertEquals(1, coverage.measuredDates)
        assertEquals(sample.measuredAt, coverage.lastMeasuredAt)
        assertEquals(lateArrival.recordModifiedAt, coverage.lastRecordModifiedAt)
    }

    @Test
    fun recentHealthConnectPermissionDenialAndStaleMeasurementsRemainDistinct() {
        val reading = observation(date, 8, 0.0)
        val now = Instant.parse("2026-11-02T20:00:00Z")

        fun state(
            available: Boolean = true,
            permission: Boolean = true,
            values: List<HealthInsightObservation> = listOf(reading),
        ) = healthInsightCoverage(available, permission, values, now, Duration.ofHours(12), zone = zone).availability

        assertEquals(HealthInsightAvailability.Unavailable, state(available = false))
        assertEquals(HealthInsightAvailability.PermissionDenied, state(permission = false))
        assertEquals(HealthInsightAvailability.NoRecords, state(values = emptyList()))
        assertEquals(HealthInsightAvailability.Stale, state())
        assertEquals(
            HealthInsightAvailability.Available,
            state(values = listOf(reading.copy(measuredAt = now.minusSeconds(60)))),
        )
        assertEquals(0.0, reading.value)
    }

    @Test
    fun mixedSourcesAndKnownDeviceMethodChangesNeverShareABaseline() {
        val baseline = (1L..7L).map { offset -> observation(date.minusDays(offset), 8, offset.toDouble()) }
        val mixedCurrent =
            listOf(
                observation(date, 7, 10.0),
                observation(
                    date,
                    9,
                    14.0,
                    HealthMeasurementSource("watch.app", deviceModel = "Watch B", recordingMethod = 1),
                ),
            )
        val mixed = compareHealthInsightBaseline(baseline + mixedCurrent, date, 7, 7, zone)
        assertEquals(HealthInsightAvailability.MixedSources, mixed.availability)
        assertNull(mixed.current)
        assertNull(mixed.baselineMedian)

        val differentDeviceDate = date.minusDays(1)
        val differentMethodDate = date.minusDays(2)
        val differentSiteDate = date.minusDays(3)
        val changedSourceHistory =
            baseline.filterNot { sample ->
                sample.measuredAt.atZone(zone).toLocalDate() in
                    setOf(differentDeviceDate, differentMethodDate, differentSiteDate)
            } +
                listOf(
                    observation(differentDeviceDate, 8, 40.0, source.copy(deviceModel = "Watch B")),
                    observation(differentMethodDate, 8, 50.0, source.copy(recordingMethod = 2)),
                    observation(differentSiteDate, 8, 60.0, source.copy(measurementSite = "right wrist")),
                    observation(date, 8, 80.0),
                )
        val result = compareHealthInsightBaseline(changedSourceHistory, date, 7, 7, zone)
        assertEquals(HealthInsightAvailability.InsufficientCoverage, result.availability, result.toString())
        assertEquals(4, result.baselineDays)
        assertNotNull(result.lastMeasuredAt)
    }

    @Test
    fun currentReadingsAreExcludedFromTheHistoricalMedianAndNoReadingIsNotAZero() {
        val data =
            (1L..6L)
                .map { offset -> observation(date.minusDays(offset), 8, offset.toDouble()) }
                .plus(observation(date, 8, 100.0))
        val tooSparse = compareHealthInsightBaseline(data, date, 7, 7, zone)
        assertEquals(HealthInsightAvailability.InsufficientCoverage, tooSparse.availability)
        assertEquals(6, tooSparse.baselineDays)
        assertNull(tooSparse.baselineMedian)

        val absent = compareHealthInsightBaseline(emptyList(), date, 7, 1, zone)
        assertEquals(HealthInsightAvailability.NoRecords, absent.availability)
        assertNull(absent.current)
        assertNull(absent.baselineMedian)
    }
}
