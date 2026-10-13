package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals

class HistogramTargetTest {
    @Test
    fun weatherScaleUsesObservedRangeAndHandlesNegativeOrFlatValues() {
        assertEquals(
            HistoryRange(-5f, -2f),
            historyRange(listOf(HistoryBar(-5f, -5f), HistoryBar(-2f, -2f)), scaleToDataRange = true),
        )
        assertEquals(
            HistoryRange(1000f, 1001f),
            historyRange(listOf(HistoryBar(1000f, 1000f), HistoryBar(1001f, 1001f)), scaleToDataRange = true),
        )
        assertEquals(HistoryRange(8f, 9f), historyRange(listOf(HistoryBar(8f, 8f)), scaleToDataRange = true))
        assertEquals(HistoryRange(0f, 1f), historyRange(emptyList(), scaleToDataRange = true))
        assertEquals(HistoryRange(0f, 1001f), historyRange(listOf(HistoryBar(1000f, 1001f))))
    }

    @Test
    fun splitsBarsAtTargetAndPreservesUncoloredBars() {
        assertEquals(TargetBarSegments(10f, 5f), splitHistoryBarAtTarget(HistoryBar(0f, 15f), 10f))
        assertEquals(TargetBarSegments(8f, 0f), splitHistoryBarAtTarget(HistoryBar(0f, 8f), 10f))
        assertEquals(TargetBarSegments(0f, 8f), splitHistoryBarAtTarget(HistoryBar(0f, 8f), 0f))
        assertEquals(TargetBarSegments(8f, 0f), splitHistoryBarAtTarget(HistoryBar(0f, 8f), null))
        assertEquals(TargetBarSegments(0f, 0f), splitHistoryBarAtTarget(HistoryBar(0f, 8f, hasValue = false), 5f))
    }
}
