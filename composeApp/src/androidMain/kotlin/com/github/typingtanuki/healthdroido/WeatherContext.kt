package com.github.typingtanuki.healthdroido

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.round

private const val WEATHER_SAMPLES_KEY = "weather_samples"
private const val WEATHER_RETENTION_MILLIS = 90L * 24 * 60 * 60 * 1000
private val WEATHER_RETRY_DELAYS_MILLIS = longArrayOf(1_000, 2_000)
private val weatherWriteLock = Any()

fun <T> retryWeatherNetworkRequest(
    wait: (Long) -> Unit = { delay ->
        try {
            Thread.sleep(delay)
        } catch (interrupted: InterruptedException) {
            Thread.currentThread().interrupt()
            throw IOException("Weather request retry interrupted", interrupted)
        }
    },
    request: () -> T,
): T {
    var retries = 0
    while (true) {
        try {
            return request()
        } catch (error: IOException) {
            if (retries == WEATHER_RETRY_DELAYS_MILLIS.size) throw error
            wait(WEATHER_RETRY_DELAYS_MILLIS[retries++])
        }
    }
}

fun weatherRequestCanCommit(
    enabled: Boolean,
    requestGeneration: Long,
    currentGeneration: Long,
): Boolean = enabled && requestGeneration == currentGeneration

fun nextWeatherDataGeneration(currentGeneration: Long) = currentGeneration + 1L

data class WeatherSample(
    val timeMillis: Long,
    val latitude: Double,
    val longitude: Double,
    val temperatureC: Double?,
    val pressureHpa: Double?,
    val pressureIsDeviceMeasured: Boolean,
    val weatherCode: Int?,
    val weatherAvailable: Boolean,
)

object WeatherContextStore {
    fun enabled(context: Context): Boolean =
        LocationTrackingStore.prefs(context).getBoolean("weather_context_enabled", false)

