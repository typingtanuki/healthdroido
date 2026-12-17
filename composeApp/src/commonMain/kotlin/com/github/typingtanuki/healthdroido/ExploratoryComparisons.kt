package com.github.typingtanuki.healthdroido

private val exploratoryComparisonTitles =
    setOf(
        "Daily context + sleep + vitals · exploratory",
        "Daily context + sleep · exploratory",
        "Sleep + next-morning vitals · exploratory",
        "Exercise + next sleep",
        "Workout days + next-night sleep · exploratory",
        "Screen time + sleep · exploratory",
        "Caffeine timing + sleep · exploratory",
        "Weather + sleep · exploratory",
    )

internal fun isExploratoryComparisonWidget(title: String): Boolean = title in exploratoryComparisonTitles

internal fun pairedCoverageLabel(
    pairedCount: Int,
    windowCount: Int,
    minimumPairedCount: Int,
    period: String,
    eligible: Boolean,
): String =
    when {
        eligible -> "$pairedCount/$windowCount paired $period"
        pairedCount < minimumPairedCount -> "Collecting baseline · $pairedCount/$minimumPairedCount paired $period"
        else -> "$pairedCount/$windowCount paired $period · eligibility thresholds not met"
    }
