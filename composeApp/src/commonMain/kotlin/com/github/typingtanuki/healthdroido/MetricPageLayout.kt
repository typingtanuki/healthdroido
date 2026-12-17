package com.github.typingtanuki.healthdroido

internal enum class VitalBand {
    OVERNIGHT_AUTONOMIC,
    CARDIORESPIRATORY,
    EPISODIC_TARGETED,
}

private val episodicVitalTitles =
    setOf(
        "Blood pressure",
        "Pulse pressure",
        "Blood glucose",
        "Body temperature",
    )

private val bodySnapshotMetricTitles =
    setOf(
        "Height",
        "Adult BMI",
        "Adult BMI reference weight range",
        "Bone mass",
        "Body water mass",
        "Basal metabolic rate",
    )

internal fun vitalBandForTitle(title: String): VitalBand =
    when (title) {
        "Heart rate", "Respiratory rate", "Oxygen saturation", "Oxygen saturation meter", "VO₂ max" ->
            VitalBand.CARDIORESPIRATORY
        in episodicVitalTitles -> VitalBand.EPISODIC_TARGETED
        else -> VitalBand.OVERNIGHT_AUTONOMIC
    }

internal fun isEpisodicVitalTitle(title: String): Boolean = title in episodicVitalTitles

internal fun shouldCollapseEpisodicVital(
    hasPermission: Boolean,
    hasData: Boolean,
    isLoading: Boolean,
): Boolean = !isLoading && (!hasPermission || !hasData)

internal fun isBodySnapshotMetricTitle(title: String): Boolean = title in bodySnapshotMetricTitles

internal fun vitalWidgetOrder(title: String): Int =
    when (title) {
        "Personal trends" -> 0
        "Overnight vital trends" -> 1
        "Last night's HRV" -> 2
        "Heart-rate variability" -> 3
        "Resting heart rate" -> 4
        "HRV baseline" -> 5
        "Resting heart-rate baseline" -> 6
        "Heart rate" -> 0
        "Respiratory rate" -> 1
        "Oxygen saturation" -> 2
        "Oxygen saturation meter" -> 3
        "VO₂ max" -> 4
        "Blood pressure" -> 0
        "Pulse pressure" -> 1
        "Blood glucose" -> 2
        "Body temperature" -> 3
        else -> Int.MAX_VALUE
    }

internal fun bodyTrendWidgetOrder(title: String): Int =
    when (title) {
        "Weight" -> 0
        "Weight change · 90d" -> 1
        "Body fat" -> 2
        "Lean body mass" -> 3
        "Body fat · 90d" -> 4
        "Lean mass · 90d" -> 5
        else -> Int.MAX_VALUE
    }

internal fun bodySnapshotMetricOrder(title: String): Int =
    when (title) {
        "Height" -> 0
        "Adult BMI" -> 1
        "Adult BMI reference weight range" -> 2
        "Bone mass" -> 3
        "Body water mass" -> 4
        "Basal metabolic rate" -> 5
        else -> Int.MAX_VALUE
    }
