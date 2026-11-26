package com.julesmeister.tipid.core.navigation

sealed class TipidDestination(
    val route: String,
    val label: String,
    val emoji: String
) {

    data object Home : TipidDestination(
        route = "home",
        label = "Home",
        emoji = "🏠"
    )

    data object Pantry : TipidDestination(
        route = "pantry",
        label = "Pantry",
        emoji = "🥬"
    )

    data object Planner : TipidDestination(
        route = "planner",
        label = "Planner",
        emoji = "📅"
    )

    data object Profile : TipidDestination(
        route = "profile",
        label = "Profile",
        emoji = "👤"
    )
}