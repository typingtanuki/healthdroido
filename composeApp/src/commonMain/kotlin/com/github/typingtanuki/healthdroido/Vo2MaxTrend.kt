package com.github.typingtanuki.healthdroido

import java.time.LocalDate

data class Vo2MaxMeasurement(
    val date: LocalDate,
    val value: Double,
    val source: String?,
)

fun vo2MaxHistoryBars(
    firstDate: LocalDate,
    days: Int,
    measurements: List<Vo2MaxMeasurement>,
): List<HistoryBar> {
    val byDate = measurements.filter { it.value.isFinite() }.groupBy { it.date }
    return (0 until days).map { offset ->
        val date = firstDate.plusDays(offset.toLong())
        val readings = byDate[date].orEmpty()
        if (readings.isEmpty()) {
            HistoryBar(0f, 0f, hasValue = false, label = date.toString())
        } else {
            HistoryBar(
                readings.minOf { it.value }.toFloat(),
                readings.maxOf { it.value }.toFloat(),
                average = readings.map { it.value }.average().toFloat(),
                label = date.toString(),
                sourceSummary = summarizeHistorySources(readings.map { it.source }),
            )
        }
    }
}
