package com.github.typingtanuki.healthdroido

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object MedicationNotebookStore {
    private const val PREFS = "medication_notebook"
    private const val ENTRIES = "entries"

    fun entries(context: Context): List<MedicationEntry> = readEntries(context).orEmpty()

    fun import(
        context: Context,
        imported: List<MedicationEntry>,
    ): Int? {
        val existing = readEntries(context) ?: return null
        if (hasMalformedEntries(context)) return null
        val added = medicationEntriesNotAlreadySaved(existing, imported)
        if (added.isNotEmpty()) {
            context
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(ENTRIES, serialize(existing + added))
                .apply()
        }
        return added.size
    }

    fun update(
        context: Context,
        updated: MedicationEntry,
    ): Boolean {
        val current = readEntries(context) ?: return false
        if (hasMalformedEntries(context) || current.none { it.id == updated.id }) return false
        return context
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(ENTRIES, serialize(current.map { if (it.id == updated.id) updated else it }))
            .commit()
    }

    fun delete(
        context: Context,
        id: String,
    ): Boolean {
        val entries = readEntries(context) ?: return false
        if (hasMalformedEntries(context)) return false
        val retained = entries.filterNot { it.id == id }
        return context
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(ENTRIES, serialize(retained))
            .commit()
    }

    private fun readEntries(context: Context): List<MedicationEntry>? =
        decodeEntries(
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(ENTRIES, "[]"),
        )

    fun decodeEntries(encoded: String?): List<MedicationEntry>? =
        runCatching {
            val array = JSONArray(encoded ?: "[]")
            (0 until array.length())
                .mapNotNull { index ->
                    runCatching {
                        val item = array.getJSONObject(index)
                        val reminder = item.optJSONObject("reminder")
                        val plan =
                            reminder?.let {
                                val times = it.getJSONArray("times")
                                createMedicationReminderPlan(
                                    it.getString("startDate"),
                                    it.getString("endDate"),
                                    (0 until times.length()).joinToString(
                                        ",",
                                    ) { timeIndex -> times.getString(timeIndex) },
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
                            useStatus =
                                runCatching { MedicationUseStatus.valueOf(item.optString("useStatus")) }
                                    .getOrDefault(MedicationUseStatus.Unknown),
                            reminderPlan = plan,
                            remindersPaused = item.optBoolean("remindersPaused", false),
                            recordType =
                                runCatching { MedicationRecordType.valueOf(item.optString("recordType")) }
                                    .getOrDefault(MedicationRecordType.Prescription),
                            useStartDate = item.optString("useStartDate").takeIf(String::isNotEmpty),
                            useEndDate = item.optString("useEndDate").takeIf(String::isNotEmpty),
                            recordedBy = item.optString("recordedBy").takeIf(String::isNotEmpty),
                            productCode = item.optString("productCode").takeIf(String::isNotEmpty),
                            doseEvents = readDoseEvents(item),
                        )
                    }.getOrNull()
                }.sortedByDescending { it.dispensedOn ?: it.useStartDate.orEmpty() }
        }.getOrNull()

    private fun hasMalformedEntries(context: Context): Boolean =
        runCatching {
            val encoded = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(ENTRIES, "[]")
            val array = JSONArray(encoded)
            decodeEntries(encoded)?.size != array.length()
        }.getOrDefault(true)

    private fun readDoseEvents(item: JSONObject): List<MedicationDoseEvent> {
        if (item.has("doseEvents") && item.isNull("doseEvents")) error("Invalid dose events")
        val array =
            item.optJSONArray("doseEvents")
                ?: return if (item.has("doseEvents")) error("Invalid dose events") else emptyList()
        return (0 until array.length()).map { index ->
            val event = array.getJSONObject(index)
            val date = event.getString("date")
            val time = event.getString("time")
            require(
                java.time.LocalDate
                    .parse(date)
                    .toString() == date,
            )
            require(time.matches(Regex("[0-2][0-9]:[0-5][0-9]")))
            require(
                java.time.LocalTime
                    .parse(time)
                    .toString() == time,
            )
            MedicationDoseEvent(date, time, MedicationDoseStatus.valueOf(event.getString("status")))
        }
    }

    private fun serialize(entries: List<MedicationEntry>) =
        JSONArray()
            .apply {
                entries.forEach { entry ->
                    put(
                        JSONObject()
                            .put("id", entry.id)
                            .put("name", entry.name)
                            .put("recordType", entry.recordType.name)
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
                                put(
                                    "doseEvents",
                                    JSONArray().apply {
                                        entry.doseEvents.forEach { event ->
                                            put(
                                                JSONObject()
                                                    .put(
                                                        "date",
                                                        event.date,
                                                    ).put("time", event.time)
                                                    .put("status", event.status.name),
                                            )
                                        }
                                    },
                                )
                                entry.reminderPlan?.let { plan ->
                                    put(
                                        "reminder",
                                        JSONObject()
                                            .put("startDate", plan.startDate)
                                            .put("endDate", plan.endDate)
                                            .put("times", JSONArray(plan.times)),
                                    )
                                }
                            },
                    )
                }
            }.toString()
}
