package com.github.typingtanuki.healthdroido

import java.time.LocalDate

data class DailyContextEntry(
    val date: LocalDate,
    val illness: Boolean? = null,
    val stress: Boolean? = null,
    val caffeine: Boolean? = null,
    val alcohol: Boolean? = null,
    val unusualRoutine: Boolean? = null,
    val note: String? = null,
)

fun dailyContextHasContent(entry: DailyContextEntry): Boolean =
    listOf(entry.illness, entry.stress, entry.caffeine, entry.alcohol, entry.unusualRoutine).any { it != null } ||
        !entry.note.isNullOrBlank()

fun dailyContextSummary(entry: DailyContextEntry): List<String> = buildList {
    listOf(
        "Illness" to entry.illness,
        "Stress" to entry.stress,
        "Caffeine" to entry.caffeine,
        "Alcohol" to entry.alcohol,
        "Unusual routine" to entry.unusualRoutine,
    ).forEach { (label, answer) ->
        add("$label: ${when (answer) { true -> "Yes"; false -> "No"; null -> "Not recorded" }}")
    }
    entry.note?.takeIf { it.isNotBlank() }?.let { add("Note: $it") }
}
