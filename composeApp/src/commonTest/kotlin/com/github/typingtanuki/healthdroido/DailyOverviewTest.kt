package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals

class DailyOverviewTest {
    @Test
    fun nextAlarmCountdownRoundsUpAndUsesReadableDurationUnits() {
        val now = 1_000_000L

        assertEquals("0m 1s", formatNextAlarmCountdown(now + 1, now))
        assertEquals("1m 1s", formatNextAlarmCountdown(now + 60_001, now))
        assertEquals("1h 1m", formatNextAlarmCountdown(now + 61 * 60_000 + 1, now))
        assertEquals("24h 1m", formatNextAlarmCountdown(now + 24 * 60 * 60_000 + 60_001, now))
    }

    @Test
    fun nextAlarmCountdownIsAbsentForPastOrCurrentTriggers() {
        val now = 1_000_000L

        assertEquals(null, formatNextAlarmCountdown(now, now))
        assertEquals(null, formatNextAlarmCountdown(now - 1, now))
    }

    @Test
    fun morningOverviewReusesLastSleepReadingsAndWeatherAndRespectsHiddenWidgets() {
        val sleep = HealthWidget("Last sleep", "7h 30m", "23:00–06:30", true)
        val heartRate = HealthWidget("Heart rate", "62 bpm", "8:00", true)
        val hrv =
            HealthWidget(
                "Last night's HRV",
                "45 ms",
                "Last night's sleep interval",
                true,
                meter = overnightHrvMeter(45.0, 40.0),
            )
        val weather = HealthWidget("Current conditions", "clear", "Sampled 08:00", true)
        val widgets =
            mapOf(
                HealthCategory.Sleep to listOf(sleep),
                HealthCategory.Vitals to listOf(heartRate, hrv),
                HealthCategory.Weather to listOf(weather),
            )

        val sections = dailyOverviewSections(widgets, DailyOverviewPeriod.Morning)

        assertEquals(listOf("Last night", "Today's weather"), sections.map { it.title })
        assertEquals(listOf(sleep, hrv), sections[0].widgets.map { it.second })
        assertEquals(listOf(weather), sections[1].widgets.map { it.second })
        assertEquals(emptyList(), sections.flatMap { it.widgets }.filter { it.second == heartRate })
        assertEquals(
            listOf(hrv),
            dailyOverviewSections(
                widgets,
                DailyOverviewPeriod.Morning,
                setOf(widgetVisibilityKey(HealthCategory.Sleep, sleep)),
            )[0].widgets.map {
                it.second
            },
        )
    }

    @Test
    fun nightOverviewUsesTodayMeasuresAndWellnessWithoutChangingSources() {
        val steps = HealthWidget("Steps today", "4,200", "today", true)
        val screenTime = HealthWidget("Screen time today", "2h", "today", true)
        val vitals = HealthWidget("Heart rate", "62 bpm", "8:00", true)
        val widgets =
            mapOf(
                HealthCategory.Activity to listOf(steps),
                HealthCategory.Wellness to listOf(screenTime),
                HealthCategory.Vitals to listOf(vitals),
            )

        val sections = dailyOverviewSections(widgets, DailyOverviewPeriod.Tonight)

        assertEquals(listOf("Today's activity", "Today's wellness"), sections.map { it.title })
        assertEquals(listOf(steps), sections[0].widgets.map { it.second })
        assertEquals(listOf(screenTime), sections[1].widgets.map { it.second })
        assertEquals(emptyList(), sections.flatMap { it.widgets }.filter { it.second == vitals })
    }

    @Test
    fun tonightOverviewIncludesTrailingDaySleepAndAppRing() {
        val ring =
            HealthWidget(
                "Sleep + app use · 24h",
                "8h 0m / 4h 0m",
                "Trailing 24 hours",
                true,
                meter = durationDayMeter(8 * 60 * 60 * 1000L, 4 * 60 * 60 * 1000L),
            )
        val widgets = mapOf(HealthCategory.Wellness to listOf(ring))

        val sections = dailyOverviewSections(widgets, DailyOverviewPeriod.Tonight)

        assertEquals(listOf(ring), sections.single { it.title == "Today's wellness" }.widgets.map { it.second })
        assertEquals(
            emptyList(),
            dailyOverviewSections(
                widgets,
                DailyOverviewPeriod.Tonight,
                hiddenWidgetIds = setOf(widgetVisibilityKey(HealthCategory.Wellness, ring)),
            ).single { it.title == "Today's wellness" }.widgets,
        )
    }

