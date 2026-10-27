package com.github.typingtanuki.healthdroido

import kotlin.math.roundToInt

enum class HealthWidgetMeterStyle { Arc, Circle }

enum class HealthWidgetMeterColor { Gold, Blue, Green, Orange, Purple }

data class HealthWidgetMeterSegment(val fraction: Float, val color: HealthWidgetMeterColor)
data class HealthWidgetMeterTrack(val fraction: Float, val color: HealthWidgetMeterColor)

data class HealthWidgetMeter(
    val style: HealthWidgetMeterStyle,
    val segments: List<HealthWidgetMeterSegment>,
    val centerText: String? = null,
    val tracks: List<HealthWidgetMeterTrack> = emptyList(),
    val averageMarkerFraction: Float? = null,
    val averageMarkerLabel: String? = null,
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

fun durationDayMeter(sleepMillis: Long?, screenTimeMillis: Long?): HealthWidgetMeter? {
    val dayMillis = 24L * 60 * 60 * 1000
    val tracks = listOfNotNull(
        sleepMillis?.let { duration ->
            HealthWidgetMeterTrack(
                (duration.coerceAtLeast(0L).toDouble() / dayMillis).coerceIn(0.0, 1.0).toFloat(),
                HealthWidgetMeterColor.Blue,
            )
        },
        screenTimeMillis?.let { duration ->
            HealthWidgetMeterTrack(
                (duration.coerceAtLeast(0L).toDouble() / dayMillis).coerceIn(0.0, 1.0).toFloat(),
                HealthWidgetMeterColor.Gold,
            )
        },
    )
    if (tracks.isEmpty()) return null
    return HealthWidgetMeter(
        style = HealthWidgetMeterStyle.Circle,
        segments = emptyList(),
        centerText = listOfNotNull(
            sleepMillis?.let { "Sleep" },
            screenTimeMillis?.let { "app use" },
        ).joinToString(" · "),
        tracks = tracks,
    )
}

fun stepTargetMeter(steps: Long?, target: Long?): HealthWidgetMeter? {
    if (steps == null || steps < 0L || target == null || target <= 0L) return null
    val fraction = (steps.toDouble() / target.toDouble()).coerceIn(0.0, 1.0).toFloat()
    return HealthWidgetMeter(
        style = HealthWidgetMeterStyle.Arc,
        segments = listOf(
            HealthWidgetMeterSegment(
                fraction,
                if (steps >= target) HealthWidgetMeterColor.Green else HealthWidgetMeterColor.Gold,
            ),
        ),
    )
}
