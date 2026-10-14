package com.github.typingtanuki.healthdroido

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object MedicationNotebookStore {
    private const val PREFS = "medication_notebook"
    private const val ENTRIES = "entries"

    fun entries(context: Context): List<MedicationEntry> = readEntries(context).orEmpty()

    fun import(context: Context, imported: List<MedicationEntry>): Int? {
        val existing = readEntries(context) ?: return null
        val added = medicationEntriesNotAlreadySaved(existing, imported)
        if (added.isNotEmpty()) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(ENTRIES, serialize(existing + added))
                .apply()
        }
        return added.size
    }

    fun delete(context: Context, id: String): Boolean {
        val retained = (readEntries(context) ?: return false).filterNot { it.id == id }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(ENTRIES, serialize(retained))
            .apply()
        return true
    }

    private fun readEntries(context: Context): List<MedicationEntry>? = runCatching {
        val array = JSONArray(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(ENTRIES, "[]"))
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            MedicationEntry(
                item.getString("id"),
                item.getString("name"),
                item.optString("amount").takeIf(String::isNotEmpty),
                item.optString("unit").takeIf(String::isNotEmpty),
                item.optString("directions").takeIf(String::isNotEmpty),
                item.getString("dispensedOn"),
                item.optString("pharmacy").takeIf(String::isNotEmpty),
            )
        }.sortedByDescending { it.dispensedOn }
    }.getOrNull()

    private fun serialize(entries: List<MedicationEntry>) = JSONArray().apply {
        entries.forEach { entry ->
            put(JSONObject().put("id", entry.id).put("name", entry.name).put("dispensedOn", entry.dispensedOn)
                .apply {
                    entry.amount?.let { put("amount", it) }
                    entry.unit?.let { put("unit", it) }
                    entry.directions?.let { put("directions", it) }
                    entry.pharmacy?.let { put("pharmacy", it) }
                })
        }
    }.toString()
}
