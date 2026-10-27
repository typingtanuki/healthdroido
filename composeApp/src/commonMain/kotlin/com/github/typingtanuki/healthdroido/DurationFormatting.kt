package com.github.typingtanuki.healthdroido

import kotlin.math.roundToLong

fun formatDurationSeconds(totalSeconds: Long): String {
    val seconds = totalSeconds.coerceAtLeast(0L)
    val totalMinutes = seconds / 60
    if (totalMinutes < 60) {
        val remainingSeconds = seconds % 60
        return "${totalMinutes}m ${remainingSeconds}s"
    }
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return "${hours}h ${minutes}m"
}

fun formatDurationMinutes(totalMinutes: Long): String =
    formatDurationSeconds(totalMinutes.coerceAtLeast(0L) * 60)

fun formatDurationHours(hours: Double): String {
    if (!hours.isFinite() || hours <= 0.0) return formatDurationSeconds(0)
    return formatDurationSeconds((hours * 3600).roundToLong())
}
