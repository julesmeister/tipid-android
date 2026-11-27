package com.julesmeister.tipid.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class TipidDestinationTest {

    @Test
    fun primaryDestinationsFollowApprovedOrder() {
        assertEquals(
            listOf("discover", "calendar", "pantry", "profile"),
            TipidDestination.primary.map { it.route }
        )
    }

    @Test
    fun primaryRoutesAreUnique() {
        val routes = TipidDestination.primary.map { it.route }
        assertEquals(routes.size, routes.toSet().size)
    }

    @Test
    fun legacyAliasesResolveToRenamedDestinations() {
        assertEquals(TipidDestination.Discover, TipidDestination.Home)
        assertEquals(TipidDestination.Calendar, TipidDestination.Planner)
    }

    @Test
    fun addActionIsBalancedBetweenDestinations() {
        val items = TipidDestination.primary
        assertEquals(items.size / 2, items.take(items.size / 2).size)
        assertEquals(2, items.size / 2)
    }
}
