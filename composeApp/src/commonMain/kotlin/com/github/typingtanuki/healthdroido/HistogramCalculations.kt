package com.github.typingtanuki.healthdroido

data class TargetBarSegments(
    val gold: Float,
    val green: Float,
)

data class HistoryRange(
    val minimum: Float,
    val maximum: Float,
)

fun historyRange(
    values: List<HistoryBar>,
    scaleToDataRange: Boolean = false,
): HistoryRange {
    val measured = values.filter { it.hasValue }
    if (!scaleToDataRange) {
        return HistoryRange(0f, measured.maxOfOrNull { it.max }?.coerceAtLeast(1f) ?: 1f)
    }
    val minimum = measured.minOfOrNull { it.min } ?: 0f
    val maximum = measured.maxOfOrNull { it.max }?.takeIf { it > minimum } ?: minimum + 1f
    return HistoryRange(minimum, maximum)
}

fun splitHistoryBarAtTarget(
    bar: HistoryBar,
    target: Float?,
): TargetBarSegments {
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
