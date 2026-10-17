package com.github.typingtanuki.healthdroido

data class HealthConnectWorkoutSummary(
    val id: String,
    val type: String,
    val title: String?,
    val startLabel: String,
    val endLabel: String,
    val durationMinutes: Long,
    val distanceKilometers: Double?,
    val energyKilocalories: Double?,
    val source: String,
    val startTimeMillis: Long,
)
