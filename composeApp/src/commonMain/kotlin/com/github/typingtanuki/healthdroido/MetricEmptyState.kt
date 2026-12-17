package com.github.typingtanuki.healthdroido

internal enum class MetricEmptyStateKind {
    ProviderUnavailable,
    ProviderUpdateRequired,
    AndroidOnly,
    PermissionNeeded,
    OlderHistoryRestricted,
    DataUnavailable,
    NoRecords,
}

internal fun isHealthConnectCategory(category: HealthCategory): Boolean =
    when (category) {
        HealthCategory.Activity, HealthCategory.Sleep, HealthCategory.Vitals, HealthCategory.Body -> true
        HealthCategory.Wellness, HealthCategory.Weather -> false
    }

internal fun isHealthConnectMetric(
    category: HealthCategory,
    widgetTitle: String,
): Boolean =
    isHealthConnectCategory(category) ||
        (
            category == HealthCategory.Wellness &&
                (
                    widgetTitle.startsWith("Hydration logged") ||
                        widgetTitle.startsWith("Nutrition logged") ||
                        widgetTitle.startsWith("Mindfulness sessions") ||
                        widgetTitle.startsWith("Caffeine timing + sleep")
                )
        )

internal fun metricEmptyStateKind(
    category: HealthCategory,
    healthConnectStatus: HealthConnectStatus,
    hasPermission: Boolean,
    historyAccessAvailable: Boolean,
    historyAccessGranted: Boolean,
    widgetTitle: String = "",
    unavailableReason: HealthWidgetUnavailableReason? = null,
): MetricEmptyStateKind {
    if (isHealthConnectMetric(category, widgetTitle)) {
        when (healthConnectStatus) {
            HealthConnectStatus.Unavailable -> return MetricEmptyStateKind.ProviderUnavailable
            HealthConnectStatus.UpdateRequired -> return MetricEmptyStateKind.ProviderUpdateRequired
            HealthConnectStatus.AndroidOnly -> return MetricEmptyStateKind.AndroidOnly
            HealthConnectStatus.Available -> Unit
        }
    }
    if (unavailableReason != null) return MetricEmptyStateKind.DataUnavailable
    if (!hasPermission) return MetricEmptyStateKind.PermissionNeeded
    if (isHealthConnectMetric(category, widgetTitle) && historyAccessAvailable && !historyAccessGranted) {
        return MetricEmptyStateKind.OlderHistoryRestricted
    }
    return MetricEmptyStateKind.NoRecords
}

internal fun metricEmptyStateMessage(
    kind: MetricEmptyStateKind,
    category: HealthCategory,
    unavailableMessage: String? = null,
): String =
    when (kind) {
        MetricEmptyStateKind.ProviderUnavailable -> "Health Connect unavailable"
        MetricEmptyStateKind.ProviderUpdateRequired -> "Update Health Connect"
        MetricEmptyStateKind.AndroidOnly -> "Health Connect is available only on Android"
        MetricEmptyStateKind.PermissionNeeded -> "Permission needed"
        MetricEmptyStateKind.OlderHistoryRestricted ->
            "No records returned for this window. Access to records older than 30 days is off."
        MetricEmptyStateKind.DataUnavailable ->
            unavailableMessage?.takeIf { it.isNotBlank() }
                ?: "This record is unavailable from Health Connect."
        MetricEmptyStateKind.NoRecords ->
            when {
                category == HealthCategory.Vitals -> "No recorded readings for this window"
                category == HealthCategory.Activity -> "No recorded activity for this window"
                category == HealthCategory.Sleep -> "No recorded sleep for this window"
                category == HealthCategory.Body -> "No recorded body measurements for this window"
                else -> "No recorded data for this window"
            }
    }
