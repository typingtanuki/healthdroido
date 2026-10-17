package com.github.typingtanuki.healthdroido

import java.time.LocalDate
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

        val sections = dailyOverviewSections(widgets, DailyOverviewPeriod.Morning)

        assertEquals(listOf("Last night", "Latest readings", "Today's weather"), sections.map { it.title })
        assertEquals(listOf(sleep), sections[0].widgets.map { it.second })
        assertEquals(listOf(heartRate), sections[1].widgets.map { it.second })
        assertEquals(listOf(weather), sections[2].widgets.map { it.second })
        assertEquals(
            emptyList(),
            dailyOverviewSections(widgets, DailyOverviewPeriod.Morning, setOf(widgetVisibilityKey(HealthCategory.Sleep, sleep)))[0].widgets,
        )
    }

    @Test
    fun nightOverviewUsesTodayMeasuresAndWellnessWithoutChangingSources() {
        val steps = HealthWidget("Steps today", "4,200", "today", true)
        val screenTime = HealthWidget("Screen time today", "2h", "today", true)
        val vitals = HealthWidget("Heart rate", "62 bpm", "8:00", true)
        val widgets = mapOf(
            HealthCategory.Activity to listOf(steps),
            HealthCategory.Wellness to listOf(screenTime),
            HealthCategory.Vitals to listOf(vitals),
        )

        val sections = dailyOverviewSections(widgets, DailyOverviewPeriod.Night)

        assertEquals(listOf("Today's activity", "Today's wellness", "Latest readings"), sections.map { it.title })
        assertEquals(listOf(steps), sections[0].widgets.map { it.second })
        assertEquals(listOf(screenTime), sections[1].widgets.map { it.second })
        assertEquals(listOf(vitals), sections[2].widgets.map { it.second })
    }

    @Test
    fun overviewDatesUseTheDeviceLocalCalendarDay() {
        val zone = java.time.ZoneId.of("America/Los_Angeles")
        val time = java.time.Instant.parse("2026-05-02T06:30:00Z").toEpochMilli()

        assertEquals(true, timestampFallsOnLocalDate(time, LocalDate.parse("2026-05-01"), zone))
        assertEquals(false, timestampFallsOnLocalDate(time, LocalDate.parse("2026-05-02"), zone))
    }
}
