package com.github.typingtanuki.healthdroido

import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class DashboardWidgetCacheTest {
    @Test
    fun roundTripsDashboardValuesAndNestedHistoryData() {
        val date = LocalDate.parse("2026-10-21")
        val widget =
            HealthWidget(
                title = "Blood pressure",
                value = "120/80 mmHg",
                supportingText = "09:30",
                hasPermission = true,
                history = listOf(HistoryBar(70f, 120f, average = 95f, label = "Today", sourceSummary = "Monitor")),
                historyLabel = "Daily range",
                source = "Monitor",
                updatedAt = "09:30",
                sourceComparisons =
                    listOf(
                        HealthSourceReading("source-2", "Other", Instant.parse("2026-10-21T09:30:00Z"), "121/81 mmHg"),
                    ),
                goalText = "Reference only",
                barItems = listOf(WellnessBarItem("Systolic", "120 mmHg", 0.5f)),
                historyTarget = 100f,
                scaleHistoryToDataRange = true,
                atAGlanceText = "Trend",
                weightTrend = WeightTrend(1, 2, listOf(WeightTrendPoint(1, 60.5, "Scale"))),
                historySourcesAvailable = true,
                historySourceAttributionRelevant = true,
                reviewNote = "Review note",
                vitalHistory =
                    listOf(
                        VitalMeasurementDay(
                            date,
                            listOf(VitalMeasurement(Instant.parse("2026-10-21T09:30:00Z"), "120/80 mmHg", "Monitor")),
                        ),
                    ),
                meter =
                    HealthWidgetMeter(
                        style = HealthWidgetMeterStyle.Arc,
                        segments =
                            listOf(
                                HealthWidgetMeterSegment(0.96f, HealthWidgetMeterColor.Gold),
                                HealthWidgetMeterSegment(0.5f, HealthWidgetMeterColor.Blue),
                            ),
                        averageMarkerFraction = 0.75f,
                        averageMarkerLabel = "14-night avg: 52 ms",
                    ),
            )
        val sleepDays = listOf(SleepDay("21", 7.5f, true), SleepDay("22", 0f, false))

        val encoded =
            assertNotNull(
                DashboardWidgetCache.encodeSnapshot(mapOf(HealthCategory.Vitals to listOf(widget)), sleepDays, 30),
            )
        val decoded = DashboardWidgetCache.decodeSnapshot(encoded)

        assertEquals(mapOf(HealthCategory.Vitals to listOf(widget)), decoded.widgets)
        assertEquals(sleepDays, decoded.sleepDays)
        assertEquals(30, decoded.historyDays)
    }

    @Test
    fun convertsCachedNestedTracksToSequentialSegments() {
        val legacySnapshot =
            """
            {"version":1,"widgets":{"Vitals":[{"title":"Sleep + app use · 24h","value":"8h / 4h","hasPermission":true,
            "meter":{"style":"Circle","segments":[],"tracks":[
              {"fraction":0.33333334,"color":"Blue"},
              {"fraction":0.16666667,"color":"Gold"}
            ]}}]},"sleepDays":[],"historyDays":14}
            """.trimIndent()

        val meter =
            DashboardWidgetCache
                .decodeSnapshot(legacySnapshot)
                .widgets[HealthCategory.Vitals]
                ?.single()
                ?.meter

        assertEquals(
            listOf(
                HealthWidgetMeterSegment(0.33333334f, HealthWidgetMeterColor.Blue),
                HealthWidgetMeterSegment(0.16666667f, HealthWidgetMeterColor.Gold),
            ),
            meter?.segments,
        )
        assertNull(meter?.averageMarkerFraction)
        assertNull(meter?.averageMarkerLabel)
    }

    @Test
    fun malformedOrUnsupportedSnapshotsAreDiscarded() {
        assertEquals(CachedDashboard(emptyMap(), emptyList()), DashboardWidgetCache.decodeSnapshot("not json"))
        assertEquals(CachedDashboard(emptyMap(), emptyList()), DashboardWidgetCache.decodeSnapshot("{\"version\":99}"))
    }
}
