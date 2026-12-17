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
    val energyRating: Int? = null,
)

/** Lower energy is true, higher energy false; neutral or unrecorded ratings do not enter groups. */
fun contextEnergyComparisonAnswer(entry: DailyContextEntry): Boolean? =
    when (entry.energyRating) {
        1, 2 -> true
        4, 5 -> false
        else -> null
    }

data class ContextSleepGroup(
    val nights: Int,
    val meanSleepHours: Double,
    val dates: List<LocalDate> = emptyList(),
)

data class ContextSleepComparison(
    val yes: ContextSleepGroup,
    val no: ContextSleepGroup,
)

data class ContextVitalGroup(
    val days: Int,
    val mean: Double,
    val sampleCount: Int,
    val dates: List<LocalDate>,
)

data class ContextVitalComparison(
    val contextLabel: String,
    val metricTitle: String,
    val unit: String,
    val source: HealthMeasurementSource,
    val yesLabel: String,
    val noLabel: String,
    val yes: ContextVitalGroup,
    val no: ContextVitalGroup,
)

fun compareContextAndVital(
    contextByDate: Map<LocalDate, DailyContextEntry>,
    vitalsByDate: Map<LocalDate, List<JournalVitalSummary>>,
    metricTitle: String,
    contextLabel: String,
    yesLabel: String,
    noLabel: String,
    answer: (DailyContextEntry) -> Boolean?,
): List<ContextVitalComparison> {
    val sourceSummaries =
        vitalsByDate
            .flatMap { (date, summaries) -> summaries.map { date to it } }
            .filter { (_, summary) ->
                summary.title == metricTitle &&
                    summary.source.packageName?.isNotBlank() == true &&
                    summary.sampleCount > 0 &&
                    summary.summary.average.isFinite() &&
                    summary.summary.average > 0.0
            }.distinctBy { (date, summary) -> date to summary.source }
            .groupBy { (_, summary) -> summary.source }
    return sourceSummaries.mapNotNull sourceGroup@{ (source, summaries) ->
        val paired =
            summaries.mapNotNull datePair@{ (date, summary) ->
                val entry = contextByDate[date] ?: return@datePair null
                val group = answer(entry) ?: return@datePair null
                Triple(summary, group, date)
            }
        val yes = paired.filter { it.second }
        val no = paired.filterNot { it.second }
        if (yes.size < 5 || no.size < 5) return@sourceGroup null

        fun group(values: List<Triple<JournalVitalSummary, Boolean, LocalDate>>) =
            ContextVitalGroup(
                days = values.size,
                mean = values.map { it.first.summary.average }.average(),
                sampleCount = values.sumOf { it.first.sampleCount },
                dates = values.map { it.third }.sorted(),
            )
        ContextVitalComparison(
            contextLabel,
            metricTitle,
            summaries.first().second.unit,
            source,
            yesLabel,
            noLabel,
            group(yes),
            group(no),
        )
    }
}

fun compareContextAndSleep(
    contextByDate: Map<LocalDate, DailyContextEntry>,
    sleepHoursByDate: Map<LocalDate, Double>,
    answer: (DailyContextEntry) -> Boolean?,
): ContextSleepComparison? {
    val paired =
        sleepHoursByDate.mapNotNull { (date, hours) ->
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
        entry.energyRating != null ||
        !entry.note.isNullOrBlank()

fun dailyContextSummary(entry: DailyContextEntry): List<String> =
    buildList {
        listOf(
            "Illness" to entry.illness,
            "Stress" to entry.stress,
            "Caffeine" to entry.caffeine,
            "Alcohol" to entry.alcohol,
            "Unusual routine" to entry.unusualRoutine,
        ).forEach { (label, answer) ->
            add(
                "$label: ${when (answer) {
                    true -> "Yes"
                    false -> "No"
                    null -> "Not recorded"
                }}",
            )
        }
        entry.energyRating?.let { add("Energy (self-reported): $it/5") }
        entry.note?.takeIf { it.isNotBlank() }?.let { add("Note: $it") }
    }
