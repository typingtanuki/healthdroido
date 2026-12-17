package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import kotlin.math.ceil

/** An individually interpretable signal; these are never added into a score. */
data class OvernightVitalReviewMetric(
    val label: String,
    val unit: String,
    val nights: List<OvernightVitalNightMean>,
)

enum class OvernightVitalChangeDirection { Higher, Lower }

data class OvernightVitalReviewEvidence(
    val night: LocalDate,
    val value: Double,
    val baselineMedian: Double,
    val baselineNights: Int,
)

data class SustainedOvernightVitalChange(
    val metric: String,
    val unit: String,
    val direction: OvernightVitalChangeDirection,
    val evidence: List<OvernightVitalReviewEvidence>,
)

/** Avoid presenting an old recorded sleep window as a current finding. */
fun overnightReviewWindowIsRecent(
    latestNight: LocalDate,
    today: LocalDate,
): Boolean = !latestNight.isBefore(today.minusDays(1))

/**
 * Find same-direction outliers on at least two of the three latest night-date slots. Uses source-
 * matching prior nightly means and a per-user Tukey fence, not a population or clinical threshold.
 * Missing slots and source/device/method changes suppress evidence rather than being backfilled.
 */
fun sustainedOvernightVitalChanges(
    metrics: List<OvernightVitalReviewMetric>,
    latestNight: LocalDate,
    minimumBaselineNights: Int = 14,
): List<SustainedOvernightVitalChange> {
    require(minimumBaselineNights in 1..30)
    val recentStart = latestNight.minusDays(2)
    return metrics.mapNotNull { metric ->
        val validNights =
            metric.nights
                .asSequence()
                .filter { it.value.isFinite() && it.value > 0.0 }
                .distinctBy { it.night to it.source }
                .toList()
        val recent = validNights.filter { it.night in recentStart..latestNight }
        val recentSources = recent.map { it.source }.distinct()
        if (recentSources.size != 1) return@mapNotNull null
        val source = recentSources.single()
        if (source.packageName.isNullOrBlank()) return@mapNotNull null
        val byDate = recent.filter { it.source == source }.groupBy { it.night }
        val evidenceByDirection =
            mutableMapOf<OvernightVitalChangeDirection, MutableList<OvernightVitalReviewEvidence>>()
        for (offset in 0..2) {
            val night = recentStart.plusDays(offset.toLong())
            val current = byDate[night]?.singleOrNull() ?: continue
            val baseline =
                validNights
                    .asSequence()
                    .filter {
                        it.source == source &&
                            it.night >= night.minusDays(30) &&
                            it.night < night
                    }.map { it.night to it.value }
                    .groupBy({ it.first }, { it.second })
                    .mapValues { (_, values) -> values.average() }
                    .values
                    .sorted()
            if (baseline.size < minimumBaselineNights) continue
            val lowerQuartile = percentile(baseline, 0.25)
            val upperQuartile = percentile(baseline, 0.75)
            val interquartileRange = upperQuartile - lowerQuartile
            // A zero-width baseline cannot estimate natural variability; don't flag arbitrary noise.
            if (interquartileRange <= 0.0) continue
            val median = percentile(baseline, 0.5)
            val direction =
                when {
                    current.value > upperQuartile + 1.5 * interquartileRange -> OvernightVitalChangeDirection.Higher
                    current.value < lowerQuartile - 1.5 * interquartileRange -> OvernightVitalChangeDirection.Lower
                    else -> null
                } ?: continue
            evidenceByDirection.getOrPut(direction) { mutableListOf() }.add(
                OvernightVitalReviewEvidence(night, current.value, median, baseline.size),
            )
        }
        evidenceByDirection.entries
            .firstOrNull { (_, evidence) -> evidence.size >= 2 }
            ?.let { (direction, evidence) ->
                SustainedOvernightVitalChange(metric.label, metric.unit, direction, evidence)
            }
    }
}

private fun percentile(
    sorted: List<Double>,
    fraction: Double,
): Double {
    val index = (sorted.lastIndex * fraction).coerceIn(0.0, sorted.lastIndex.toDouble())
    val lower = index.toInt()
    val upper = ceil(index).toInt()
    val ratio = index - lower
    return sorted[lower] * (1.0 - ratio) + sorted[upper] * ratio
}
