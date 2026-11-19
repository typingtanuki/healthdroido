package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class SkinTemperatureTrendTest {
    @Test
    fun keepsNegativeAndZeroDeltasWithinTheExactCurrentContext() {
        val zone = ZoneId.of("UTC")
        val date = LocalDate.parse("2026-10-01")
        val context = SkinTemperatureContext("vendor.app", "watch:model-a", 3, 36.5)
        fun observation(hour: Int, value: Double, source: String = "vendor.app", device: String? = "watch:model-a", reference: Double? = 36.5) =
            SkinTemperatureObservation(
                date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli(),
                value,
                source,
                source,
                device,
                3,
                reference,
            )
        val observations = listOf(
            observation(8, -0.4),
            observation(9, 0.0),
            observation(10, 0.2),
            observation(11, 0.8, reference = 36.6),
            observation(12, 1.0, source = "other.app"),
            observation(13, 1.2, device = "watch:model-b"),
        )

        val bars = skinTemperatureHistoryBars(observations, context, date, 2, zone)

        assertEquals(-0.4f, bars[0].min)
        assertEquals(0.2f, bars[0].max)
        assertEquals("vendor.app", bars[0].sourceSummary)
        assertFalse(bars[1].hasValue)
    }

    @Test
    fun missingDeviceOrVendorReferenceDoesNotCreateAComparableChart() {
        val zone = ZoneId.of("UTC")
        val date = LocalDate.parse("2026-10-01")
        val observation = SkinTemperatureObservation(
            date.atStartOfDay(zone).toInstant().toEpochMilli(),
            -0.2,
            "vendor.app",
            "Vendor",
            null,
            3,
            null,
        )

        val bars = skinTemperatureHistoryBars(
            listOf(observation),
            SkinTemperatureContext("vendor.app", null, 3, null),
            date,
            1,
            zone,
        )

        assertFalse(bars.single().hasValue)
    }

    @Test
    fun missingMeasurementSiteDoesNotCreateAComparableChart() {
        val zone = ZoneId.of("UTC")
        val date = LocalDate.parse("2026-10-01")
        val observation = SkinTemperatureObservation(
            date.atStartOfDay(zone).toInstant().toEpochMilli(),
            0.0,
            "vendor.app",
            "Vendor",
            "watch:model-a",
            0,
            36.5,
        )

        val bars = skinTemperatureHistoryBars(
            listOf(observation),
            SkinTemperatureContext("vendor.app", "watch:model-a", 0, 36.5),
            date,
            1,
            zone,
        )

        assertFalse(bars.single().hasValue)
    }
}
