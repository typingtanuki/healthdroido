package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import kotlin.math.roundToInt

const val OVERNIGHT_HRV_BASELINE_NIGHT_COUNT = 14
const val OVERNIGHT_HRV_ARC_MAX_MILLIS = 100.0

data class SleepNightHrvSamples(
    val night: LocalDate,
    val sampleMillis: List<Double>,
)

data class OvernightHrvSummary(
    val currentNight: LocalDate?,
    val currentMeanMillis: Double?,
    val currentSampleCount: Int,
    val previousSleepNights: Int,
    val previousNightsWithHrv: Int,
    val previousSampleCount: Int,
    val previousMeanMillis: Double?,
)

fun summarizeOvernightHrv(nights: List<SleepNightHrvSamples>): OvernightHrvSummary {
    val validNights =
        nights
            .groupBy { it.night }
            .map { (night, entries) ->
                night to entries.flatMap { it.sampleMillis }.filter { it.isFinite() && it > 0.0 }
            }.sortedBy { it.first }
    val current = validNights.lastOrNull()
    val previous =
        current
            ?.let { latest ->
                validNights
                    .asSequence()
                    .filter { it.first < latest.first }
                    .sortedByDescending { it.first }
                    .take(OVERNIGHT_HRV_BASELINE_NIGHT_COUNT)
                    .toList()
            }.orEmpty()
    val previousWithHrv = previous.filter { it.second.isNotEmpty() }
    val previousAverage =
        if (
            previous.size == OVERNIGHT_HRV_BASELINE_NIGHT_COUNT &&
            previousWithHrv.size == OVERNIGHT_HRV_BASELINE_NIGHT_COUNT
        ) {
            previousWithHrv.map { (_, samples) -> samples.average() }.average().takeIf(Double::isFinite)
        } else {
            null
        }
    val currentSamples = current?.second.orEmpty()
    return OvernightHrvSummary(
        currentNight = current?.first,
        currentMeanMillis = currentSamples.takeIf { it.isNotEmpty() }?.average()?.takeIf(Double::isFinite),
        currentSampleCount = currentSamples.size,
        previousSleepNights = previous.size,
        previousNightsWithHrv = previousWithHrv.size,
        previousSampleCount = previousWithHrv.sumOf { it.second.size },
        previousMeanMillis = previousAverage,
    )
}

fun formatHrvMillis(value: Double?): String? =
    value
        ?.takeIf { it.isFinite() && it > 0.0 }
        ?.let { "${it.roundToInt()} ms" }

fun overnightHrvMeter(
    currentMillis: Double?,
    previousMeanMillis: Double?,
): HealthWidgetMeter? {
    val current = currentMillis?.takeIf { it.isFinite() && it > 0.0 } ?: return null
    val previous = previousMeanMillis?.takeIf { it.isFinite() && it > 0.0 }
    return HealthWidgetMeter(
        style = HealthWidgetMeterStyle.Arc,
        segments =
            listOf(
                HealthWidgetMeterSegment(
                    (current / OVERNIGHT_HRV_ARC_MAX_MILLIS).coerceIn(0.0, 1.0).toFloat(),
                    HealthWidgetMeterColor.Purple,
                ),
            ),
        averageMarkerFraction =
            previous?.let {
                (it / OVERNIGHT_HRV_ARC_MAX_MILLIS).coerceIn(0.0, 1.0).toFloat()
            },
        averageMarkerLabel =
            previous?.let {
                "14-night avg: ${formatHrvMillis(
                    it,
                )}"
            } ?: "14-night avg unavailable",
    )
}
