package com.github.typingtanuki.healthdroido

import kotlin.math.roundToInt

enum class HealthWidgetMeterStyle { Arc, Circle }

enum class HealthWidgetMeterColor { Gold, Blue, Green, Orange, Purple }

data class HealthWidgetMeterSegment(val fraction: Float, val color: HealthWidgetMeterColor)

data class HealthWidgetMeter(
    val style: HealthWidgetMeterStyle,
    val segments: List<HealthWidgetMeterSegment>,
    val centerText: String? = null,
)

fun oxygenSaturationMeter(percentage: Double): HealthWidgetMeter? {
    if (!percentage.isFinite()) return null
    return HealthWidgetMeter(
        style = HealthWidgetMeterStyle.Arc,
        segments = listOf(HealthWidgetMeterSegment((percentage / 100.0).coerceIn(0.0, 1.0).toFloat(), HealthWidgetMeterColor.Gold)),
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
