package com.github.typingtanuki.healthdroido

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Stable record metadata used to decide whether observations can share one personal baseline. */
data class HealthMeasurementSource(
    val packageName: String?,
    val deviceType: Int? = null,
    val deviceManufacturer: String? = null,
    val deviceModel: String? = null,
    val recordingMethod: Int? = null,
    val measurementSite: String? = null,
)

data class HealthInsightObservation(
    val measuredAt: Instant,
    val value: Double,
    val source: HealthMeasurementSource,
    val recordModifiedAt: Instant? = null,
    /** Optional domain bucket for observations whose measured timestamp crosses a bucket boundary. */
    val calendarDate: LocalDate? = null,
)

private data class HealthInsightObservationKey(
    val calendarDate: LocalDate?,
    val measuredAt: Instant,
    val value: Double,
    val source: HealthMeasurementSource,
)

private fun HealthInsightObservation.key() = HealthInsightObservationKey(calendarDate, measuredAt, value, source)

enum class HealthInsightAvailability {
    Unavailable,
    PermissionDenied,
    NoRecords,
    Stale,
    InsufficientCoverage,
    MixedSources,
    Available,
}

data class HealthInsightCoverage(
    val availability: HealthInsightAvailability,
    val recordCount: Int,
    val measuredDates: Int,
    val lastMeasuredAt: Instant?,
    val lastRecordModifiedAt: Instant?,
)

data class HealthInsightBaseline(
    val availability: HealthInsightAvailability,
    val current: Double?,
    val baselineMedian: Double?,
    val baselineDays: Int,
    val currentSampleCount: Int,
    val lastMeasuredAt: Instant?,
)

/** Classify a permission-checked read; timestamps are measurement times, not sync times. */
fun healthInsightCoverage(
    available: Boolean,
    hasPermission: Boolean,
    observations: List<HealthInsightObservation>,
    now: Instant,
    maxAge: Duration,
    minimumMeasuredDates: Int = 1,
    zone: ZoneId,
): HealthInsightCoverage {
    require(!maxAge.isNegative && !maxAge.isZero)
    require(minimumMeasuredDates > 0)
    val finiteObservations = observations.filter { it.value.isFinite() }
    val valid = finiteObservations.distinctBy { it.key() }
    val lastMeasuredAt = valid.maxOfOrNull { it.measuredAt }
    val lastRecordModifiedAt = finiteObservations.mapNotNull { it.recordModifiedAt }.maxOrNull()
    val measuredDates =
        valid
            .asSequence()
            .map { it.calendarDate ?: it.measuredAt.atZone(zone).toLocalDate() }
            .distinct()
            .count()
    val availability =
        when {
            !available -> HealthInsightAvailability.Unavailable
            !hasPermission -> HealthInsightAvailability.PermissionDenied
            valid.isEmpty() -> HealthInsightAvailability.NoRecords
            lastMeasuredAt == null || lastMeasuredAt.isBefore(now.minus(maxAge)) -> HealthInsightAvailability.Stale
            measuredDates < minimumMeasuredDates -> HealthInsightAvailability.InsufficientCoverage
            else -> HealthInsightAvailability.Available
        }
    return HealthInsightCoverage(availability, valid.size, measuredDates, lastMeasuredAt, lastRecordModifiedAt)
}

/**
 * Summarize one local-day mean against that same source's earlier, equally weighted daily means.
 * Exact duplicate Health Connect point records are discarded. Different sources, device metadata,
 * recording methods, or measurement sites never enter the same comparison.
 */
fun compareHealthInsightBaseline(
    observations: List<HealthInsightObservation>,
    currentDate: LocalDate,
    baselineDays: Int,
    minimumMeasuredDays: Int,
    zone: ZoneId,
): HealthInsightBaseline {
    require(baselineDays > 0)
    require(minimumMeasuredDays in 1..baselineDays)
    val valid =
        observations
            .asSequence()
            .filter { it.value.isFinite() }
            .distinctBy { it.key() }
            .toList()
    val lastMeasuredAt = valid.maxOfOrNull { it.measuredAt }
    val currentDay = valid.filter { (it.calendarDate ?: it.measuredAt.atZone(zone).toLocalDate()) == currentDate }
    val currentSources = currentDay.map { it.source }.distinct()
    if (currentSources.size > 1) {
        return HealthInsightBaseline(
            HealthInsightAvailability.MixedSources,
            null,
            null,
            0,
            currentDay.size,
            lastMeasuredAt,
        )
    }
    val source =
        currentSources.singleOrNull()
            ?: return HealthInsightBaseline(
                if (valid.isEmpty()) {
                    HealthInsightAvailability.NoRecords
                } else {
                    HealthInsightAvailability.InsufficientCoverage
                },
                null,
                null,
                0,
                0,
                lastMeasuredAt,
            )
    if (source.packageName.isNullOrBlank()) {
        return HealthInsightBaseline(
            HealthInsightAvailability.InsufficientCoverage,
            null,
            null,
            0,
            currentDay.size,
            lastMeasuredAt,
        )
    }
    val dailyMeans =
        valid
            .asSequence()
            .filter { it.source == source }
            .mapNotNull { observation ->
                val date = observation.calendarDate ?: observation.measuredAt.atZone(zone).toLocalDate()
                if (date < currentDate.minusDays(baselineDays.toLong()) || date >= currentDate) return@mapNotNull null
                date to observation.value
            }.groupBy({ it.first }, { it.second })
            .mapValues { (_, values) -> values.average() }
    val currentMean =
        currentDay
            .asSequence()
            .filter { it.source == source }
            .map { it.value }
            .average()
            .takeIf { currentDay.isNotEmpty() }
    val measuredBaseline = dailyMeans.values.sorted()
    val median =
        measuredBaseline.takeIf { it.size >= minimumMeasuredDays }?.let { sorted ->
            val middle = sorted.size / 2
            if (sorted.size % 2 == 0) sorted[middle - 1] / 2.0 + sorted[middle] / 2.0 else sorted[middle]
        }
    return HealthInsightBaseline(
        availability =
            if (median ==
                null
            ) {
                HealthInsightAvailability.InsufficientCoverage
            } else {
                HealthInsightAvailability.Available
            },
        current = currentMean,
        baselineMedian = median,
        baselineDays = measuredBaseline.size,
        currentSampleCount = currentDay.size,
        lastMeasuredAt = lastMeasuredAt,
    )
}
