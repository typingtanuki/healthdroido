package com.github.typingtanuki.healthdroido

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HealthCalculationsTest {
    @Test
    fun summarizesAllSourcesForAnIntervalAndLeavesMissingAttributionUnknown() {
        assertEquals("App A", summarizeHistorySources(listOf("App A", "App A")))
        assertEquals("Mixed sources: App A, App B", summarizeHistorySources(listOf("App B", "App A", "App A")))
        assertNull(summarizeHistorySources(listOf(null, "", "  ")))
    }

    @Test
    fun dailyRangeBarsShowFiniteMinAverageMaxAndLeaveMissingDatesBlank() {
        val firstDay = java.time.LocalDate.parse("2026-10-01")
        val bars =
            dailyRangeBars(
                firstDay,
                3,
                mapOf(
                    firstDay to listOf(20f, 40f, 30f),
                    firstDay.plusDays(2) to listOf(Float.NaN, 70f, 90f),
                ),
            )

        assertEquals(20f, bars[0].min)
        assertEquals(30f, bars[0].average)
        assertEquals(40f, bars[0].max)
        assertEquals(false, bars[1].hasValue)
        assertEquals(70f, bars[2].min)
        assertEquals(80f, bars[2].average)
        assertEquals(90f, bars[2].max)
    }

    @Test
    fun calculatesAdultBmiAndReferenceWeightRange() {
        assertEquals(22.22, calculateBmi(72.0, 1.8)!!, 0.01)
        val range = calculateHealthyWeightRange(1.8)!!
        assertEquals(59.94, range.minimumKg, 0.01)
        assertEquals(80.676, range.maximumKg, 0.01)
    }

    @Test
    fun rejectsInvalidHeightAndWeight() {
        assertNull(calculateBmi(72.0, 0.0))
        assertNull(calculateBmi(Double.NaN, 1.8))
        assertNull(calculateHealthyWeightRange(Double.POSITIVE_INFINITY))
        assertNull(calculateHealthyWeightRange(1e-300))
    }

    @Test
    fun sleepDurationUnionsDuplicateOverlappingNestedAndAdjacentIntervals() {
        val start = Instant.EPOCH

        fun interval(
            fromHours: Long,
            toHours: Long,
        ) = start.plusSeconds(fromHours * 3600) to start.plusSeconds(toHours * 3600)

        assertEquals(
            Duration.ofHours(11),
            sumNonOverlappingDurations(
                listOf(
                    interval(0, 8),
                    interval(0, 8),
                    interval(7, 9),
                    interval(2, 3),
                    interval(9, 10),
                    interval(12, 13),
                    interval(14, 14),
                    interval(15, 14),
                ),
            ),
        )
    }

    @Test
    fun weeklyActivityKeepsMissingValuesDistinctFromRecordedZero() {
        val firstDay = java.time.LocalDate.of(2026, 1, 5)
        val days =
            weeklyActivityDays(
                firstDay,
                mapOf(firstDay to 0L, firstDay.plusDays(2) to 1200L),
                mapOf(firstDay.plusDays(2) to 15L),
            )

        assertEquals(7, days.size)
        assertEquals(0L, days[0].steps)
        assertNull(days[0].intensityMinutes)
        assertNull(days[1].steps)
        assertEquals(1200L, days[2].steps)
        assertEquals(15L, days[2].intensityMinutes)
    }

    @Test
    fun activityIntensityTotalsKeepMissingSeparateFromZeroAndCountWeekdayCoverage() {
        val firstDay = java.time.LocalDate.of(2026, 1, 5)
        val days =
            (0L until 14L).map { offset ->
                ActivityIntensityDay(
                    firstDay.plusDays(offset),
                    moderateMinutes =
                        when (offset) {
                            0L -> 0.0
                            1L, 7L -> null
                            else -> 10.0
                        },
                    vigorousMinutes = if (offset == 3L || offset == 10L) null else 2.0,
                )
            }

        val previous = summarizeActivityIntensityWeek(days, firstDay)
        val recent = summarizeActivityIntensityWeek(days, firstDay.plusDays(7))
        assertEquals(50.0, previous.moderateMinutes)
        assertEquals(6, previous.moderateDays)
        assertEquals(12.0, recent.vigorousMinutes)
        assertEquals(6, recent.vigorousDays)
        val monday = activityIntensityWeekdayCoverage(days).first()
        assertEquals(2, monday.expectedDays)
        assertEquals(1, monday.moderateDays)
        assertEquals(2, monday.vigorousDays)
    }

    @Test
    fun whoAerobicEquivalentWeightsVigorousActivityTwiceAndNeedsFullCoverageForStatus() {
        val firstDay = java.time.LocalDate.of(2026, 1, 5)
        val days =
            (0L until 7L).map { offset ->
                ActivityIntensityDay(firstDay.plusDays(offset), moderateMinutes = 10.0, vigorousMinutes = 5.0)
            }

        val belowMinimum = whoAdultAerobicProgress(days, firstDay)
        assertEquals(140.0, belowMinimum.equivalentMinutes)
        assertEquals(7, belowMinimum.pairedDays)
        assertEquals(false, belowMinimum.minimumMet)

        val exactlyAtMinimum =
            whoAdultAerobicProgress(
                days.mapIndexed { index, day -> if (index == 0) day.copy(moderateMinutes = 20.0) else day },
                firstDay,
            )
        assertEquals(150.0, exactlyAtMinimum.equivalentMinutes)
        assertEquals(true, exactlyAtMinimum.minimumMet)

        val incomplete = whoAdultAerobicProgress(days.dropLast(1), firstDay)
        assertEquals(6, incomplete.pairedDays)
        assertEquals(null, incomplete.minimumMet)
    }

    @Test
    fun sleepReviewCriteriaRequireSubstantialWellCoveredChanges() {
        assertEquals(true, sleepNeedsReview(SleepWindowMean(5.5, 6), SleepWindowMean(7.5, 7)))
        assertEquals(false, sleepNeedsReview(SleepWindowMean(6.0, 7), SleepWindowMean(7.5, 7)))
        assertEquals(false, sleepNeedsReview(SleepWindowMean(5.0, 4), SleepWindowMean(8.0, 7)))
        assertEquals(false, sleepNeedsReview(null, SleepWindowMean(8.0, 7)))
    }

    @Test
    fun sleepTimingUsesLocalStartDateAndHandlesMidnightAndMultipleSessions() {
        val day = java.time.LocalDate.of(2026, 2, 1)

        fun time(
            date: java.time.LocalDate,
            hour: Int,
            minute: Int = 0,
        ) = java.time.LocalDateTime.of(date, java.time.LocalTime.of(hour, minute))
        val variability =
            sleepTimingVariability(
                listOf(
                    SleepTimingSession(time(day, 23, 30), time(day.plusDays(1), 2)),
                    SleepTimingSession(time(day.plusDays(1), 2, 30), time(day.plusDays(1), 6)),
                    SleepTimingSession(time(day.plusDays(1), 0, 30), time(day.plusDays(1), 7)),
                    SleepTimingSession(time(day.plusDays(2), 23, 45), time(day.plusDays(3), 6, 30)),
                    SleepTimingSession(time(day.plusDays(3), 23, 45), time(day.plusDays(4), 6, 30)),
                    SleepTimingSession(time(day.plusDays(9), 23), time(day.plusDays(10), 6)),
                ),
                day,
                7,
            )

        assertEquals(3, variability.recordedNights)
        assertEquals(0.0, variability.bedtimeMadMinutes!!)
        assertEquals(0.0, variability.wakeMadMinutes!!)
        val sparse =
            sleepTimingVariability(
                listOf(SleepTimingSession(time(day, 23), time(day.plusDays(1), 6))),
                day,
                7,
            )
        assertEquals(1, sparse.recordedNights)
        assertNull(sparse.bedtimeMadMinutes)
    }

    @Test
    fun sleepTimingReportsCircularMedianTimesAndIgnoresShortNaps() {
        val day = java.time.LocalDate.of(2026, 2, 1)

        fun time(
            date: java.time.LocalDate,
            hour: Int,
            minute: Int = 0,
        ) = java.time.LocalDateTime.of(date, java.time.LocalTime.of(hour, minute))
        val summary =
            sleepTimingVariability(
                listOf(
                    SleepTimingSession(time(day, 23, 30), time(day.plusDays(1), 6, 30)),
                    SleepTimingSession(time(day.plusDays(1), 23, 45), time(day.plusDays(2), 6, 30)),
                    SleepTimingSession(time(day.plusDays(2), 23, 45), time(day.plusDays(3), 6, 30)),
                    SleepTimingSession(time(day.plusDays(3), 1), time(day.plusDays(3), 2)),
                ),
                day,
                7,
            )

        assertEquals(3, summary.recordedNights)
        assertEquals(java.time.LocalTime.of(23, 45), summary.typicalBedtime)
        assertEquals(java.time.LocalTime.of(6, 30), summary.typicalWakeTime)
    }

    @Test
    fun sleepTimingKeepsActualSessionDurationAcrossDaylightSavingFallback() {
        val zone = java.time.ZoneId.of("Europe/Berlin")

        fun session(
            start: String,
            end: String,
        ): SleepTimingSession {
            val startInstant = Instant.parse(start)
            val endInstant = Instant.parse(end)
            return SleepTimingSession(
                startInstant.atZone(zone).toLocalDateTime(),
                endInstant.atZone(zone).toLocalDateTime(),
                Duration.between(startInstant, endInstant).toMinutes(),
            )
        }
        val summary =
            sleepTimingVariability(
                listOf(
                    session("2026-10-24T20:00:00Z", "2026-10-24T22:00:00Z"),
                    session("2026-10-24T23:30:00Z", "2026-10-25T01:30:00Z"),
                    session("2026-10-25T21:00:00Z", "2026-10-26T05:00:00Z"),
                    session("2026-10-26T22:00:00Z", "2026-10-27T05:00:00Z"),
                ),
                java.time.LocalDate.parse("2026-10-24"),
                7,
            )

        assertEquals(3, summary.recordedNights)
    }

    @Test
    fun awakeStageDurationRequiresAtLeastEightyPercentStageCoverage() {
        val start = Instant.EPOCH
        val end = start.plus(Duration.ofHours(8))
        val partial =
            summarizeSleepStagesWithCoverage(
                start,
                end,
                listOf(
                    SleepStageInterval("Awake", start, start.plus(Duration.ofHours(2))),
                    SleepStageInterval("Light", start.plus(Duration.ofHours(1)), start.plus(Duration.ofHours(4))),
                ),
            )
        assertEquals(0.5, partial.coverageFraction, 0.001)
        assertNull(partial.recordedAwakeDuration())

        val sufficient =
            summarizeSleepStagesWithCoverage(
                start,
                end,
                listOf(
                    SleepStageInterval("Awake", start, start.plus(Duration.ofHours(1))),
                    SleepStageInterval("Light", start.plus(Duration.ofHours(1)), start.plus(Duration.ofMinutes(384))),
                ),
            )
        assertEquals(0.8, sufficient.coverageFraction, 0.001)
        assertEquals(Duration.ofHours(1), sufficient.recordedAwakeDuration())
    }

    @Test
    fun weeklyWorkoutSummaryDeduplicatesAndUnionsOverlappingSessionsAtWeekBoundary() {
        val start = Instant.parse("2026-03-02T00:00:00Z")

        fun at(minutes: Long) = start.plusSeconds(minutes * 60)
        val summary =
            summarizeWeeklyWorkouts(
                listOf(
                    at(9 * 60L) to at(10 * 60L),
                    at(9 * 60L) to at(10 * 60L),
                    at(9 * 60L + 30) to at(10 * 60L + 30),
                    at(7 * 24 * 60L - 30) to at(7 * 24 * 60L + 30),
                    at(7 * 24 * 60L) to at(7 * 24 * 60L + 60),
                ),
                start,
                at(7 * 24 * 60L),
                java.time.ZoneOffset.UTC,
            )

        assertEquals(3, summary.sessionCount)
        assertEquals(2, summary.activeDays)
        assertEquals(120L, summary.durationMinutes)
    }

    @Test
    fun activitySleepContextUsesLocalStartDatesAndKeepsMissingDistinct() {
        val zone = java.time.ZoneId.of("Europe/Berlin")

        fun instant(value: String) = Instant.parse(value)
        val context =
            activitySleepContext(
                java.time.LocalDate.of(2026, 1, 8),
                2,
                listOf(
                    instant("2026-01-08T21:00:00Z") to instant("2026-01-09T05:00:00Z"),
                    instant("2026-01-09T00:30:00Z") to instant("2026-01-09T02:30:00Z"),
                    instant("2026-01-09T21:00:00Z") to instant("2026-01-09T21:00:00Z"),
                ),
                listOf(
                    instant("2026-01-07T22:30:00Z") to instant("2026-01-08T00:30:00Z"),
                    instant("2026-01-07T22:30:00Z") to instant("2026-01-08T00:30:00Z"),
                    instant("2026-01-07T23:00:00Z") to instant("2026-01-08T01:00:00Z"),
                ),
                zone,
            )

        assertEquals(480L, context[0].sleepMinutes)
        assertEquals(120L, context[0].priorWorkoutMinutes)
        assertEquals(0L, context[1].sleepMinutes)
        assertEquals(120L, context[1].priorWorkoutMinutes)
    }

    @Test
    fun classifiesAdultBmiAndCalculatesPulsePressure() {
        assertEquals("Below adult reference", adultBmiReferenceLabel(18.4))
        assertEquals("Within adult reference", adultBmiReferenceLabel(24.9))
        assertEquals("Above adult reference", adultBmiReferenceLabel(25.0))
        assertEquals("Above adult reference", adultBmiReferenceLabel(30.0))
        assertEquals(40.0, calculatePulsePressure(120.0, 80.0))
    }
}
