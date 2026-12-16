package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExploratoryComparisonsTest {
    @Test
    fun scatteredComparisonsAreRecognizedForTheUnifiedPage() {
        assertTrue(
            listOf(
                "Daily context + sleep + vitals · exploratory",
                "Daily context + sleep · exploratory",
                "Sleep + next-morning vitals · exploratory",
                "Exercise + next sleep",
                "Workout days + next-night sleep · exploratory",
                "Screen time + sleep · exploratory",
                "Caffeine timing + sleep · exploratory",
                "Weather + sleep · exploratory",
            ).all(::isExploratoryComparisonWidget),
        )
    }

    @Test
    fun primaryMetricCardsAreNotClassifiedAsExploratoryComparisons() {
        assertFalse(isExploratoryComparisonWidget("Heart rate"))
        assertFalse(isExploratoryComparisonWidget("Last sleep"))
    }

    @Test
    fun coverageDistinguishesBaselineProgressFromUnmetGroupEligibility() {
        assertEquals(
            "Collecting baseline · 8/14 paired nights",
            pairedCoverageLabel(8, 30, 14, "nights", eligible = false),
        )
        assertEquals(
            "20/30 paired nights · eligibility thresholds not met",
            pairedCoverageLabel(20, 30, 14, "nights", eligible = false),
        )
        assertEquals(
            "20/30 paired nights",
            pairedCoverageLabel(20, 30, 14, "nights", eligible = true),
        )
    }
}
