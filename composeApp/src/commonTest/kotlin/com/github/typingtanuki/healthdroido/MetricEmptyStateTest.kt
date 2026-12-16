package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals

class MetricEmptyStateTest {
    @Test
    fun healthConnectProviderStatesTakePrecedenceOverPermissionPrompts() {
        assertEquals(
            MetricEmptyStateKind.ProviderUnavailable,
            metricEmptyStateKind(HealthCategory.Vitals, HealthConnectStatus.Unavailable, false, true, false),
        )
        assertEquals(
            MetricEmptyStateKind.ProviderUpdateRequired,
            metricEmptyStateKind(HealthCategory.Sleep, HealthConnectStatus.UpdateRequired, false, true, false),
        )
        assertEquals(
            MetricEmptyStateKind.AndroidOnly,
            metricEmptyStateKind(HealthCategory.Body, HealthConnectStatus.AndroidOnly, false, true, false),
        )
    }

    @Test
    fun availableProviderDistinguishesPermissionHistoryLimitAndNoRecords() {
        assertEquals(
            MetricEmptyStateKind.PermissionNeeded,
            metricEmptyStateKind(HealthCategory.Activity, HealthConnectStatus.Available, false, true, false),
        )
        assertEquals(
            MetricEmptyStateKind.OlderHistoryRestricted,
            metricEmptyStateKind(HealthCategory.Vitals, HealthConnectStatus.Available, true, true, false),
        )
        assertEquals(
            MetricEmptyStateKind.NoRecords,
            metricEmptyStateKind(HealthCategory.Vitals, HealthConnectStatus.Available, true, true, true),
        )
        assertEquals(
            "No recorded readings for this window",
            metricEmptyStateMessage(MetricEmptyStateKind.NoRecords, HealthCategory.Vitals),
        )
        assertEquals(
            "No records returned for this window. Access to records older than 30 days is off.",
            metricEmptyStateMessage(MetricEmptyStateKind.OlderHistoryRestricted, HealthCategory.Vitals),
        )
    }

    @Test
    fun explicitUnavailableStatesPrecedeHistoryLimitsAndCaffeineComparisonUsesHealthConnect() {
        assertEquals(
            MetricEmptyStateKind.DataUnavailable,
            metricEmptyStateKind(
                HealthCategory.Wellness,
                HealthConnectStatus.Available,
                true,
                true,
                false,
                "Mindfulness sessions · 7d",
                HealthWidgetUnavailableReason.Unsupported,
            ),
        )
        assertEquals(
            MetricEmptyStateKind.DataUnavailable,
            metricEmptyStateKind(
                HealthCategory.Wellness,
                HealthConnectStatus.Available,
                true,
                true,
                false,
                "Hydration logged · 7d",
                HealthWidgetUnavailableReason.ReadFailed,
            ),
        )
        assertEquals(
            "Mindfulness sessions are not supported by this Health Connect provider.",
            metricEmptyStateMessage(
                MetricEmptyStateKind.DataUnavailable,
                HealthCategory.Wellness,
                "Mindfulness sessions are not supported by this Health Connect provider.",
            ),
        )
        assertEquals(
            MetricEmptyStateKind.PermissionNeeded,
            metricEmptyStateKind(
                HealthCategory.Wellness,
                HealthConnectStatus.Available,
                false,
                false,
                false,
                "Caffeine timing + sleep · exploratory",
            ),
        )
    }

    @Test
    fun desktopAndAppContextStatesDoNotInheritHealthConnectAvailability() {
        assertEquals(
            MetricEmptyStateKind.PermissionNeeded,
            metricEmptyStateKind(HealthCategory.Wellness, HealthConnectStatus.AndroidOnly, false, false, false),
        )
        assertEquals(
            MetricEmptyStateKind.ProviderUnavailable,
            metricEmptyStateKind(
                HealthCategory.Wellness,
                HealthConnectStatus.Unavailable,
                false,
                false,
                false,
                "Hydration logged · 7d",
            ),
        )
        assertEquals(
            MetricEmptyStateKind.NoRecords,
            metricEmptyStateKind(HealthCategory.Weather, HealthConnectStatus.Unavailable, true, false, false),
        )
        assertEquals(
            "No recorded data for this window",
            metricEmptyStateMessage(MetricEmptyStateKind.NoRecords, HealthCategory.Weather),
        )
        assertEquals(
            "No recorded data for this window",
            metricEmptyStateMessage(MetricEmptyStateKind.NoRecords, HealthCategory.Wellness),
        )
    }
}
