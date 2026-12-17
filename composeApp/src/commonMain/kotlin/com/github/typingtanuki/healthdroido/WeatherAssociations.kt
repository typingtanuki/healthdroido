package com.github.typingtanuki.healthdroido

import java.time.LocalDate

private const val WEATHER_LOOKBACK_MILLIS = 24L * 60 * 60 * 1000
private const val MINIMUM_PAIRED_NIGHTS = 14
private const val MINIMUM_NIGHTS_PER_GROUP = 5

data class TimedTemperatureSample(
    val timeMillis: Long,
    val temperatureC: Double,
)

data class WeatherSleepObservation(
    val date: LocalDate,
    val temperatureC: Double,
    val sleepHours: Double,
)

data class WeatherSleepGroup(
    val meanTemperatureC: Double,
    val meanSleepHours: Double,
    val nights: Int,
)

data class WeatherSleepAssociation(
    val pairedNights: Int,
    val recordedNights: Int,
    val cooler: WeatherSleepGroup,
    val warmer: WeatherSleepGroup,
)

fun meanTemperatureBeforeSleep(
    sleepStartMillis: Long,
    samples: List<TimedTemperatureSample>,
): Double? {
    val startMillis = sleepStartMillis - WEATHER_LOOKBACK_MILLIS
    val values =
        samples
            .filter { it.timeMillis in startMillis until sleepStartMillis && it.temperatureC.isFinite() }
            .distinctBy { it.timeMillis }
    return values.takeIf { it.size >= 3 }?.map { it.temperatureC }?.average()
}

fun summarizeWeatherSleepAssociation(
    observations: List<WeatherSleepObservation>,
    recordedNights: Int,
): WeatherSleepAssociation? {
    val valid = observations.filter { it.temperatureC.isFinite() && it.sleepHours.isFinite() && it.sleepHours > 0.0 }
    if (valid.size != observations.size || valid.map { it.date }.distinct().size != valid.size) return null
    if (recordedNights < valid.size ||
        valid.size < MINIMUM_PAIRED_NIGHTS ||
        valid.size * 2 < recordedNights
    ) {
        return null
    }

    val temperatures = valid.map { it.temperatureC }.sorted()
    val middle = temperatures.size / 2
    val median =
        if (temperatures.size % 2 == 0) {
            temperatures[middle - 1] / 2 + temperatures[middle] / 2
        } else {
            temperatures[middle]
        }
    val cooler = valid.filter { it.temperatureC < median }
    val warmer = valid.filter { it.temperatureC >= median }
    if (cooler.size < MINIMUM_NIGHTS_PER_GROUP || warmer.size < MINIMUM_NIGHTS_PER_GROUP) return null

    fun group(observations: List<WeatherSleepObservation>) =
        WeatherSleepGroup(
            observations.map { it.temperatureC }.average(),
            observations.map { it.sleepHours }.average(),
            observations.size,
        )
    return WeatherSleepAssociation(valid.size, recordedNights, group(cooler), group(warmer))
}
