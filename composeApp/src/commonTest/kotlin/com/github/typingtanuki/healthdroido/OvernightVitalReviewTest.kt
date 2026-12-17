package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OvernightVitalReviewTest {
    private val source = HealthMeasurementSource("watch.app", deviceModel = "Watch A", recordingMethod = 1)
    private val latestNight = LocalDate.parse("2026-11-19")

    private fun series(
        label: String,
        unit: String,
        recentValues: Map<Long, Double>,
        sourceByOffset: Map<Long, HealthMeasurementSource> = emptyMap(),
    ): OvernightVitalReviewMetric {
        val nights =
            buildList {
                for (offset in 32L downTo 3L) {
                    val date = latestNight.minusDays(offset)
                    add(night(date, (58 + offset % 5).toDouble()))
                }
                for (offset in 2L downTo 0L) {
                    recentValues[offset]?.let { value ->
                        add(night(latestNight.minusDays(offset), value, sourceByOffset[offset] ?: source))
                    }
                }
            }
        return OvernightVitalReviewMetric(label, unit, nights)
    }

    private fun night(
        date: LocalDate,
        value: Double,
        source: HealthMeasurementSource = this.source,
    ) = OvernightVitalNightMean(
        date,
        value,
        8,
        date
            .plusDays(1)
            .atTime(7, 0)
            .atZone(java.time.ZoneId.of("UTC"))
            .toInstant(),
        source,
        null,
    )

    @Test
    fun repeatedOutliersUsePerSourceBaselineAndKeepEachMetricSeparate() {
        val hrV = series("RMSSD", "ms", mapOf(2L to 30.0, 1L to 30.0, 0L to 42.0))
        val rmssd =
            hrV.copy(
                nights =
                    hrV.nights.map {
                        if (it.night < latestNight.minusDays(3)) it.copy(value = it.value - 20.0) else it
                    },
            )
        val result =
            sustainedOvernightVitalChanges(
                listOf(
                    series("Sleep HR", "bpm", mapOf(2L to 70.0, 1L to 70.0, 0L to 60.0)),
                    rmssd,
                ),
                latestNight,
            )

        assertEquals(listOf("Sleep HR", "RMSSD"), result.map { it.metric })
        assertEquals(
            listOf(OvernightVitalChangeDirection.Higher, OvernightVitalChangeDirection.Lower),
            result.map {
                it.direction
            },
        )
        assertEquals(listOf(2, 2), result.map { it.evidence.size })
        assertEquals(
            listOf(listOf(30, 30), listOf(30, 30)),
            result.map { change ->
                change.evidence.map { it.baselineNights }
            },
        )
    }

    @Test
    fun missingNightSlotsAreNotFilledFromOlderOutliers() {
        val result =
            sustainedOvernightVitalChanges(
                listOf(series("Sleep HR", "bpm", mapOf(3L to 70.0, 1L to 70.0, 0L to 60.0))),
                latestNight,
            )
        assertTrue(result.isEmpty())
    }

    @Test
    fun sourceChangesAndFlatBaselinesDoNotCreateReviewEvidence() {
        val swappedSource = source.copy(deviceModel = "Ring B")
        val sourceSwap =
            series(
                "Sleep HR",
                "bpm",
                mapOf(2L to 70.0, 1L to 70.0, 0L to 70.0),
                sourceByOffset = mapOf(1L to swappedSource),
            )
        val flatBaseline =
            series("RMSSD", "ms", mapOf(2L to 20.0, 1L to 20.0, 0L to 20.0)).copy(
                nights =
                    series("RMSSD", "ms", mapOf(2L to 20.0, 1L to 20.0, 0L to 20.0)).nights.map {
                        if (it.night < latestNight.minusDays(3)) it.copy(value = 50.0) else it
                    },
            )

        assertTrue(sustainedOvernightVitalChanges(listOf(sourceSwap, flatBaseline), latestNight).isEmpty())
    }

    @Test
    fun ordinaryWithinRangeVariationDoesNotProduceSyntheticReviewBurden() {
        var reviews = 0
        for (shift in 0L until 30L) {
            val end = latestNight.plusDays(shift)
            val metric =
                series("Sleep HR", "bpm", emptyMap()).copy(
                    nights =
                        buildList {
                            for (offset in 32L downTo 3L) {
                                add(night(end.minusDays(offset), (58 + (offset + shift) % 5).toDouble()))
                            }
                            for (offset in 2L downTo 0L) {
                                add(night(end.minusDays(offset), (58 + (offset + shift) % 5).toDouble()))
                            }
                        },
                )
            if (sustainedOvernightVitalChanges(listOf(metric), end).isNotEmpty()) reviews++
        }
        assertEquals(0, reviews)
    }

    @Test
    fun staleLatestSleepWindowDoesNotSurfaceFindings() {
        assertEquals(true, overnightReviewWindowIsRecent(latestNight, latestNight))
        assertEquals(true, overnightReviewWindowIsRecent(latestNight.minusDays(1), latestNight))
        assertEquals(false, overnightReviewWindowIsRecent(latestNight.minusDays(2), latestNight))
    }
}
