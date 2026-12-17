package com.github.typingtanuki.healthdroido

import org.json.JSONArray
import org.json.JSONObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MedicationNotebookStoreTest {
    @Test
    fun malformedEntryDoesNotHideValidEntries() {
        val encoded =
            JSONArray()
                .put(JSONObject().put("id", "good").put("name", "Medicine"))
                .put(JSONObject().put("id", "bad").put("name", "Broken").put("reminder", JSONObject()))
                .put(JSONObject().put("id", "bad-dose").put("name", "Broken dose").put("doseEvents", "not-an-array"))
                .put(JSONObject().put("id", "null-dose").put("name", "Null dose").put("doseEvents", JSONObject.NULL))
                .toString()

        assertEquals(listOf("good"), MedicationNotebookStore.decodeEntries(encoded)?.map { it.id })
        assertNull(MedicationNotebookStore.decodeEntries("not-json"))
    }
}
