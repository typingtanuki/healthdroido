package com.github.typingtanuki.healthdroido

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val WEATHER_HOUR_MILLIS = 60 * 60 * 1000L

fun weatherWidgets(
    allSamples: List<WeatherSample>,
    enabled: Boolean,
    nowMillis: Long,
): List<HealthWidget> {
    val titles = listOf("Current conditions", "Temperature · 24h", "Pressure · 24h")
    if (!enabled) {
        return titles.map {
            HealthWidget(it, null, "Enable hourly weather context in Detected while tracking", true)
        }
    }

    val start = nowMillis - Duration.ofHours(24).toMillis()
    val samples = allSamples.filter { it.timeMillis in start..nowMillis }.sortedBy { it.timeMillis }
    val latestAttempt = samples.lastOrNull()
    val timeFormat = DateTimeFormatter.ofPattern("MMM d, HH:mm").withZone(ZoneId.systemDefault())
    val temperature = samples.lastOrNull { it.temperatureC != null }
    val pressure = samples.lastOrNull { it.pressureHpa != null }
    val hourly =
        (0 until 24).map { hour ->
            samples.lastOrNull { (it.timeMillis - start) / WEATHER_HOUR_MILLIS == hour.toLong() }
        }
    val temperatureHistory =
        hourly.map { sample ->
            sample?.temperatureC?.toFloat()?.let { HistoryBar(it, it) } ?: HistoryBar(0f, 0f, hasValue = false)
        }
    val pressureHistory =
        hourly.map { sample ->
            sample?.pressureHpa?.toFloat()?.let { HistoryBar(it, it) } ?: HistoryBar(0f, 0f, hasValue = false)
        }
    val temperatureSource =
        if (temperature?.weatherAvailable ==
            true
        ) {
            "Open-Meteo modeled"
        } else {
            "Weather provider unavailable"
        }
    val pressureSource =
        when {
            pressure == null -> "Pressure unavailable"
            pressure.pressureIsDeviceMeasured -> "Device barometer"
            else -> "Open-Meteo modeled estimate"
        }
    val current = samples.lastOrNull { it.weatherAvailable || it.temperatureC != null }
    val latestAttemptFailed =
        latestAttempt?.let {
            it.timeMillis != current?.timeMillis && !it.weatherAvailable && it.temperatureC == null
        } == true
    return listOf(
        HealthWidget(
            "Current conditions",
            current?.weatherCode?.let(WeatherContextStore::weatherDescription)
                ?: current?.temperatureC?.let { "${"%.1f".format(it)} °C" },
            current?.let {
                listOfNotNull(
                    it.temperatureC?.let { value -> "${"%.1f".format(value)} °C" },
                    it.timeMillis.let { time -> "Sampled ${timeFormat.format(Instant.ofEpochMilli(time))}" },
                    if (it.weatherAvailable) "Open-Meteo modeled" else "Weather provider unavailable",
                    if (latestAttemptFailed) "Latest weather attempt unavailable" else null,
                ).joinToString(" · ")
            } ?: "No successful weather sample in the last 24 hours",
            true,
            source = current?.let { if (it.weatherAvailable) "Open-Meteo" else "Unavailable" },
            updatedAt = current?.let { timeFormat.format(Instant.ofEpochMilli(it.timeMillis)) },
        ),
        HealthWidget(
            "Temperature · 24h",
            temperature?.temperatureC?.let { "${"%.1f".format(it)} °C" },
            "${samples.count { it.temperatureC != null }} hourly readings · $temperatureSource",
            true,
            history = temperatureHistory,
            historyLabel = "Hourly temperature · °C",
            source = temperatureSource,
            scaleHistoryToDataRange = true,
            updatedAt = temperature?.let { timeFormat.format(Instant.ofEpochMilli(it.timeMillis)) },
        ),
        HealthWidget(
            "Pressure · 24h",
            pressure?.pressureHpa?.let { "${"%.1f".format(it)} hPa" },
            "${samples.count { it.pressureHpa != null }} hourly readings · $pressureSource",
            true,
            history = pressureHistory,
            historyLabel = "Hourly pressure · hPa",
            source = pressureSource,
            scaleHistoryToDataRange = true,
            updatedAt = pressure?.let { timeFormat.format(Instant.ofEpochMilli(it.timeMillis)) },
        ),
    )
}
