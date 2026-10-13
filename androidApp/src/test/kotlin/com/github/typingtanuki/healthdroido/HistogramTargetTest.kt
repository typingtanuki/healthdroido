package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals

class HistogramTargetTest {
    @Test
    fun splitsBarsAtTargetAndPreservesUncoloredBars() {
        assertEquals(TargetBarSegments(10f, 5f), splitHistoryBarAtTarget(HistoryBar(0f, 15f), 10f))
        assertEquals(TargetBarSegments(8f, 0f), splitHistoryBarAtTarget(HistoryBar(0f, 8f), 10f))
        assertEquals(TargetBarSegments(0f, 8f), splitHistoryBarAtTarget(HistoryBar(0f, 8f), 0f))
        assertEquals(TargetBarSegments(8f, 0f), splitHistoryBarAtTarget(HistoryBar(0f, 8f), null))
        assertEquals(TargetBarSegments(0f, 0f), splitHistoryBarAtTarget(HistoryBar(0f, 8f, hasValue = false), 5f))
    }
}
