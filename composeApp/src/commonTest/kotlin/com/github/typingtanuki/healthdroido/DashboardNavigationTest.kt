package com.github.typingtanuki.healthdroido

import kotlin.test.Test
import kotlin.test.assertEquals

class DashboardNavigationTest {
    @Test
    fun mapsPrimaryPagesAndGroupsOtherPagesUnderMore() {
        val overview = 1..2
        assertEquals(DashboardDestination.Overview, dashboardDestinationForTab(1, overview, 3, 4, 5))
        assertEquals(DashboardDestination.Overview, dashboardDestinationForTab(2, overview, 3, 4, 5))
        assertEquals(DashboardDestination.Activity, dashboardDestinationForTab(3, overview, 3, 4, 5))
        assertEquals(DashboardDestination.Sleep, dashboardDestinationForTab(4, overview, 3, 4, 5))
        assertEquals(DashboardDestination.Vitals, dashboardDestinationForTab(5, overview, 3, 4, 5))
        assertEquals(DashboardDestination.More, dashboardDestinationForTab(0, overview, 3, 4, 5))
        assertEquals(DashboardDestination.More, dashboardDestinationForTab(9, overview, 3, 4, 5))
    }

    @Test
    fun overviewIsAbsentWhenDailyOverviewPagesAreUnavailable() {
        assertEquals(DashboardDestination.More, dashboardDestinationForTab(0, 1..0, 2, 3, 4))
    }

    @Test
    fun activitySecondaryPageRemainsWithinActivityNavigation() {
        assertEquals(
            DashboardDestination.Activity,
            dashboardDestinationForTab(6, 1..2, 3, 4, 5, activityAliasTab = 6),
        )
    }

    @Test
    fun moreRemainsSelectedForUnpinnedDashboardPages() {
        assertEquals(true, moreNavigationShouldBeSelected(DashboardDestination.Activity, destinationIsPinned = false))
        assertEquals(false, moreNavigationShouldBeSelected(DashboardDestination.Activity, destinationIsPinned = true))
        assertEquals(true, moreNavigationShouldBeSelected(DashboardDestination.More, destinationIsPinned = true))
    }
}
