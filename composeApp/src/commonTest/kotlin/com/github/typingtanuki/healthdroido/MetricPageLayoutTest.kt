package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MetricPageLayoutTest {
    @Test
    fun vitalsMapToTheThreeRequestedBands() {
        val expected =
            mapOf(
                "Personal trends" to VitalBand.OVERNIGHT_AUTONOMIC,
                "Overnight vital trends" to VitalBand.OVERNIGHT_AUTONOMIC,
                "Last night's HRV" to VitalBand.OVERNIGHT_AUTONOMIC,
                "Heart-rate variability" to VitalBand.OVERNIGHT_AUTONOMIC,
                "Resting heart rate" to VitalBand.OVERNIGHT_AUTONOMIC,
                "HRV baseline" to VitalBand.OVERNIGHT_AUTONOMIC,
                "Resting heart-rate baseline" to VitalBand.OVERNIGHT_AUTONOMIC,
                "Heart rate" to VitalBand.CARDIORESPIRATORY,
                "Respiratory rate" to VitalBand.CARDIORESPIRATORY,
                "Oxygen saturation" to VitalBand.CARDIORESPIRATORY,
                "Oxygen saturation meter" to VitalBand.CARDIORESPIRATORY,
                "VO₂ max" to VitalBand.CARDIORESPIRATORY,
                "Blood pressure" to VitalBand.EPISODIC_TARGETED,
                "Pulse pressure" to VitalBand.EPISODIC_TARGETED,
                "Blood glucose" to VitalBand.EPISODIC_TARGETED,
                "Body temperature" to VitalBand.EPISODIC_TARGETED,
            )

        expected.forEach { (title, band) -> assertEquals(band, vitalBandForTitle(title), title) }
        assertEquals(
            listOf(
                "Personal trends",
                "Overnight vital trends",
                "Last night's HRV",
                "Heart-rate variability",
                "Resting heart rate",
                "HRV baseline",
                "Resting heart-rate baseline",
            ),
            expected.filterValues { it == VitalBand.OVERNIGHT_AUTONOMIC }.keys.sortedBy(::vitalWidgetOrder),
        )
        assertEquals(
            listOf("Heart rate", "Respiratory rate", "Oxygen saturation", "Oxygen saturation meter", "VO₂ max"),
            expected.filterValues { it == VitalBand.CARDIORESPIRATORY }.keys.sortedBy(::vitalWidgetOrder),
        )
        assertEquals(
            listOf("Blood pressure", "Pulse pressure", "Blood glucose", "Body temperature"),
            expected.filterValues { it == VitalBand.EPISODIC_TARGETED }.keys.sortedBy(::vitalWidgetOrder),
        )
    }

    @Test
    fun episodicVitalsAndBodySnapshotMetricsAreExplicitlyGrouped() {
        assertTrue(isEpisodicVitalTitle("Blood pressure"))
        assertTrue(isEpisodicVitalTitle("Pulse pressure"))
        assertTrue(isEpisodicVitalTitle("Blood glucose"))
        assertTrue(isEpisodicVitalTitle("Body temperature"))
        assertFalse(isEpisodicVitalTitle("Heart rate"))
        assertTrue(shouldCollapseEpisodicVital(hasPermission = true, hasData = false, isLoading = false))
        assertTrue(shouldCollapseEpisodicVital(hasPermission = false, hasData = false, isLoading = false))
        assertTrue(shouldCollapseEpisodicVital(hasPermission = false, hasData = true, isLoading = false))
        assertFalse(shouldCollapseEpisodicVital(hasPermission = true, hasData = true, isLoading = false))
        assertFalse(shouldCollapseEpisodicVital(hasPermission = true, hasData = false, isLoading = true))

        val snapshotTitles =
            listOf(
                "Basal metabolic rate",
                "Body water mass",
                "Bone mass",
                "Adult BMI reference weight range",
                "Adult BMI",
                "Height",
            )
        assertTrue(snapshotTitles.all(::isBodySnapshotMetricTitle))
        assertEquals(
            listOf(
                "Height",
                "Adult BMI",
                "Adult BMI reference weight range",
                "Bone mass",
                "Body water mass",
                "Basal metabolic rate",
            ),
            snapshotTitles.sortedBy(::bodySnapshotMetricOrder),
        )
        assertFalse(isBodySnapshotMetricTitle("Weight"))
        val trendTitles =
            listOf(
                "Lean mass · 90d",
                "Body fat · 90d",
                "Lean body mass",
                "Body fat",
                "Weight change · 90d",
                "Weight",
            )
        assertEquals(
            listOf("Weight", "Weight change · 90d", "Body fat", "Lean body mass", "Body fat · 90d", "Lean mass · 90d"),
            trendTitles.sortedBy(::bodyTrendWidgetOrder),
        )
    }
}
