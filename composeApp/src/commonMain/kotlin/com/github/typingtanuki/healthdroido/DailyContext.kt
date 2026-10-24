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

data class ContextSleepGroup(val nights: Int, val meanSleepHours: Double, val dates: List<LocalDate> = emptyList())
data class ContextSleepComparison(val yes: ContextSleepGroup, val no: ContextSleepGroup)

fun compareContextAndSleep(
    contextByDate: Map<LocalDate, DailyContextEntry>,
    sleepHoursByDate: Map<LocalDate, Double>,
    answer: (DailyContextEntry) -> Boolean?,
): ContextSleepComparison? {
    val paired = sleepHoursByDate.mapNotNull { (date, hours) ->
        val entry = contextByDate[date] ?: return@mapNotNull null
        val response = answer(entry) ?: return@mapNotNull null
        if (!hours.isFinite() || hours <= 0.0) return@mapNotNull null
        Triple(date, response, hours)
    }
    val yes = paired.filter { it.second }
    val no = paired.filterNot { it.second }
    if (yes.size < 5 || no.size < 5) return null
    return ContextSleepComparison(
        ContextSleepGroup(yes.size, yes.map { it.third }.average(), yes.map { it.first }.sorted()),
        ContextSleepGroup(no.size, no.map { it.third }.average(), no.map { it.first }.sorted()),
    )
}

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
