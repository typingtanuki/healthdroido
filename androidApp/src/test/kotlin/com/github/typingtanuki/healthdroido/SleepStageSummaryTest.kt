package com.github.typingtanuki.healthdroido

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class SleepStageSummaryTest {
    @Test
    fun clipsToSessionAndDoesNotDoubleCountOverlappingStages() {
        val start = Instant.EPOCH
        val end = start.plusSeconds(120)

        assertEquals(
            listOf(
                SleepStageTotal("Deep", Duration.ofSeconds(90)),
                SleepStageTotal("REM", Duration.ofSeconds(30)),
            ),
            summarizeSleepStages(
                start,
                end,
                listOf(
                    SleepStageInterval("REM", start.plusSeconds(60), start.plusSeconds(150)),
                    SleepStageInterval("Deep", start.minusSeconds(10), start.plusSeconds(90)),
                ),
            ),
        )
    }

    @Test
    fun returnsNoStagesForEmptyOrInvalidIntervals() {
        val start = Instant.EPOCH
        assertEquals(emptyList(), summarizeSleepStages(start, start, emptyList()))
        assertEquals(emptyList(), summarizeSleepStages(start, start.plusSeconds(10), emptyList()))
    }
}
