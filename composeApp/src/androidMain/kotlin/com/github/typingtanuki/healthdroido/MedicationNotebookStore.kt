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

    fun update(context: Context, updated: MedicationEntry): Boolean {
        val current = readEntries(context) ?: return false
        if (current.none { it.id == updated.id }) return false
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(ENTRIES, serialize(current.map { if (it.id == updated.id) updated else it }))
            .commit()
    }

    fun delete(context: Context, id: String): Boolean {
        val retained = (readEntries(context) ?: return false).filterNot { it.id == id }
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(ENTRIES, serialize(retained))
            .commit()
    }

    private fun readEntries(context: Context): List<MedicationEntry>? = runCatching {
        val array = JSONArray(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(ENTRIES, "[]"))
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val reminder = item.optJSONObject("reminder")
            val plan = reminder?.let {
                createMedicationReminderPlan(
                    it.getString("startDate"),
                    it.getString("endDate"),
                    (0 until it.getJSONArray("times").length()).joinToString(",") { index -> it.getJSONArray("times").getString(index) },
                )
            }
            MedicationEntry(
                item.getString("id"),
                item.getString("name"),
                item.optString("amount").takeIf(String::isNotEmpty),
                item.optString("unit").takeIf(String::isNotEmpty),
                item.optString("directions").takeIf(String::isNotEmpty),
                item.optString("dispensedOn").takeIf(String::isNotEmpty),
                item.optString("pharmacy").takeIf(String::isNotEmpty),
                useStatus = runCatching { MedicationUseStatus.valueOf(item.optString("useStatus")) }
                    .getOrDefault(MedicationUseStatus.Unknown),
                reminderPlan = plan,
                remindersPaused = item.optBoolean("remindersPaused", false),
                recordType = runCatching { MedicationRecordType.valueOf(item.optString("recordType")) }
                    .getOrDefault(MedicationRecordType.Prescription),
                useStartDate = item.optString("useStartDate").takeIf(String::isNotEmpty),
                useEndDate = item.optString("useEndDate").takeIf(String::isNotEmpty),
                recordedBy = item.optString("recordedBy").takeIf(String::isNotEmpty),
                productCode = item.optString("productCode").takeIf(String::isNotEmpty),
                doseEvents = readDoseEvents(item),
            )
        }.sortedByDescending { it.dispensedOn ?: it.useStartDate.orEmpty() }
    }.getOrNull()

    private fun readDoseEvents(item: JSONObject): List<MedicationDoseEvent> =
        item.optJSONArray("doseEvents")?.let { array ->
            (0 until array.length()).mapNotNull { index ->
                runCatching {
                    val event = array.getJSONObject(index)
                    val date = event.getString("date")
                    val time = event.getString("time")
                    require(java.time.LocalDate.parse(date).toString() == date)
                    require(time.matches(Regex("[0-2][0-9]:[0-5][0-9]")))
                    require(java.time.LocalTime.parse(time).toString() == time)
                    MedicationDoseEvent(date, time, MedicationDoseStatus.valueOf(event.getString("status")))
                }.getOrNull()
            }.distinctBy { it.date to it.time }
        }.orEmpty()

    private fun serialize(entries: List<MedicationEntry>) = JSONArray().apply {
        entries.forEach { entry ->
            put(JSONObject().put("id", entry.id).put("name", entry.name).put("recordType", entry.recordType.name)
                .apply {
                    entry.dispensedOn?.let { put("dispensedOn", it) }
                    entry.amount?.let { put("amount", it) }
                    entry.unit?.let { put("unit", it) }
                    entry.directions?.let { put("directions", it) }
                    entry.pharmacy?.let { put("pharmacy", it) }
                    entry.useStartDate?.let { put("useStartDate", it) }
                    entry.useEndDate?.let { put("useEndDate", it) }
                    entry.recordedBy?.let { put("recordedBy", it) }
                    entry.productCode?.let { put("productCode", it) }
                    put("useStatus", entry.useStatus.name)
                    put("remindersPaused", entry.remindersPaused)
                    put("doseEvents", JSONArray().apply {
                        entry.doseEvents.forEach { event ->
                            put(JSONObject().put("date", event.date).put("time", event.time).put("status", event.status.name))
                        }
                    })
                    entry.reminderPlan?.let { plan ->
                        put("reminder", JSONObject().put("startDate", plan.startDate).put("endDate", plan.endDate)
                            .put("times", JSONArray(plan.times)))
                    }
                })
        }
    }.toString()
}
