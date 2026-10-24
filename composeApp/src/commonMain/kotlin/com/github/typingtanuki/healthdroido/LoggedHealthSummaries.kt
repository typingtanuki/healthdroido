package com.github.typingtanuki.healthdroido

import java.time.LocalDate

data class LoggedDailyAmount(val date: LocalDate, val value: Double)

fun sumLoggedDailyAmounts(firstDate: LocalDate, days: Int, records: List<LoggedDailyAmount>): Map<LocalDate, Double> =
    records.filter { it.value.isFinite() && it.value > 0.0 && it.date >= firstDate && it.date < firstDate.plusDays(days.toLong()) }
        .groupBy { it.date }
        .mapValues { (_, values) -> values.sumOf { it.value } }
