package com.github.typingtanuki.healthdroido

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class DailyOverviewPeriod { Morning, Night }

data class DailyOverviewSection(
    val title: String,
    val widgets: List<Pair<HealthCategory, HealthWidget>>,
)

fun dailyOverviewSections(
    widgets: Map<HealthCategory, List<HealthWidget>>,
    period: DailyOverviewPeriod,
    hiddenWidgetIds: Set<String> = emptySet(),
): List<DailyOverviewSection> {
    val sections = when (period) {
        DailyOverviewPeriod.Morning -> listOf(
            "Last night" to listOf(HealthCategory.Sleep to "Last sleep"),
            "Latest readings" to latestReadingWidgets,
            "Today's weather" to listOf(HealthCategory.Weather to "Current conditions"),
        )
        DailyOverviewPeriod.Night -> listOf(
            "Today's activity" to listOf(HealthCategory.Activity to "Steps today"),
            "Today's wellness" to listOf(
                HealthCategory.Wellness to "Screen time today",
                HealthCategory.Wellness to "Notifications today",
                HealthCategory.Wellness to "Media listening today",
            ),
            "Latest readings" to latestReadingWidgets,
        )
    }
    return sections.map { (title, requested) ->
        DailyOverviewSection(
            title,
            requested.mapNotNull { (category, widgetTitle) ->
                widgets[category].orEmpty().firstOrNull { it.title == widgetTitle }
                    ?.let { category to it }
                    ?.takeIf { (widgetCategory, widget) -> widgetVisibilityKey(widgetCategory, widget) !in hiddenWidgetIds }
            },
        )
    }
}

fun timestampFallsOnLocalDate(timeMillis: Long, date: LocalDate, zone: ZoneId): Boolean =
    Instant.ofEpochMilli(timeMillis).atZone(zone).toLocalDate() == date

private val latestReadingWidgets = listOf(
    HealthCategory.Vitals to "Heart rate",
    HealthCategory.Vitals to "Heart-rate variability",
    HealthCategory.Vitals to "Resting heart rate",
    HealthCategory.Vitals to "Blood pressure",
    HealthCategory.Vitals to "Blood glucose",
    HealthCategory.Vitals to "Oxygen saturation",
    HealthCategory.Vitals to "Respiratory rate",
    HealthCategory.Vitals to "Body temperature",
    HealthCategory.Body to "Weight",
)
