package com.github.typingtanuki.healthdroido

import kotlin.math.roundToInt

enum class HealthWidgetMeterStyle { Arc, Circle }

enum class HealthWidgetMeterColor { Gold, Blue, Green, Orange, Purple }

data class HealthWidgetMeterSegment(
    val fraction: Float,
    val color: HealthWidgetMeterColor,
)

data class HealthWidgetMeter(
    val style: HealthWidgetMeterStyle,
    val segments: List<HealthWidgetMeterSegment>,
    val centerText: String? = null,
    val averageMarkerFraction: Float? = null,
    val averageMarkerLabel: String? = null,
)

fun oxygenSaturationMeter(percentage: Double): HealthWidgetMeter? {
    if (!percentage.isFinite()) return null
    return HealthWidgetMeter(
        style = HealthWidgetMeterStyle.Arc,
        segments =
            listOf(
                HealthWidgetMeterSegment(
                    (percentage / 100.0).coerceIn(0.0, 1.0).toFloat(),
                    HealthWidgetMeterColor.Gold,
                ),
            ),
    )
}

fun sleepDurationMeter(minutes: Long): HealthWidgetMeter? {
    if (minutes <= 0L) return null
    val fraction = (minutes.toDouble() / (24 * 60)).coerceIn(0.0, 1.0).toFloat()
    return HealthWidgetMeter(
        style = HealthWidgetMeterStyle.Circle,
        segments = listOf(HealthWidgetMeterSegment(fraction, HealthWidgetMeterColor.Blue)),
        centerText = "${(fraction * 100).roundToInt()}%",
    )
}

fun durationDayMeter(
    sleepMillis: Long?,
    screenTimeMillis: Long?,
): HealthWidgetMeter? {
    val dayMillis = 24L * 60 * 60 * 1000
    var remainingDayFraction = 1.0

    fun segment(
        durationMillis: Long?,
        color: HealthWidgetMeterColor,
    ): HealthWidgetMeterSegment? {
        if (durationMillis == null) return null
        val durationFraction = (durationMillis.coerceAtLeast(0L).toDouble() / dayMillis).coerceIn(0.0, 1.0)
        val visibleFraction = minOf(durationFraction, remainingDayFraction)
        remainingDayFraction -= visibleFraction
        return HealthWidgetMeterSegment(visibleFraction.toFloat(), color)
    }
    val segments =
        listOfNotNull(
            segment(sleepMillis, HealthWidgetMeterColor.Blue),
            segment(screenTimeMillis, HealthWidgetMeterColor.Gold),
        )
    if (segments.isEmpty()) return null
    return HealthWidgetMeter(
        style = HealthWidgetMeterStyle.Circle,
        segments = segments,
        centerText =
            listOfNotNull(
                sleepMillis?.let { "Sleep" },
                screenTimeMillis?.let { "app use" },
            ).joinToString(" · "),
    )
}

fun stepTargetMeter(
    steps: Long?,
    target: Long?,
): HealthWidgetMeter? {
    if (steps == null || steps < 0L || target == null || target <= 0L) return null
    val fraction = (steps.toDouble() / target.toDouble()).coerceIn(0.0, 1.0).toFloat()
    return HealthWidgetMeter(
        style = HealthWidgetMeterStyle.Arc,
        segments =
            listOf(
                HealthWidgetMeterSegment(
                    fraction,
                    if (steps >= target) HealthWidgetMeterColor.Green else HealthWidgetMeterColor.Gold,
                ),
            ),
    )
}
