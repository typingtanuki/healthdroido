package com.github.typingtanuki.healthdroido

data class BodyMetricObservation(
    val title: String,
    val timeMillis: Long,
    val value: Double,
    val source: String,
)

fun bodyMetricHistoryBars(
    observations: List<BodyMetricObservation>,
    firstDate: java.time.LocalDate,
    days: Int,
    zone: java.time.ZoneId,
    sourceLabel: (String) -> String = { it },
): List<HistoryBar> {
    require(days >= 0)
    val byDate =
        observations
            .filter { it.value.isFinite() }
            .groupBy {
                java.time.Instant
                    .ofEpochMilli(it.timeMillis)
                    .atZone(zone)
                    .toLocalDate()
            }
    return (0 until days).map { offset ->
        val date = firstDate.plusDays(offset.toLong())
        val readings = byDate[date].orEmpty()
        val source = readings.firstOrNull()?.source
        if (readings.isEmpty() || readings.any { it.source != source }) {
            HistoryBar(0f, 0f, hasValue = false, label = date.toString())
        } else {
            val values = readings.mapNotNull { it.value.toFloat().takeIf(Float::isFinite) }
            if (values.isEmpty()) {
                HistoryBar(0f, 0f, hasValue = false, label = date.toString())
            } else {
                HistoryBar(
                    values.min(),
                    values.max(),
                    average = values.average().toFloat(),
                    label = date.toString(),
                    sourceSummary = source?.let(sourceLabel),
                )
            }
        }
    }
}
