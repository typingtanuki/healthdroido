package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals

class UsageIntervalsTest {
    @Test
    fun clipsForegroundSessionToRequestedWindow() {
        val events =
            listOf(
                ForegroundAppUsageEvent("app", "Main", 50, foreground = true),
                ForegroundAppUsageEvent("app", "Main", 250, foreground = false),
            )

        assertEquals(100L, foregroundAppUsageMillis(events, "self", 100, 200))
    }

    @Test
    fun reconstructsForegroundStateFromEventsOlderThanOneDayBeforeWindow() {
        val events =
            listOf(
                ForegroundAppUsageEvent("app", "Main", -3 * 24 * 60 * 60 * 1000L, foreground = true),
                ForegroundAppUsageEvent("app", "Main", 150, foreground = false),
            )

        assertEquals(50L, foregroundAppUsageMillis(events, "self", 100, 200))
    }

    @Test
    fun countsOverlappingAppsAsOneForegroundInterval() {
        val events =
            listOf(
                ForegroundAppUsageEvent("first", "Main", 50, foreground = true),
                ForegroundAppUsageEvent("second", "Main", 120, foreground = true),
                ForegroundAppUsageEvent("first", "Main", 150, foreground = false),
                ForegroundAppUsageEvent("second", "Main", 200, foreground = false),
            )

        assertEquals(100L, foregroundAppUsageMillis(events, "self", 100, 300))
    }

    @Test
    fun countsMultipleVisibleActivitiesWithoutDoubleCountingAndExcludesThisApp() {
        val events =
            listOf(
                ForegroundAppUsageEvent("self", "Home", 0, foreground = true),
                ForegroundAppUsageEvent("other", "First", 10, foreground = true),
                ForegroundAppUsageEvent("other", "Second", 20, foreground = true),
                ForegroundAppUsageEvent("other", "First", 30, foreground = false),
                ForegroundAppUsageEvent("self", "Home", 40, foreground = false),
                ForegroundAppUsageEvent("other", "Second", 50, foreground = false),
            )

        assertEquals(40L, foregroundAppUsageMillis(events, "self", 0, 100))
    }

    @Test
    fun duplicateForegroundEventDoesNotRequireDuplicateBackgroundEvent() {
        val events =
            listOf(
                ForegroundAppUsageEvent("app", "Main", 0, foreground = true),
                ForegroundAppUsageEvent("app", "Main", 10, foreground = true),
                ForegroundAppUsageEvent("app", "Main", 50, foreground = false),
            )

        assertEquals(50L, foregroundAppUsageMillis(events, "self", 0, 100))
    }

    @Test
    fun excludesLockedAndNonInteractivePeriodsWhileActivityRemainsResumed() {
        val events =
            listOf(
                ForegroundAppUsageEvent("app", "Main", 0, foreground = true),
                ForegroundAppUsageEvent("system", "", 100, keyguardShown = true),
                ForegroundAppUsageEvent("system", "", 150, screenInteractive = false),
                ForegroundAppUsageEvent("system", "", 200, screenInteractive = true),
                ForegroundAppUsageEvent("system", "", 250, keyguardShown = false),
                ForegroundAppUsageEvent("app", "Main", 300, foreground = false),
            )

        assertEquals(150L, foregroundAppUsageMillis(events, "self", 0, 400))
    }

    @Test
    fun ignoresUsageEventsThatDoNotRepresentForegroundActivities() {
        val events =
            listOf(
                ForegroundAppUsageEvent("music", "PlaybackService", 0),
            )

        assertEquals(0L, foregroundAppUsageMillis(events, "self", 0, 60_000))
    }

    @Test
    fun invalidWindowHasNoForegroundTime() {
        assertEquals(0L, foregroundAppUsageMillis(emptyList(), "self", 100, 100))
        assertEquals(0L, foregroundAppUsageMillis(emptyList(), "self", 200, 100))
    }

    @Test
    fun preSleepUsageRequiresForegroundTransitionsAndExcludesThisApp() {
        assertEquals(
            null,
            foregroundAppUsageWindow(
                listOf(ForegroundAppUsageEvent("system", "", 120, screenInteractive = true)),
                "self",
                100,
                200,
            ),
        )
        assertEquals(
            null,
            foregroundAppUsageWindow(
                listOf(ForegroundAppUsageEvent("self", "Home", 120, foreground = true)),
                "self",
                100,
                200,
            ),
        )
        assertEquals(
            ForegroundAppUsageWindow(50, 2),
            foregroundAppUsageWindow(
                listOf(
                    ForegroundAppUsageEvent("app", "Main", 100, foreground = true),
                    ForegroundAppUsageEvent("app", "Main", 150, foreground = false),
                ),
                "self",
                100,
                200,
            ),
        )
    }
}
