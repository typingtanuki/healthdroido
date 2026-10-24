package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class LoggedHealthSummariesTest {
    @Test
    fun sumsOnlyPositiveFiniteLoggedValuesAndDoesNotFillMissingDates() {
        val firstDate = LocalDate.parse("2026-10-01")
        val totals = sumLoggedDailyAmounts(
            firstDate,
            3,
            listOf(
                LoggedDailyAmount(firstDate, 0.5),
                LoggedDailyAmount(firstDate, 0.25),
                LoggedDailyAmount(firstDate.plusDays(2), 1.0),
                LoggedDailyAmount(firstDate.plusDays(1), 0.0),
                LoggedDailyAmount(firstDate.plusDays(1), Double.NaN),
                LoggedDailyAmount(firstDate.minusDays(1), 2.0),
                LoggedDailyAmount(firstDate.plusDays(3), 2.0),
            ),
        )

        assertEquals(mapOf(firstDate to 0.75, firstDate.plusDays(2) to 1.0), totals)
    }
}
