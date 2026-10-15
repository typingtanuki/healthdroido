package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals

class WellnessSummaryTest {
    @Test
    fun aggregatesDailyUsagePerAppAndOrdersByTime() {
        assertEquals(
            listOf(AppUsageSummary("app.a", 180_000L), AppUsageSummary("app.b", 120_000L)),
            aggregateAppUsage(
                listOf(
                    AppUsageSummary("app.a", 60_000L),
                    AppUsageSummary("app.b", 120_000L),
                    AppUsageSummary("app.a", 120_000L),
                    AppUsageSummary("app.empty", 0L),
                ),
            ),
        )
    }

    @Test
    fun healthSourceLabelsPreferFriendlyKnownAndInstalledNames() {
        assertEquals("Health Connect", healthSourceLabel("com.android.healthconnect", "com.android.healthconnect"))
        assertEquals("Garmin Connect", healthSourceLabel("com.garmin.android", null))
        assertEquals("Fitness App", healthSourceLabel("example.fitness", "Fitness App"))
        assertEquals("unknown", healthSourceLabel("example.unknown", null))
    }

    @Test
    fun barFractionsUseTotalAndHandleEmptyTotals() {
        assertEquals(0.25f, wellnessBarFraction(25L, 100L))
        assertEquals(0f, wellnessBarFraction(25L, 0L))
        assertEquals(1f, wellnessBarFraction(150L, 100L))
    }

    @Test
    fun skipsAmbientNotifications() {
        assertEquals(false, shouldCountNotification(isAmbient = true))
        assertEquals(true, shouldCountNotification(isAmbient = false))
    }

    @Test
    fun aggregatesNotificationCountsPerAppAndOrdersByCount() {
        assertEquals(
            listOf(AppCountSummary("app.a", 7), AppCountSummary("app.b", 4)),
            aggregateAppCounts(
                listOf(AppCountSummary("app.b", 4), AppCountSummary("app.a", 3), AppCountSummary("app.a", 4)),
            ),
        )
    }

    @Test
    fun formatsUsageDurationsToWholeMinutes() {
        assertEquals("<1 min", formatUsageDuration(59_999L))
        assertEquals("0 min", formatUsageDuration(0L))
        assertEquals("59 min", formatUsageDuration(3_599_999L))
        assertEquals("1h 1m", formatUsageDuration(3_660_000L))
    }

}
