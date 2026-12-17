package com.github.typingtanuki.healthdroido

data class WeightTrendPoint(
    val timeMillis: Long,
    val kilograms: Double,
    val source: String?,
    val sourceIdentity: String? = source,
)

data class WeightTrendMedianPoint(
    val timeMillis: Long,
    val kilograms: Double,
    val sourceIdentity: String,
    val source: String?,
)

data class WeightTrend(
    val startMillis: Long,
    val endMillis: Long,
    val points: List<WeightTrendPoint>,
    val rollingMedians: List<WeightTrendMedianPoint> = emptyList(),
)

data class WeightTrendChange(
    val first: WeightTrendPoint,
    val last: WeightTrendPoint,
    val measurementCount: Int,
) {
    val kilograms: Double get() = last.kilograms - first.kilograms
}

fun weightTrendChange(points: List<WeightTrendPoint>): WeightTrendChange? {
    val valid = points.filter { it.kilograms.isFinite() && it.kilograms > 0.0 }.sortedBy { it.timeMillis }
    val latest = valid.lastOrNull() ?: return null
    val identity = latest.sourceIdentity ?: return null
    val comparable = valid.filter { it.sourceIdentity == identity }
    if (comparable.map { it.timeMillis }.distinct().size < 2) return null
    return WeightTrendChange(comparable.first(), comparable.last(), comparable.size)
}

fun rollingWeightMedians(
    points: List<WeightTrendPoint>,
    zone: java.time.ZoneId,
    windowDays: Int = 7,
    minimumReadings: Int = 3,
): List<WeightTrendMedianPoint> {
    require(windowDays > 0 && minimumReadings > 0)
    val valid =
        points
            .filter { it.kilograms.isFinite() && it.kilograms > 0.0 && it.sourceIdentity != null }
            .distinctBy { Triple(it.sourceIdentity, it.timeMillis, it.kilograms) }
    return valid
        .groupBy { it.sourceIdentity!! }
        .flatMap { (identity, sourcePoints) ->
            val byDate =
                sourcePoints.groupBy {
                    java.time.Instant
                        .ofEpochMilli(it.timeMillis)
                        .atZone(zone)
                        .toLocalDate()
                }
            byDate.keys.sorted().mapNotNull { date ->
                val readings =
                    byDate
                        .filterKeys { it >= date.minusDays((windowDays - 1).toLong()) && it <= date }
                        .values
                        .flatten()
                        .sortedBy { it.kilograms }
                if (readings.size < minimumReadings) return@mapNotNull null
                val middle = readings.size / 2
                val median =
                    if (readings.size % 2 == 1) {
                        readings[middle].kilograms
                    } else {
                        readings[middle - 1].kilograms +
                            (readings[middle].kilograms - readings[middle - 1].kilograms) / 2.0
                    }
                val latestForDate = byDate.getValue(date).maxBy { it.timeMillis }
                WeightTrendMedianPoint(latestForDate.timeMillis, median, identity, latestForDate.source)
            }
        }.sortedBy { it.timeMillis }
}
