package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals

class DailyOverviewTest {
    @Test
    fun morningOverviewReusesLastSleepReadingsAndWeatherAndRespectsHiddenWidgets() {
        val sleep = HealthWidget("Last sleep", "7h 30m", "23:00–06:30", true)
        val heartRate = HealthWidget("Heart rate", "62 bpm", "8:00", true)
        val weather = HealthWidget("Current conditions", "clear", "Sampled 08:00", true)
        val widgets = mapOf(
            HealthCategory.Sleep to listOf(sleep),
            HealthCategory.Vitals to listOf(heartRate),
            HealthCategory.Weather to listOf(weather),
        )

        val sections = dailyOverviewSections(widgets)

        assertEquals(listOf("Last night", "Latest readings", "Today's weather"), sections.map { it.title })
        assertEquals(listOf(sleep), sections[0].widgets.map { it.second })
        assertEquals(listOf(heartRate), sections[1].widgets.map { it.second })
        assertEquals(listOf(weather), sections[2].widgets.map { it.second })
        assertEquals(
            emptyList(),
            dailyOverviewSections(widgets, setOf(widgetVisibilityKey(HealthCategory.Sleep, sleep)))[0].widgets,
        )
    }
}
