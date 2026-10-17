package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class HealthConnectMedicationPagingTest {
    @Test
    fun acceptsDistinctPageTokens() {
        val seenTokens = mutableSetOf<String>()

        assertEquals("next-1", requireNewMedicationPageToken("next-1", seenTokens))
        assertEquals("next-2", requireNewMedicationPageToken("next-2", seenTokens))
    }

    @Test
    fun rejectsRepeatedPageTokens() {
        val seenTokens = mutableSetOf("repeated")

        assertFailsWith<IllegalStateException> {
            requireNewMedicationPageToken("repeated", seenTokens)
        }
    }
}
