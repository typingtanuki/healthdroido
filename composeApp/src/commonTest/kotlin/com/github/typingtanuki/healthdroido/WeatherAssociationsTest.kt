package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WeatherAssociationsTest {
    @Test
    fun comparesIndependentTemperatureGroupsOnlyWithAdequateCoverage() {
        val firstDay = LocalDate.of(2026, 1, 1)
        val observations =
            (0 until 14).map { index ->
                WeatherSleepObservation(
                    firstDay.plusDays(index.toLong()),
                    if (index < 7) 10.0 else 20.0,
                    if (index < 7) 8.0 else 6.0,
                )
            }

        val result = summarizeWeatherSleepAssociation(observations, recordedNights = 20)

        assertEquals(14, result?.pairedNights)
        assertEquals(20, result?.recordedNights)
        assertEquals(8.0, result?.cooler?.meanSleepHours)
        assertEquals(6.0, result?.warmer?.meanSleepHours)
        assertEquals(7, result?.cooler?.nights)
        assertEquals(7, result?.warmer?.nights)
    }

    @Test
    fun suppressesSparseUnevenDuplicateAndTiedComparisons() {
        val firstDay = LocalDate.of(2026, 1, 1)
        val observations =
            (0 until 14).map { index ->
                WeatherSleepObservation(firstDay.plusDays(index.toLong()), index.toDouble(), 7.0)
            }

        assertNull(summarizeWeatherSleepAssociation(observations.take(13), recordedNights = 20))
        assertNull(summarizeWeatherSleepAssociation(observations, recordedNights = 30))
        assertNull(summarizeWeatherSleepAssociation(observations + observations.first(), recordedNights = 20))
        assertNull(
            summarizeWeatherSleepAssociation(observations.map { it.copy(temperatureC = 10.0) }, recordedNights = 20),
        )
    }

    @Test
    fun matchesOnlyAtLeastThreeFiniteSamplesInThePrior24Hours() {
        val sleepStart = 100_000_000L
        val samples =
            listOf(
                TimedTemperatureSample(sleepStart - 86_400_000L, 5.0),
                TimedTemperatureSample(sleepStart - 12_000L, 10.0),
                TimedTemperatureSample(sleepStart - 6_000L, 14.0),
                TimedTemperatureSample(sleepStart - 1L, 16.0),
                TimedTemperatureSample(sleepStart, 100.0),
                TimedTemperatureSample(sleepStart + 1L, 100.0),
            )

        assertEquals(11.25, meanTemperatureBeforeSleep(sleepStart, samples))
        assertNull(meanTemperatureBeforeSleep(sleepStart, samples.take(2)))
        assertNull(meanTemperatureBeforeSleep(sleepStart, samples.filter { it.timeMillis >= sleepStart }))
        assertNull(meanTemperatureBeforeSleep(sleepStart, listOf(samples[1], samples[1], samples[1])))
    }
}