    @Test
    fun morningOverviewCombinesOnlyThePreviousLocalNightVitalHours() {
        val nightDate = LocalDate.parse("2026-05-01")
        val evening = MutableList<JournalSparklinePoint?>(24) { null }
        val morning = MutableList<JournalSparklinePoint?>(24) { null }
        evening[17] = JournalSparklinePoint(1.0, 1.0, 1.0)
        evening[18] = JournalSparklinePoint(2.0, 2.0, 2.0)
        evening[23] = JournalSparklinePoint(3.0, 3.0, 3.0)
        morning[0] = JournalSparklinePoint(4.0, 4.0, 4.0)
        morning[5] = JournalSparklinePoint(5.0, 5.0, 5.0)
        morning[6] = JournalSparklinePoint(6.0, 6.0, 6.0)
        val line = JournalLine("Heart rate summary", HealthCategory.Vitals, "Heart rate", morning)
        val days =
            listOf(
                JournalDay(nightDate, listOf(line.copy(sparkline = evening))),
                JournalDay(nightDate.plusDays(1), listOf(line)),
            )

        val overnight = journalOvernightLines(days, nightDate, ZoneId.of("UTC")).single()

        assertEquals("Heart rate", overnight.text)
        assertEquals(12, overnight.sparkline.size)
        assertEquals(listOf(2.0, 3.0, 4.0, 5.0), overnight.sparkline.filterNotNull().map { it.average })
        assertEquals(
            6,
            journalOvernightLines(listOf(days.first()), nightDate, ZoneId.of("UTC")).single().sparkline.size,
        )
    }

    @Test
    fun morningOverviewSelectsOvernightHoursByLocalTimeAcrossDstChanges() {
        val zone = ZoneId.of("America/New_York")

        fun day(date: LocalDate): JournalDay {
            val values =
                journalTimeSlices(date, zone).map { (start, _) ->
                    val hour = start.atZone(zone).hour.toDouble()
                    JournalSparklinePoint(hour, hour, hour)
                }
            val line = JournalLine("Heart rate", HealthCategory.Vitals, "Heart rate", values)
            return JournalDay(date, listOf(line))
        }

        fun overnight(date: String) =
            LocalDate.parse(date).let { nightDate ->
                journalOvernightLines(listOf(day(nightDate), day(nightDate.plusDays(1))), nightDate, zone)
                    .single()
                    .sparkline
                    .map { it?.average }
            }

        assertEquals(
            listOf(18.0, 19.0, 20.0, 21.0, 22.0, 23.0, 0.0, 1.0, 3.0, 4.0, 5.0),
            overnight("2025-03-08"),
        )
        assertEquals(
            listOf(18.0, 19.0, 20.0, 21.0, 22.0, 23.0, 0.0, 1.0, 1.0, 2.0, 3.0, 4.0, 5.0),
            overnight("2025-11-01"),
        )
    }

    @Test
    fun tonightOverviewUsesJournalStyleHourlyVitalLines() {
        val today = LocalDate.parse("2026-05-02")
        val line =
            JournalLine(
                "Heart rate summary",
                HealthCategory.Vitals,
                "Heart rate",
                listOf(JournalSparklinePoint(60.0, 62.0, 64.0), null, JournalSparklinePoint(58.0, 60.0, 62.0)),
            )

        val result = journalVitalLines(listOf(JournalDay(today, listOf(line))), today)

        assertEquals(1, result.size)
        assertEquals("Heart rate", result.single().text)
        assertEquals(line.sparkline, result.single().sparkline)
        assertEquals(
            emptyList(),
            journalVitalLines(
                listOf(JournalDay(today, listOf(line.copy(sparkline = listOf(line.sparkline.first()))))),
                today,
            ),
        )
    }

    @Test
    fun overviewDatesUseTheDeviceLocalCalendarDay() {
        val zone = java.time.ZoneId.of("America/Los_Angeles")
        val time =
            java.time.Instant
                .parse("2026-05-02T06:30:00Z")
                .toEpochMilli()

        assertEquals(true, timestampFallsOnLocalDate(time, LocalDate.parse("2026-05-01"), zone))
        assertEquals(false, timestampFallsOnLocalDate(time, LocalDate.parse("2026-05-02"), zone))
    }
}
