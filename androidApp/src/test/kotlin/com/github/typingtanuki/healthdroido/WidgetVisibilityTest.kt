package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals

class WidgetVisibilityTest {
    @Test
    fun hideEmptyLeavesZeroPermissionAndLoadingWidgetsVisible() {
        val widgets =
            mapOf(
                HealthCategory.Activity to
                    listOf(
                        HealthWidget("Empty", null, null, hasPermission = true),
                        HealthWidget("Permission needed", null, null, hasPermission = false),
                        HealthWidget("Zero", "0 steps", null, hasPermission = true),
                        HealthWidget("Loading", null, null, hasPermission = true, isLoading = true),
                    ),
            )

        assertEquals(
            setOf("Activity:Empty"),
            widgetKeysWithoutData(widgets, wellnessAvailable = false, metricsLoading = false, metricsLoadError = null),
        )
        assertEquals(
            emptySet(),
            widgetKeysWithoutData(widgets, wellnessAvailable = false, metricsLoading = true, metricsLoadError = null),
        )
        assertEquals(
            emptySet(),
            widgetKeysWithoutData(
                widgets,
                wellnessAvailable = false,
                metricsLoading = false,
                metricsLoadError = "failed",
            ),
        )
    }
}
