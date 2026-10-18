package com.github.typingtanuki.healthdroido

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class DailyOverviewPeriod { Morning, Tonight }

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
            "Today's weather" to listOf(HealthCategory.Weather to "Current conditions"),
        )
        DailyOverviewPeriod.Tonight -> listOf(
            "Today's activity" to listOf(HealthCategory.Activity to "Steps today"),
            "Today's wellness" to listOf(
                HealthCategory.Wellness to "Screen time today",
                HealthCategory.Wellness to "Notifications today",
                HealthCategory.Wellness to "Media listening today",
            ),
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
