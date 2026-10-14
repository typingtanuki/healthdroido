package com.github.typingtanuki.healthdroido

data class WeightTrendPoint(val timeMillis: Long, val kilograms: Double, val source: String?)
data class WeightTrend(val startMillis: Long, val endMillis: Long, val points: List<WeightTrendPoint>)
data class WeightTrendChange(val first: WeightTrendPoint, val last: WeightTrendPoint, val measurementCount: Int) {
    val kilograms: Double get() = last.kilograms - first.kilograms
}

fun weightTrendChange(points: List<WeightTrendPoint>): WeightTrendChange? {
    val valid = points.filter { it.kilograms.isFinite() && it.kilograms > 0.0 }.sortedBy { it.timeMillis }
    if (valid.map { it.timeMillis }.distinct().size < 2) return null
    return WeightTrendChange(valid.first(), valid.last(), valid.size)
}
