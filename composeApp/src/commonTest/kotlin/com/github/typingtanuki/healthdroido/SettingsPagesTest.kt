package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsPagesTest {
    @Test
    fun listsOnlyAvailableSettingsPagesInNavigationOrder() {
        assertEquals(
            listOf("Permissions", "Targets and alerts", "Widgets", "Tracking", "Navigation"),
            availableSettingsPages(
                permissions = true,
                targets = true,
                widgets = true,
                tracking = true,
                historyAccessAvailable = false,
                historyAccessGranted = false,
            ),
        )
        assertEquals(
            listOf("Permissions", "Navigation"),
            availableSettingsPages(false, false, false, false, true, false),
        )
        assertEquals(listOf("Navigation"), availableSettingsPages(false, false, false, false, false, false))
    }

    @Test
    fun exposesOptionalHealthReviewSettingsOnlyWhenAvailable() {
        assertEquals(
            listOf("Health insights", "Navigation"),
            availableSettingsPages(false, false, false, false, false, false, healthInsights = true),
        )
    }
}
