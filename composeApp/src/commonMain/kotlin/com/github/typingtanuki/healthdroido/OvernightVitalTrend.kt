package com.github.typingtanuki.healthdroido

import java.time.Instant
import java.time.LocalDate

/** Part of an exported sleep session, already assigned to the app's local 06:00 sleep date. */
data class OvernightVitalSleepInterval(
    val night: LocalDate,
    val start: Instant,
    val end: Instant,
)

data class OvernightVitalNightMean(
    val night: LocalDate,
    val value: Double,
    val sampleCount: Int,
    val measuredAt: Instant,
    val source: HealthMeasurementSource,
    val recordModifiedAt: Instant?,
) {
    fun asInsightObservation() =
        HealthInsightObservation(
            measuredAt = measuredAt,
            value = value,
            source = source,
            recordModifiedAt = recordModifiedAt,
            calendarDate = night,
        )
}

/** Return one source-specific mean per sleep night; equal five-minute time bins prevent dense bursts from dominating. */
fun overnightVitalNightMeans(
    sleepIntervals: List<OvernightVitalSleepInterval>,
    readings: List<HealthInsightObservation>,
): List<OvernightVitalNightMean> {
    val intervals =
        sleepIntervals
            .asSequence()
            .filter { it.end.isAfter(it.start) }
            .distinctBy { Triple(it.night, it.start, it.end) }
            .sortedBy { it.start }
            .toList()
    val grouped =
        readings
            .asSequence()
            .filter { it.value.isFinite() && it.value > 0.0 }
            .distinctBy { Triple(it.measuredAt, it.value, it.source) }
            .mapNotNull { reading ->
                // A sample in overlapping sessions belongs to the latest-starting eligible sleep interval.
                val interval =
                    intervals.lastOrNull {
                        !reading.measuredAt.isBefore(
                            it.start,
                        ) &&
                            reading.measuredAt.isBefore(it.end)
                    }
                        ?: return@mapNotNull null
                Triple(interval.night, reading.source, reading)
            }.groupBy({ it.first to it.second }, { it.third })
    return grouped
        .map { (key, samples) ->
            OvernightVitalNightMean(
                night = key.first,
                value =
                    samples
                        .groupBy { Math.floorDiv(it.measuredAt.epochSecond, 300L) }
                        .values
                        .map { bin -> bin.map { it.value }.average() }
                        .average(),
                sampleCount = samples.size,
                measuredAt = samples.maxOf { it.measuredAt },
                source = key.second,
                recordModifiedAt = samples.mapNotNull { it.recordModifiedAt }.maxOrNull(),
            )
        }.sortedWith(
            compareBy(OvernightVitalNightMean::night, {
                it.source.packageName.orEmpty()
            }, { it.source.deviceModel.orEmpty() }),
        )
}
