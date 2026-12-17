package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MedicationNotebookTest {
    @Test
    fun repeatedScansOnlyAddPreviouslyUnseenDispensingRecords() {
        val saved = MedicationEntry("saved", "薬A", "1", "錠", null, "2026-10-14", null)
        val new = MedicationEntry("new", "薬B", "2", "包", null, "2026-10-14", "薬局")

        assertEquals(listOf(new), medicationEntriesNotAlreadySaved(listOf(saved), listOf(saved, new, new)))
    }

    @Test
    fun parsesDispensingRecordAndJapaneseEraDate() {
        val result =
            parseMedicationQrPayloads(
                listOf(
                    "JAHISTC08,1\n5,R020410,1\n11,ひまわり薬局,,,,,,,1\n201,1,テスト錠,2,錠,1,,1,,,,\n301,1,毎食後,5,日分,1,1,,1",
                ),
            )

        val entry = assertIs<MedicationQrParseResult.Complete>(result).entries.single()
        assertEquals("2020-04-10", entry.dispensedOn)
        assertEquals("テスト錠", entry.name)
        assertEquals("2", entry.amount)
        assertEquals("錠", entry.unit)
        assertEquals("毎食後", entry.directions)
        assertEquals("ひまわり薬局", entry.pharmacy)
        val legacyId =
            listOf(
                entry.dispensedOn.orEmpty(),
                entry.pharmacy.orEmpty(),
                "1",
                entry.name,
                entry.amount.orEmpty(),
                entry.unit.orEmpty(),
                "",
                entry.directions.orEmpty(),
            ).joinToString("") { "${it.length}:$it" } + "|0"
        assertEquals(legacyId, entry.id)
    }

    @Test
    fun importsOtcOnlyEntriesWithoutInventingDispensingOrCurrentUse() {
        val result =
            parseMedicationQrPayloads(
                listOf("JAHISTC08,2\n3,バファリンA,20260411,20260414,2,1,4987107609229"),
            )
        val entry = assertIs<MedicationQrParseResult.Complete>(result).entries.single()
        assertEquals(MedicationRecordType.OverTheCounter, entry.recordType)
        assertEquals("バファリンA", entry.name)
        assertEquals("2026-04-11", entry.useStartDate)
        assertEquals("2026-04-14", entry.useEndDate)
        assertEquals("2", entry.recordedBy)
        assertEquals("4987107609229", entry.productCode)
        assertEquals(null, entry.dispensedOn)
        assertEquals(MedicationUseStatus.Unknown, entry.useStatus)
    }

    @Test
    fun rejectsMalformedOtcDatesAndCreatorCodes() {
        assertIs<MedicationQrParseResult.Invalid>(
            parseMedicationQrPayloads(listOf("JAHISTC08,2\n3,薬A,20260414,20260411,2,,")),
        )
        assertIs<MedicationQrParseResult.Invalid>(
            parseMedicationQrPayloads(listOf("JAHISTC08,2\n3,薬A,,,3,,")),
        )
    }

    @Test
    fun waitsForAllDistinctDataPartsThenCombinesTheirRecords() {
        val first = "JAHISTC08,1\n5,20261014,1\n201,1,薬A,1,錠,1,,1,,,,\n911,12345678901234,2,1"
        val second = "JAHISTC08,1\n301,1,朝食後,3,日分,1,1,,1\n911,12345678901234,2,2"

        assertEquals(MedicationQrParseResult.NeedsMoreParts(2, 1), parseMedicationQrPayloads(listOf(first)))
        val entry =
            assertIs<MedicationQrParseResult.Complete>(
                parseMedicationQrPayloads(listOf(second, first)),
            ).entries.single()
        assertEquals("薬A", entry.name)
        assertEquals("朝食後", entry.directions)
    }

    @Test
    fun joinsJahis24QrFragmentsSplitInsideCsvRecords() {
        val first = "JAHISTC07,1\r\n5,20261013,1\r\n11,ひまわり薬局,,,,,,,1\r\n51"
        val second = ",すぎのこクリニック,14,1,5211040,1\r\n55,担当者,,1\r\n201,1,テスト薬,10,g,4,12345,1\r\n301,1,1日1回,1,調剤,5,1,,1\r\n"

        assertEquals(MedicationQrParseResult.NeedsMoreParts(null, 1), parseMedicationQrPayloads(listOf(first)))
        val entry =
            assertIs<MedicationQrParseResult.Complete>(
                parseMedicationQrPayloads(listOf(first, second)),
            ).entries.single()
        assertEquals("テスト薬", entry.name)
        assertEquals("ひまわり薬局", entry.pharmacy)
        assertEquals("1日1回", entry.directions)
    }

    @Test
    fun reminderSchedulesRequireExplicitValidDatesAndTimes() {
        val plan = createMedicationReminderPlan("2026-10-14", "2026-10-20", "20:30, 08:00")
        assertEquals(listOf("08:00", "20:30"), plan.times)
        assertFailsWith<IllegalArgumentException> { createMedicationReminderPlan("2026-10-20", "2026-10-14", "08:00") }
        assertFailsWith<IllegalArgumentException> { createMedicationReminderPlan("2026-10-14", "2026-10-20", "8:00") }
        assertFailsWith<IllegalArgumentException> {
            createMedicationReminderPlan(
                "2026-10-14",
                "2026-10-20",
                "08:00,08:00",
            )
        }
    }

    @Test
    fun lateReminderIsAllowedForUpToOneDayButNeverBeforeDue() {
        val trigger = 1_000_000L
        assertFalse(medicationReminderWasNotifiedInTime(trigger - 1, trigger))
        assertTrue(medicationReminderWasNotifiedInTime(trigger + 24 * 60 * 60_000L, trigger))
        assertFalse(medicationReminderWasNotifiedInTime(trigger + 24 * 60 * 60_000L + 1, trigger))
    }

    @Test
    fun findsOnlyDueMedicationRemindersWithinTheLateWindow() {
        val zone = java.time.ZoneId.of("UTC")
        val now =
            java.time.LocalDateTime
                .parse("2026-10-15T09:00:00")
                .atZone(zone)
                .toInstant()
                .toEpochMilli()
        val plan = createMedicationReminderPlan("2026-10-14", "2026-10-15", "09:30")
        val entry =
            MedicationEntry(
                "id",
                "薬",
                null,
                null,
                null,
                null,
                null,
                useStatus = MedicationUseStatus.Current,
                reminderPlan = plan,
            )

        assertEquals(
            listOf(LocalDate.parse("2026-10-14") to "09:30"),
            missedMedicationReminderOccurrences(entry, now, zone),
        )
        assertTrue(entry.doseEvents.isEmpty())
        assertTrue(missedMedicationReminderOccurrences(entry.copy(remindersPaused = true), now, zone).isEmpty())
        assertTrue(
            missedMedicationReminderOccurrences(
                entry.copy(reminderPlan = createMedicationReminderPlan("2026-10-10", "2026-10-13", "09:30")),
                now,
                zone,
            ).isEmpty(),
        )
    }

    @Test
    fun scheduledDoseStatusIsExplicitCorrectableAndNeverInferred() {
        val plan = createMedicationReminderPlan("2026-10-14", "2026-10-20", "08:00, 20:00")
        val date = LocalDate.parse("2026-10-15")
        val entry =
            MedicationEntry(
                id = "medicine",
                name = "Medicine",
                amount = null,
                unit = null,
                directions = "take as directed",
                dispensedOn = null,
                pharmacy = null,
                useStatus = MedicationUseStatus.Current,
                reminderPlan = plan,
            )

        assertEquals(MedicationDoseStatus.Unconfirmed, medicationDoseStatus(entry, date, "08:00"))
        assertTrue(entry.doseEvents.isEmpty())
        val taken = recordMedicationDoseStatus(entry, date, "08:00", MedicationDoseStatus.Taken)!!
        val corrected = recordMedicationDoseStatus(taken, date, "08:00", MedicationDoseStatus.Skipped)!!
        val explicitUnconfirmed =
            recordMedicationDoseStatus(
                corrected,
                date,
                "08:00",
                MedicationDoseStatus.Unconfirmed,
            )!!

        assertEquals(MedicationDoseStatus.Unconfirmed, medicationDoseStatus(explicitUnconfirmed, date, "08:00"))
        assertEquals(1, explicitUnconfirmed.doseEvents.size)
        assertNull(recordMedicationDoseStatus(entry, date, "09:00", MedicationDoseStatus.Taken))
        assertNull(
            recordMedicationDoseStatus(entry, LocalDate.parse("2026-10-21"), "08:00", MedicationDoseStatus.Taken),
        )
        assertNull(recordMedicationDoseStatus(entry, date, "8:00", MedicationDoseStatus.Taken))
        assertNull(recordMedicationDoseStatus(entry, date, "08:00:00", MedicationDoseStatus.Taken))
    }

    @Test
    fun remindersOnlyRunForUserConfirmedCurrentUnpausedCoursesWithinDates() {
        val plan = createMedicationReminderPlan("2026-10-14", "2026-10-20", "08:00")
        val entry = MedicationEntry("id", "薬", null, null, null, "2026-10-14", null, reminderPlan = plan)
        assertFalse(medicationReminderEligible(entry, LocalDate.parse("2026-10-15")))
        assertTrue(
            medicationReminderEligible(
                entry.copy(useStatus = MedicationUseStatus.Current),
                LocalDate.parse("2026-10-14"),
            ),
        )
        assertTrue(
            medicationReminderEligible(
                entry.copy(useStatus = MedicationUseStatus.Current),
                LocalDate.parse("2026-10-20"),
            ),
        )
        assertTrue(
            medicationReminderEligible(
                entry.copy(useStatus = MedicationUseStatus.Current),
                LocalDate.parse("2026-10-15"),
            ),
        )
        assertFalse(
            medicationReminderEligible(
                entry.copy(useStatus = MedicationUseStatus.Current),
                LocalDate.parse("2026-10-13"),
            ),
        )
        assertFalse(
            medicationReminderEligible(
                entry.copy(useStatus = MedicationUseStatus.Current, remindersPaused = true),
                LocalDate.parse("2026-10-15"),
            ),
        )
        assertFalse(
            medicationReminderEligible(
                entry.copy(useStatus = MedicationUseStatus.Current),
                LocalDate.parse("2026-10-21"),
            ),
        )
    }

    @Test
    fun rejectsDuplicateSplitPartsUnsupportedVersionsAndInvalidDates() {
        val part = "JAHISTC08,1\n911,12345678901234,2,1"
        assertIs<MedicationQrParseResult.Invalid>(parseMedicationQrPayloads(listOf(part, part)))
        assertIs<MedicationQrParseResult.Invalid>(parseMedicationQrPayloads(listOf("JAHISTC99,1")))
        assertIs<MedicationQrParseResult.Invalid>(
            parseMedicationQrPayloads(listOf("JAHISTC08,1\n5,20260230,1\n201,1,薬A,1,錠,1,,1")),
        )
        assertIs<MedicationQrParseResult.Invalid>(
            parseMedicationQrPayloads(listOf("JAHISTC08,1\n5,H320101,1\n201,1,薬A,1,錠,1,,1")),
        )
    }
}
