package com.github.typingtanuki.healthdroido

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class VitalMeasurement(
    val measuredAt: Instant,
    val value: String,
    val source: String,
)

data class VitalMeasurementDay(
    val date: LocalDate,
    val measurements: List<VitalMeasurement>,
)

fun vitalMeasurementHistory(
    measurements: List<VitalMeasurement>,
    today: LocalDate,
    days: Int,
    zone: ZoneId,
): List<VitalMeasurementDay> {
    require(days > 0)
    val start = today.minusDays((days - 1).toLong())
    val byDate = measurements.groupBy { it.measuredAt.atZone(zone).toLocalDate() }
    return (0 until days).map { offset ->
        val date = start.plusDays(offset.toLong())
        VitalMeasurementDay(date, byDate[date].orEmpty().sortedBy { it.measuredAt })
    }
}
