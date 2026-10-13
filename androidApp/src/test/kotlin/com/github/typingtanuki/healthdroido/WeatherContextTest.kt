package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WeatherContextTest {
    @Test
    fun reportsTrendsAndPressureSourceOnlyForSamplesInActivityWindow() {
        val samples = listOf(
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
    fun unavailableProviderAndMissingPressureAreNotReportedAsZero() {
        val summary = WeatherContextStore.summarizeWeatherSamples(
            listOf(WeatherSample(1_000, 40.0, -73.0, null, null, false, null, false)),
            1_000,
            1_000,
        )

        assertContains(summary, "Weather provider unavailable")
        assertContains(summary, "Pressure unavailable")
        assertTrue("Temperature" !in summary)
        assertContains(WeatherContextStore.summarizeWeatherSamples(emptyList(), 0, 2_000), "no successful hourly samples")
    }
}
