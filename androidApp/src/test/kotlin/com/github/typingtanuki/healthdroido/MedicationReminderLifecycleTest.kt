package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MedicationReminderLifecycleTest {
    @Test
    fun onlyPostsEnabledUndeliveredReminder() {
        assertTrue(shouldPostMedicationReminder(alreadyDelivered = false, notificationsEnabled = true))
        assertFalse(shouldPostMedicationReminder(alreadyDelivered = true, notificationsEnabled = true))
        assertFalse(shouldPostMedicationReminder(alreadyDelivered = false, notificationsEnabled = false))
    }
}
