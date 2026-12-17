package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MedicationReminderLifecycleTest {
    @Test
    fun onlyPostsEnabledUndeliveredReminder() {
        assertTrue(shouldPostMedicationReminder(alreadyDelivered = false, notificationsEnabled = true))
        assertFalse(shouldPostMedicationReminder(alreadyDelivered = true, notificationsEnabled = true))
        assertFalse(shouldPostMedicationReminder(alreadyDelivered = false, notificationsEnabled = false))
    }

    @Test
    fun missedOccurrenceIsEligibleAndPostGateAllowsRetryAfterNotificationsReturn() {
        val zone = ZoneId.of("UTC")
        val now =
            LocalDate
                .parse("2026-10-15")
                .atTime(9, 0)
                .atZone(zone)
                .toInstant()
                .toEpochMilli()
        val entry =
            MedicationEntry(
                "id",
                "Medicine",
                null,
                null,
                null,
                null,
                null,
                useStatus = MedicationUseStatus.Current,
                reminderPlan = createMedicationReminderPlan("2026-10-14", "2026-10-15", "08:00"),
            )

        val missed = missedMedicationReminderOccurrences(entry, now, zone)
        assertEquals(listOf(LocalDate.parse("2026-10-15") to "08:00"), missed)
        assertFalse(shouldPostMedicationReminder(alreadyDelivered = false, notificationsEnabled = false))
        assertTrue(shouldPostMedicationReminder(alreadyDelivered = false, notificationsEnabled = true))
    }
}
