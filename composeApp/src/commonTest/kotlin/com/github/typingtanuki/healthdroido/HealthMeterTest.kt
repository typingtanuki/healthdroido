package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HealthMeterTest {
    @Test
    fun oxygenSaturationMeterMapsPercentToBoundedArcProgress() {
        val meter = oxygenSaturationMeter(96.0)

        assertEquals(HealthWidgetMeterStyle.Arc, meter?.style)
        assertEquals(listOf(HealthWidgetMeterSegment(0.96f, HealthWidgetMeterColor.Gold)), meter?.segments)
        assertEquals(1f, oxygenSaturationMeter(120.0)?.segments?.single()?.fraction)
        assertEquals(0f, oxygenSaturationMeter(-5.0)?.segments?.single()?.fraction)
        assertNull(oxygenSaturationMeter(Double.NaN))
        assertNull(oxygenSaturationMeter(Double.POSITIVE_INFINITY))
    }

    @Test
    fun sleepDurationMeterShowsItsShareOfAFullDay() {
        val meter = sleepDurationMeter(450)

        assertEquals(HealthWidgetMeterStyle.Circle, meter?.style)
        assertEquals(listOf(HealthWidgetMeterSegment(0.3125f, HealthWidgetMeterColor.Blue)), meter?.segments)
        assertEquals("31%", meter?.centerText)
        assertEquals(1f, sleepDurationMeter(2_000)?.segments?.single()?.fraction)
        assertEquals("100%", sleepDurationMeter(2_000)?.centerText)
        assertNull(sleepDurationMeter(0))
        assertNull(sleepDurationMeter(-10))
    }

    @Test
    fun durationDayMeterUsesSequentialArcsOnOneRing() {
        val meter = durationDayMeter(8 * 60 * 60 * 1000L, 4 * 60 * 60 * 1000L)

        assertEquals(HealthWidgetMeterStyle.Circle, meter?.style)
        assertEquals(
            listOf(
                HealthWidgetMeterSegment(1f / 3f, HealthWidgetMeterColor.Blue),
                HealthWidgetMeterSegment(1f / 6f, HealthWidgetMeterColor.Gold),
            ),
            meter?.segments,
        )
        assertEquals("Sleep · app use", meter?.centerText)
        val durationsOverDay = durationDayMeter(20 * 60 * 60 * 1000L, 8 * 60 * 60 * 1000L)
        assertEquals(
            listOf(
                HealthWidgetMeterSegment(20f / 24f, HealthWidgetMeterColor.Blue),
                HealthWidgetMeterSegment(4f / 24f, HealthWidgetMeterColor.Gold),
            ),
            durationsOverDay?.segments,
        )
        val appOnly = durationDayMeter(null, 4 * 60 * 60 * 1000L)
        assertEquals("app use", appOnly?.centerText)
        assertEquals(HealthWidgetMeterColor.Gold, appOnly?.segments?.single()?.color)
        assertNull(durationDayMeter(null, null))
    }

    @Test
    fun stepTargetMeterExistsOnlyWithTargetAndClampsProgressWithoutLosingReachedState() {
        assertNull(stepTargetMeter(4_000L, null))
        assertNull(stepTargetMeter(null, 10_000L))
        assertNull(stepTargetMeter(4_000L, 0L))

        val belowTarget = stepTargetMeter(4_000L, 10_000L)
        assertEquals(HealthWidgetMeterStyle.Arc, belowTarget?.style)
        assertEquals(HealthWidgetMeterSegment(0.4f, HealthWidgetMeterColor.Gold), belowTarget?.segments?.single())

        val aboveTarget = stepTargetMeter(12_000L, 10_000L)
        assertEquals(HealthWidgetMeterSegment(1f, HealthWidgetMeterColor.Green), aboveTarget?.segments?.single())
    }
}
