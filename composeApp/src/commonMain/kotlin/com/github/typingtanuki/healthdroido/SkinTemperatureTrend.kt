package com.github.typingtanuki.healthdroido

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private const val UNKNOWN_SKIN_TEMPERATURE_LOCATION = 0

data class SkinTemperatureObservation(
    val timeMillis: Long,
    val deltaCelsius: Double,
    val sourceIdentity: String,
    val sourceLabel: String?,
    val deviceIdentity: String?,
    val measurementLocation: Int,
    val referenceCelsius: Double?,
)

data class SkinTemperatureContext(
    val sourceIdentity: String,
    val deviceIdentity: String?,
    val measurementLocation: Int,
    val referenceCelsius: Double?,
)

fun skinTemperatureHistoryBars(
    observations: List<SkinTemperatureObservation>,
    context: SkinTemperatureContext,
    firstDate: LocalDate,
    days: Int,
    zone: ZoneId,
): List<HistoryBar> {
    require(days >= 0)
    val canCompare = context.sourceIdentity.isNotBlank() && context.deviceIdentity != null &&
        context.measurementLocation != UNKNOWN_SKIN_TEMPERATURE_LOCATION && context.referenceCelsius?.isFinite() == true
    val byDate = if (canCompare) {
        observations.asSequence()
            .filter { it.deltaCelsius.isFinite() && it.matches(context) }
            .groupBy { Instant.ofEpochMilli(it.timeMillis).atZone(zone).toLocalDate() }
    } else emptyMap()
    return (0 until days).map { offset ->
        val date = firstDate.plusDays(offset.toLong())
        val readings = byDate[date].orEmpty()
        if (readings.isEmpty()) HistoryBar(0f, 0f, hasValue = false, label = date.toString())
        else {
            val values = readings.mapNotNull { it.deltaCelsius.toFloat().takeIf(Float::isFinite) }
            if (values.isEmpty()) HistoryBar(0f, 0f, hasValue = false, label = date.toString())
            else HistoryBar(
                values.min(),
                values.max(),
                average = values.average().toFloat(),
                label = date.toString(),
                sourceSummary = readings.first().sourceLabel,
            )
        }
    }
}

private fun SkinTemperatureObservation.matches(context: SkinTemperatureContext): Boolean =
    sourceIdentity == context.sourceIdentity && deviceIdentity == context.deviceIdentity &&
        measurementLocation == context.measurementLocation && referenceCelsius == context.referenceCelsius
