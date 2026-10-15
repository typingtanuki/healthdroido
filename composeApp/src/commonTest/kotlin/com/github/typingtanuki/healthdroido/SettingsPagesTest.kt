package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsPagesTest {
    @Test
    fun listsOnlyAvailableSettingsPagesInNavigationOrder() {
        assertEquals(
            listOf("Permissions", "Targets", "Widgets", "Tracking", "Weather"),
            availableSettingsPages(
                permissions = true,
                targets = true,
                widgets = true,
                tracking = true,
                weather = true,
                historyAccessAvailable = false,
                historyAccessGranted = false,
            ),
        )
        assertEquals(listOf("Permissions"), availableSettingsPages(false, false, false, false, false, true, false))
        assertEquals(emptyList(), availableSettingsPages(false, false, false, false, false, false, false))
    }
}
