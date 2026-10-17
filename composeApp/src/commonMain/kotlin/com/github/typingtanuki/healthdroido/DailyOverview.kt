package com.github.typingtanuki.healthdroido

data class DailyOverviewSection(
    val title: String,
    val widgets: List<Pair<HealthCategory, HealthWidget>>,
)

fun dailyOverviewSections(
    widgets: Map<HealthCategory, List<HealthWidget>>,
    hiddenWidgetIds: Set<String> = emptySet(),
): List<DailyOverviewSection> {
    val sections = listOf(
        "Last night" to listOf(HealthCategory.Sleep to "Last sleep"),
        "Latest readings" to latestReadingWidgets,
        "Today's weather" to listOf(HealthCategory.Weather to "Current conditions"),
    )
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
