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
}
