package com.github.typingtanuki.healthdroido

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

object DailyContextStore {
    private const val PREFERENCES = "daily_context"
    private const val ENTRIES = "entries"

    fun entries(context: Context): Map<LocalDate, DailyContextEntry> = read(context)?.associateBy { it.date }.orEmpty()

    fun save(
        context: Context,
        entry: DailyContextEntry,
    ): Boolean {
        if (entry.date.isAfter(LocalDate.now()) ||
            entry.energyRating?.let { it !in 1..5 } == true ||
            !dailyContextHasContent(entry)
        ) {
            return false
        }
        val current = read(context) ?: return false
        val updated = current.filterNot { it.date == entry.date } + entry.copy(note = entry.note?.trim()?.take(500))
        return preferences(context).edit().putString(ENTRIES, serialize(updated)).commit()
    }

    fun delete(
        context: Context,
        date: LocalDate,
    ): Boolean {
        val current = read(context) ?: return false
        if (current.none { it.date == date }) return false
        return preferences(context)
            .edit()
            .putString(ENTRIES, serialize(current.filterNot { it.date == date }))
            .commit()
    }

    fun clear(context: Context): Boolean = preferences(context).edit().remove(ENTRIES).commit()

    private fun read(context: Context): List<DailyContextEntry>? =
        runCatching {
            val array = JSONArray(preferences(context).getString(ENTRIES, "[]"))
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)

                fun answer(key: String): Boolean? =
                    if (item.has(key) &&
                        !item.isNull(key)
                    ) {
                        item.getBoolean(key)
                    } else {
                        null
                    }
                DailyContextEntry(
                    date = LocalDate.parse(item.getString("date")),
                    illness = answer("illness"),
                    stress = answer("stress"),
                    caffeine = answer("caffeine"),
                    alcohol = answer("alcohol"),
                    unusualRoutine = answer("unusualRoutine"),
                    note = item.optString("note").takeIf(String::isNotBlank),
                    energyRating = item.optInt("energyRating").takeIf { !item.isNull("energyRating") && it in 1..5 },
                )
            }
        }.getOrNull()

    private fun serialize(entries: List<DailyContextEntry>) =
        JSONArray()
            .apply {
                entries.forEach { entry ->
                    put(
                        JSONObject().put("date", entry.date.toString()).apply {
                            entry.illness?.let { put("illness", it) }
                            entry.stress?.let { put("stress", it) }
                            entry.caffeine?.let { put("caffeine", it) }
                            entry.alcohol?.let { put("alcohol", it) }
                            entry.unusualRoutine?.let { put("unusualRoutine", it) }
                            entry.energyRating?.let { put("energyRating", it) }
                            entry.note?.takeIf { it.isNotBlank() }?.let { put("note", it.take(500)) }
                        },
                    )
                }
            }.toString()

    private fun preferences(context: Context) = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
}
