package com.github.typingtanuki.healthdroido

data class BodyMetricObservation(
    val title: String,
    val timeMillis: Long,
    val value: Double,
    val source: String,
)