    fun setEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        synchronized(weatherWriteLock) {
            val prefs = LocationTrackingStore.prefs(context)
            prefs
                .edit()
                .putBoolean("weather_context_enabled", enabled)
                .putLong(
                    "weather_data_generation",
                    nextWeatherDataGeneration(prefs.getLong("weather_data_generation", 0L)),
                ).apply()
        }
        LocationTrackingStore.syncService(context)
    }

    internal fun clear(context: Context) =
        synchronized(weatherWriteLock) {
            val prefs = LocationTrackingStore.prefs(context)
            prefs
                .edit()
                .remove(WEATHER_SAMPLES_KEY)
                .remove("weather_last_sample_time")
                .putBoolean("weather_context_enabled", false)
                .putLong(
                    "weather_data_generation",
                    nextWeatherDataGeneration(prefs.getLong("weather_data_generation", 0L)),
                ).apply()
        }

    internal fun save(
        context: Context,
        sample: WeatherSample,
    ) {
        val prefs = LocationTrackingStore.prefs(context)
        val stored = prefs.getString(WEATHER_SAMPLES_KEY, "[]")
        if (!runCatching { JSONArray(stored) }.isSuccess) return
        val samples =
            (
                read(context).filter { sample.timeMillis - it.timeMillis in 0..WEATHER_RETENTION_MILLIS } +
                    sample
            ).sortedBy { it.timeMillis }
        val json =
            JSONArray().apply {
                samples.takeLast(2_160).forEach { item ->
                    put(
                        JSONObject()
                            .put("time", item.timeMillis)
                            .put("lat", item.latitude)
                            .put("lon", item.longitude)
                            .put("devicePressure", item.pressureIsDeviceMeasured)
                            .put("weatherAvailable", item.weatherAvailable)
                            .apply {
                                item.temperatureC?.let { put("temperature", it) }
                                item.pressureHpa?.let { put("pressure", it) }
                                item.weatherCode?.let { put("code", it) }
                            },
                    )
                }
            }
        prefs.edit().putString(WEATHER_SAMPLES_KEY, json.toString()).apply()
    }

    internal fun read(context: Context): List<WeatherSample> =
        runCatching {
            val array = JSONArray(LocationTrackingStore.prefs(context).getString(WEATHER_SAMPLES_KEY, "[]"))
            (0 until array.length()).mapNotNull { index ->
                runCatching {
                    val item = array.getJSONObject(index)
                    WeatherSample(
                        item.getLong("time"),
                        item.getDouble("lat"),
                        item.getDouble("lon"),
                        item.optDouble("temperature", Double.NaN).takeIf(Double::isFinite),
                        item.optDouble("pressure", Double.NaN).takeIf(Double::isFinite),
                        item.optBoolean("devicePressure"),
                        item.optInt("code", -1).takeIf { it >= 0 },
                        item.optBoolean("weatherAvailable"),
                    )
                }.getOrNull()
            }
        }.getOrDefault(emptyList())

    fun summary(
        context: Context,
        startMillis: Long,
        endMillis: Long,
    ): String? {
        if (!enabled(context)) return null
        return summarizeWeatherSamples(read(context), startMillis, endMillis)
    }

    fun widgets(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<HealthWidget> = weatherWidgets(read(context), enabled(context), nowMillis)

    fun summarizeWeatherSamples(
        allSamples: List<WeatherSample>,
        startMillis: Long,
        endMillis: Long,
    ): String {
        val samples = allSamples.filter { it.timeMillis in startMillis..endMillis }.sortedBy { it.timeMillis }
        if (samples.isEmpty()) return "Weather context unavailable · no successful hourly samples"
        val zone = ZoneId.systemDefault()
        val timeFormat = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
        val window = "${Instant.ofEpochMilli(
            samples.first().timeMillis,
        ).atZone(
            zone,
        ).format(timeFormat)}–${Instant.ofEpochMilli(samples.last().timeMillis).atZone(zone).format(timeFormat)}"
        val temperatureSamples = samples.filter { it.temperatureC != null }
        val pressureSamples = samples.filter { it.pressureHpa != null }
        val temperature =
            temperatureSamples.takeIf { it.isNotEmpty() }?.let { values ->
                "Temperature ${"%.1f".format(
                    values.first().temperatureC,
                )}→${"%.1f".format(values.last().temperatureC)} °C"
            }
        val pressure =
            pressureSamples.takeIf { it.isNotEmpty() }?.let { values ->
                val source =
                    when {
                        values.all { it.pressureIsDeviceMeasured } -> "device barometer"
                        values.none { it.pressureIsDeviceMeasured } -> "Open-Meteo estimate"
                        else -> "mixed device/model sources"
                    }
                "Pressure ${"%.1f".format(
                    values.first().pressureHpa,
                )}→${"%.1f".format(values.last().pressureHpa)} hPa ($source)"
            } ?: "Pressure unavailable"
        val weather = samples.lastOrNull { it.weatherCode != null }?.weatherCode?.let(::weatherDescription)
        return listOfNotNull(
            "${if (samples.any { it.weatherAvailable }) "Open-Meteo modeled" else "Weather provider unavailable"} · " +
                "${samples.size} hourly sample${if (samples.size == 1) "" else "s"} · $window local",
            temperature,
            pressure,
            weather?.let { "Latest: $it" },
        ).joinToString(" · ")
    }

    internal fun fetchAndSave(
        context: Context,
        latitude: Double,
        longitude: Double,
        timeMillis: Long,
        devicePressureHpa: Float?,
    ) {
        if (!enabled(context)) return
        val prefs = LocationTrackingStore.prefs(context)
        val generation = prefs.getLong("weather_data_generation", 0L)
        val latitudeRounded = round(latitude * 100) / 100
        val longitudeRounded = round(longitude * 100) / 100
        val weather =
            runCatching {
                retryWeatherNetworkRequest {
                    val url =
                        URL(
                            "https://api.open-meteo.com/v1/forecast?latitude=$latitudeRounded" +
                                "&longitude=$longitudeRounded" +
                                "&current=temperature_2m,surface_pressure,weather_code&timezone=auto",
                        )
                    val connection = url.openConnection() as HttpURLConnection
                    connection.connectTimeout = 5_000
                    connection.readTimeout = 5_000
                    try {
                        val responseCode = connection.responseCode
                        if (responseCode !in 200..299) {
                            if (responseCode == 408 || responseCode == 429 || responseCode >= 500) {
                                throw IOException("Transient weather HTTP $responseCode")
                            }
                            throw IllegalStateException("Weather HTTP $responseCode")
                        }
                        connection.inputStream.bufferedReader().use { reader ->
                            JSONObject(reader.readText()).getJSONObject("current")
                        }
                    } finally {
                        connection.disconnect()
                    }
                }
            }.onFailure { Log.w("WeatherContext", "Weather request failed (${it.javaClass.simpleName})") }
                .getOrNull()
        synchronized(weatherWriteLock) {
            if (!weatherRequestCanCommit(
                    enabled(context),
                    generation,
                    prefs.getLong("weather_data_generation", 0L),
                )
            ) {
                return
            }
            save(
                context,
                WeatherSample(
                    timeMillis,
                    latitudeRounded,
                    longitudeRounded,
                    weather?.optDouble("temperature_2m", Double.NaN)?.takeIf(Double::isFinite),
                    devicePressureHpa?.toDouble()
                        ?: weather?.optDouble("surface_pressure", Double.NaN)?.takeIf(Double::isFinite),
                    devicePressureHpa != null,
                    weather?.optInt("weather_code", -1)?.takeIf { it >= 0 },
                    weather != null,
                ),
            )
        }
    }

    internal fun weatherDescription(code: Int) =
        when (code) {
            0 -> "clear"
            1, 2 -> "mainly clear or partly cloudy"
            3 -> "overcast"
            45, 48 -> "fog"
            in 51..57 -> "drizzle"
            in 61..67 -> "rain"
            in 71..77 -> "snow"
            in 80..82 -> "rain showers"
            in 85..86 -> "snow showers"
            95, 96, 99 -> "thunderstorm"
            else -> "weather condition unavailable"
        }
}
