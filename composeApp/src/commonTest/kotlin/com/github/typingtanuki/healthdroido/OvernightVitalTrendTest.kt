package com.github.typingtanuki.healthdroido

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

class OvernightVitalTrendTest {
    private val source = HealthMeasurementSource("watch.app", deviceModel = "Watch A", recordingMethod = 1)

    @Test
    fun aggregatesUniqueSamplesOnlyInsideSleepAndKeepsLatestMeasurementTime() {
        val night = LocalDate.parse("2026-11-01")
        val start = Instant.parse("2026-11-02T05:00:00Z")
        val end = start.plusSeconds(600)
        val intervals =
            listOf(
                OvernightVitalSleepInterval(night, start, end),
                OvernightVitalSleepInterval(night, start, end),
            )
        val inside = HealthInsightObservation(start, 60.0, source, Instant.parse("2026-11-03T00:00:00Z"))
        val latest = start.plusSeconds(360)
        val readings =
            listOf(
                inside,
                inside,
                HealthInsightObservation(start.plusSeconds(60), 60.0, source),
                HealthInsightObservation(latest, 120.0, source),
                HealthInsightObservation(end, 100.0, source),
            )

        val result = overnightVitalNightMeans(intervals, readings).single()

        assertEquals(night, result.night)
        assertEquals(90.0, result.value)
        assertEquals(3, result.sampleCount)
        assertEquals(latest, result.measuredAt)
        assertEquals(inside.recordModifiedAt, result.recordModifiedAt)
    }

    @Test
    fun overlappingSleepIntervalsAssignEachSampleToOneNightAndSourcesStaySeparate() {
        val firstNight = LocalDate.parse("2026-11-01")
        val secondNight = firstNight.plusDays(1)
        val start = Instant.parse("2026-11-02T00:00:00Z")
        val laterStart = start.plusSeconds(2)
        val sampleTime = start.plusSeconds(3)
        val otherSource = source.copy(deviceModel = "Ring B")

        val result =
            overnightVitalNightMeans(
                listOf(
                    OvernightVitalSleepInterval(firstNight, start, start.plusSeconds(5)),
                    OvernightVitalSleepInterval(secondNight, laterStart, start.plusSeconds(7)),
                ),
                listOf(
                    HealthInsightObservation(sampleTime, 60.0, source),
                    HealthInsightObservation(sampleTime, 70.0, otherSource),
                ),
            )

        assertEquals(listOf(secondNight to otherSource, secondNight to source), result.map { it.night to it.source })
        assertEquals(listOf(1, 1), result.map { it.sampleCount })
    }

    @Test
    fun overnightDateOverridesTimestampDateForCoverageAndBaseline() {
        val zone = ZoneId.of("America/Los_Angeles")
        val currentNight = LocalDate.parse("2026-11-01")
        val nightMeans =
            (0L..7L).map { offset ->
                val night = currentNight.minusDays(offset)
                OvernightVitalNightMean(
                    night = night,
                    value = 40.0 + offset,
                    sampleCount = 3,
                    measuredAt =
                        night
                            .plusDays(1)
                            .atTime(2, 0)
                            .atZone(zone)
                            .toInstant(),
                    source = source,
                    recordModifiedAt = null,
                ).asInsightObservation()
            }

        val baseline = compareHealthInsightBaseline(nightMeans, currentNight, 7, 7, zone)
        val coverage =
            healthInsightCoverage(
                available = true,
                hasPermission = true,
                observations = nightMeans,
                now = Instant.parse("2026-11-02T12:00:00Z"),
                maxAge = java.time.Duration.ofDays(2),
                zone = zone,
            )

        assertEquals(HealthInsightAvailability.Available, baseline.availability)
        assertEquals(40.0, baseline.current)
        assertEquals(44.0, baseline.baselineMedian)
        assertEquals(7, baseline.baselineDays)
        assertEquals(8, coverage.measuredDates)
    }
}
