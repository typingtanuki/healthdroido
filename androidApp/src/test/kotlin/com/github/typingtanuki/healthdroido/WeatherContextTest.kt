package com.github.typingtanuki.healthdroido

import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WeatherContextTest {
    @Test
    fun reportsTrendsAndPressureSourceOnlyForSamplesInActivityWindow() {
        val samples =
            listOf(
                WeatherSample(1_000, 40.123, -73.987, 12.0, 1001.0, true, 1, true),
                WeatherSample(2_000, 40.123, -73.987, 15.0, 999.0, false, 3, true),
                WeatherSample(3_000, 40.123, -73.987, 40.0, 900.0, false, 95, true),
            )

        val summary = WeatherContextStore.summarizeWeatherSamples(samples, 1_000, 2_000)

        assertContains(summary, "Open-Meteo modeled")
        assertContains(summary, "2 hourly samples")
        assertContains(summary, "12.0→15.0 °C")
        assertContains(summary, "999.0 hPa")
        assertContains(summary, "mixed device/model sources")
        assertFalse(summary.contains("40.0"))
    }

    @Test
    fun weatherWidgetsShowRecentConditionsAndGapsAcrossTheLast24Hours() {
        val now = 100 * 60 * 60_000L
        val widgets =
            weatherWidgets(
                listOf(
                    WeatherSample(now - 30 * 60 * 60_000L, 40.0, -73.0, 1.0, 900.0, false, 3, true),
                    WeatherSample(now - 23 * 60 * 60_000L, 40.0, -73.0, 12.0, 1002.0, true, 1, true),
                    WeatherSample(now - 60 * 60_000L, 40.0, -73.0, 15.0, 998.0, false, 3, true),
                ),
                enabled = true,
                nowMillis = now,
            )

        assertEquals("overcast", widgets[0].value)
        assertEquals("15.0 °C", widgets[1].value)
        assertEquals(2, widgets[1].history.count { it.hasValue })
        assertEquals(2, widgets[2].history.count { it.hasValue })
        assertTrue(widgets[2].supportingText!!.contains("Open-Meteo modeled estimate"))
    }

    @Test
    fun failedLatestAttemptDoesNotHideRecentSuccessfulConditions() {
        val now = 100 * 60 * 60_000L
        val widgets =
            weatherWidgets(
                listOf(
                    WeatherSample(now - 2 * 60 * 60_000L, 40.0, -73.0, 12.0, 1002.0, false, 1, true),
                    WeatherSample(now - 60 * 60_000L, 40.0, -73.0, null, 1000.0, true, null, false),
                ),
                enabled = true,
                nowMillis = now,
            )

        assertEquals("mainly clear or partly cloudy", widgets[0].value)
        assertContains(widgets[0].supportingText!!, "Latest weather attempt unavailable")
        assertEquals("Open-Meteo", widgets[0].source)
    }

    @Test
    fun disabledWeatherWidgetsExplainHowToEnableCollection() {
        val widgets = weatherWidgets(emptyList(), enabled = false, nowMillis = 0L)

        assertEquals(3, widgets.size)
        assertTrue(widgets.all { it.supportingText!!.contains("Enable hourly weather context") })
        assertTrue(widgets.all { it.history.isEmpty() })
    }

    @Test
    fun retriesNetworkFailuresWithBoundedBackoff() {
        var attempts = 0
        val delays = mutableListOf<Long>()
        val result =
            retryWeatherNetworkRequest(wait = delays::add) {
                attempts++
                if (attempts < 3) throw IOException("offline")
                "weather"
            }

        assertEquals("weather", result)
        assertEquals(3, attempts)
        assertEquals(listOf(1_000L, 2_000L), delays)
    }

    @Test
    fun stopsAfterThreeNetworkAttemptsAndDoesNotRetryOtherFailures() {
        var attempts = 0
        val delays = mutableListOf<Long>()
        val failed =
            runCatching {
                retryWeatherNetworkRequest(wait = delays::add) {
                    attempts++
                    throw IOException("offline")
                }
            }

        assertTrue(failed.isFailure)
        assertEquals(3, attempts)
        assertEquals(listOf(1_000L, 2_000L), delays)

        attempts = 0
        val invalid =
            runCatching {
                retryWeatherNetworkRequest(wait = delays::add) {
                    attempts++
                    throw IllegalArgumentException("invalid response")
                }
            }
        assertTrue(invalid.isFailure)
        assertEquals(1, attempts)
    }

    @Test
    fun pendingWeatherRequestsCannotCommitAfterOptOutOrClear() {
        assertTrue(weatherRequestCanCommit(enabled = true, requestGeneration = 4L, currentGeneration = 4L))
        assertFalse(weatherRequestCanCommit(enabled = false, requestGeneration = 4L, currentGeneration = 4L))
        assertFalse(weatherRequestCanCommit(enabled = true, requestGeneration = 4L, currentGeneration = 5L))

        val afterOptOut = nextWeatherDataGeneration(4L)
        val afterReEnable = nextWeatherDataGeneration(afterOptOut)
        assertFalse(weatherRequestCanCommit(enabled = true, requestGeneration = 4L, currentGeneration = afterReEnable))
        assertFalse(
            weatherRequestCanCommit(
                enabled = true,
                requestGeneration = 4L,
                currentGeneration = nextWeatherDataGeneration(afterReEnable),
            ),
        )
    }

    @Test
    fun unavailableProviderAndMissingPressureAreNotReportedAsZero() {
        val summary =
            WeatherContextStore.summarizeWeatherSamples(
                listOf(WeatherSample(1_000, 40.0, -73.0, null, null, false, null, false)),
                1_000,
                1_000,
            )

        assertContains(summary, "Weather provider unavailable")
        assertContains(summary, "Pressure unavailable")
        assertTrue("Temperature" !in summary)
        assertContains(
            WeatherContextStore.summarizeWeatherSamples(emptyList(), 0, 2_000),
            "no successful hourly samples",
        )
    }
}
