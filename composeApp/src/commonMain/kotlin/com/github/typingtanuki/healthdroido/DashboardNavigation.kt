package com.github.typingtanuki.healthdroido

internal enum class DashboardDestination { Overview, Activity, Sleep, Vitals, More }

internal fun dashboardDestinationForTab(
    tabIndex: Int,
    overviewTabs: IntRange,
    activityTab: Int,
    sleepTab: Int,
    vitalsTab: Int,
): DashboardDestination = when {
    tabIndex in overviewTabs -> DashboardDestination.Overview
    tabIndex == activityTab -> DashboardDestination.Activity
    tabIndex == sleepTab -> DashboardDestination.Sleep
    tabIndex == vitalsTab -> DashboardDestination.Vitals
    else -> DashboardDestination.More
}
