package com.github.typingtanuki.healthdroido

data class TargetBarSegments(val gold: Float, val green: Float)

fun splitHistoryBarAtTarget(bar: HistoryBar, target: Float?): TargetBarSegments {
    if (!bar.hasValue) return TargetBarSegments(0f, 0f)
    val minimum = bar.min.coerceAtLeast(0f)
    val maximum = bar.max.coerceAtLeast(minimum)
    if (target == null) return TargetBarSegments(maximum - minimum, 0f)
    val threshold = target.coerceAtLeast(0f)
    return TargetBarSegments(
        gold = (minOf(maximum, threshold) - minimum).coerceAtLeast(0f),
        green = (maximum - maxOf(minimum, threshold)).coerceAtLeast(0f),
    )
}
