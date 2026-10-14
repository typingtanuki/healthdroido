package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class MedicationNotebookTest {
    @Test
    fun repeatedScansOnlyAddPreviouslyUnseenDispensingRecords() {
        val saved = MedicationEntry("saved", "薬A", "1", "錠", null, "2026-10-14", null)
        val new = MedicationEntry("new", "薬B", "2", "包", null, "2026-10-14", "薬局")

        assertEquals(listOf(new), medicationEntriesNotAlreadySaved(listOf(saved), listOf(saved, new, new)))
    }

    @Test
    fun parsesDispensingRecordAndJapaneseEraDate() {
        val result = parseMedicationQrPayloads(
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
    }

    @Test
    fun waitsForAllDistinctDataPartsThenCombinesTheirRecords() {
        val first = "JAHISTC08,1\n5,20261014,1\n201,1,薬A,1,錠,1,,1,,,,\n911,12345678901234,2,1"
        val second = "JAHISTC08,1\n301,1,朝食後,3,日分,1,1,,1\n911,12345678901234,2,2"

        assertEquals(MedicationQrParseResult.NeedsMoreParts(2, 1), parseMedicationQrPayloads(listOf(first)))
        val entry = assertIs<MedicationQrParseResult.Complete>(parseMedicationQrPayloads(listOf(second, first))).entries.single()
        assertEquals("薬A", entry.name)
        assertEquals("朝食後", entry.directions)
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
