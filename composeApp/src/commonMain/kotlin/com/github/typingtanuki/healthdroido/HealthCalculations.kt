package com.github.typingtanuki.healthdroido

import java.time.LocalDate

data class HealthyWeightRange(val minimumKg: Double, val maximumKg: Double)

fun calculateBmi(weightKg: Double, heightMeters: Double): Double? {
    if (!weightKg.isFinite() || !heightMeters.isFinite() || weightKg <= 0.0 || heightMeters <= 0.0) return null
    val bmi = weightKg / (heightMeters * heightMeters)
    return bmi.takeIf { it.isFinite() && it > 0.0 }
}

fun calculateHealthyWeightRange(heightMeters: Double): HealthyWeightRange? {
    if (!heightMeters.isFinite() || heightMeters <= 0.0) return null
    val heightSquared = heightMeters * heightMeters
    if (!heightSquared.isFinite() || heightSquared <= 0.0) return null
    val minimumKg = 18.5 * heightSquared
    val maximumKg = 24.9 * heightSquared
    if (!minimumKg.isFinite() || !maximumKg.isFinite()) return null
    return HealthyWeightRange(minimumKg, maximumKg)
}

fun adultBmiReferenceLabel(bmi: Double): String = when {
    !bmi.isFinite() || bmi <= 0.0 -> "Unavailable"
    bmi < 18.5 -> "Below adult reference"
    bmi < 25.0 -> "Within adult reference"
    bmi < 30.0 -> "Above adult reference"
    else -> "Obesity range"
}

fun calculatePulsePressure(systolicMmHg: Double, diastolicMmHg: Double): Double = systolicMmHg - diastolicMmHg

fun dailyAverageBars(firstDay: LocalDate, days: Int, valuesByDay: Map<LocalDate, List<Float>>): List<HistoryBar> =
    (0 until days.coerceAtLeast(0)).map { offset ->
        val average = valuesByDay[firstDay.plusDays(offset.toLong())]?.takeIf { it.isNotEmpty() }?.average()?.toFloat()
        average?.let { HistoryBar(0f, it) } ?: HistoryBar(0f, 0f, hasValue = false)
    }
