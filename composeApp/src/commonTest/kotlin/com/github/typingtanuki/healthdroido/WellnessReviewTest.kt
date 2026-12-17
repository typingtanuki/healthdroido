package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals

class WellnessReviewTest {
    @Test
    fun collectsOnlyCurrentVisibleReviewFindings() {
        val sleepFinding =
            HealthWidget(
                "Sleep baseline",
                "5.5 h/night",
                "Recent vs previous week",
                hasPermission = true,
                reviewNote = "Review sleep change",
            )
        val widgets =
            mapOf(
                HealthCategory.Sleep to listOf(sleepFinding),
                HealthCategory.Vitals to
                    listOf(
                        HealthWidget(
                            "HRV baseline",
                            null,
                            "Missing today",
                            hasPermission = true,
                            reviewNote = "No current reading",
                        ),
                        HealthWidget(
                            "Resting heart rate",
                            "60 bpm",
                            null,
                            hasPermission = false,
                            reviewNote = "Not permitted",
                        ),
                    ),
            )

        assertEquals(
            listOf(ReviewWidget(HealthCategory.Sleep, sleepFinding, "Review sleep change")),
            collectReviewWidgets(widgets, emptySet(), dataReady = true, optedIn = true),
        )
        assertEquals(
            emptyList(),
            collectReviewWidgets(
                widgets,
                setOf(widgetVisibilityKey(HealthCategory.Sleep, sleepFinding)),
                dataReady = true,
                optedIn = true,
            ),
        )
        assertEquals(emptyList(), collectReviewWidgets(widgets, emptySet(), dataReady = false, optedIn = true))
        assertEquals(emptyList(), collectReviewWidgets(widgets, emptySet(), dataReady = true))
    }
}
