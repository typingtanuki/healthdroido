package com.github.typingtanuki.healthdroido

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class DailyOverviewPeriod { Morning, Tonight }

sealed interface NextAlarmStatus {
    data object Loading : NextAlarmStatus

    data object Unavailable : NextAlarmStatus

    data object NoneReported : NextAlarmStatus

    data class Reported(
        val triggerAtMillis: Long,
    ) : NextAlarmStatus
}

fun formatNextAlarmCountdown(
    triggerAtMillis: Long,
    nowMillis: Long,
): String? {
    val remainingMillis = triggerAtMillis - nowMillis
    if (remainingMillis <= 0) return null
    val remainingSeconds = remainingMillis / 1000 + if (remainingMillis % 1000 == 0L) 0 else 1
    return formatDurationSeconds(remainingSeconds)
}

data class DailyOverviewSection(
    val title: String,
    val widgets: List<Pair<HealthCategory, HealthWidget>>,
)

fun dailyOverviewSections(
    widgets: Map<HealthCategory, List<HealthWidget>>,
    period: DailyOverviewPeriod,
    hiddenWidgetIds: Set<String> = emptySet(),
): List<DailyOverviewSection> {
    val sections =
        when (period) {
            DailyOverviewPeriod.Morning ->
                listOf(
                    "Last night" to
                        listOf(
                            HealthCategory.Sleep to "Last sleep",
                            HealthCategory.Vitals to "Last night's HRV",
                        ),
                    "Today's weather" to listOf(HealthCategory.Weather to "Current conditions"),
                )
            DailyOverviewPeriod.Tonight ->
                listOf(
                    "Today's activity" to listOf(HealthCategory.Activity to "Steps today"),
                    "Today's wellness" to
                        listOf(
                            HealthCategory.Wellness to "Sleep + app use · 24h",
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
                widgets[category]
                    .orEmpty()
                    .firstOrNull { it.title == widgetTitle }
                    ?.let { category to it }
                    ?.takeIf { (widgetCategory, widget) ->
                        widgetVisibilityKey(widgetCategory, widget) !in
                            hiddenWidgetIds
                    }
            },
        )
    }
}

fun timestampFallsOnLocalDate(
    timeMillis: Long,
    date: LocalDate,
    zone: ZoneId,
): Boolean = Instant.ofEpochMilli(timeMillis).atZone(zone).toLocalDate() == date
