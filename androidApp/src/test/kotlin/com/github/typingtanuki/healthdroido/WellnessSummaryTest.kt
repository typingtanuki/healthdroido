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
        assertEquals("example.unknown", healthSourceLabel("example.unknown", null))
    }

    @Test
    fun comparesNearbyReadingsFromOtherSourcesWithoutMergingRecords() {
        val center = java.time.Instant.parse("2026-10-18T10:00:00Z")
        val primary = HealthSourceReading("source.a", "A", center, "70 bpm")
        val candidates = listOf(
            HealthSourceReading("source.a", "A", center.plusSeconds(10), "71 bpm"),
            HealthSourceReading("source.b", "B", center.minusSeconds(300), "70 bpm"),
            HealthSourceReading("source.b", "B", center.minusSeconds(240), "71 bpm"),
            HealthSourceReading("source.c", "C", center.plusSeconds(300), "70 bpm"),
            HealthSourceReading("source.d", "D", center.plusSeconds(301), "72 bpm"),
            HealthSourceReading("source.e", "E", center.plusSeconds(30), "70 bpm"),
        )

        val comparison = nearbyHealthSourceReadings(primary, candidates)

        assertEquals(listOf("B", "B", "A", "E", "C"), comparison.map { it.sourceLabel })
        assertEquals(5, comparison.size)
    }

    @Test
    fun doesNotCreateAComparisonWithoutAnotherNearbySource() {
        val reading = HealthSourceReading("source.a", "A", java.time.Instant.EPOCH, "70 bpm")
        assertEquals(emptyList(), nearbyHealthSourceReadings(reading, listOf(reading)))
    }

    @Test
    fun labelsMissingSourceMetadataExplicitly() {
        assertEquals("Unknown source", healthSourceLabel("", null))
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
