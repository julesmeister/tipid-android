package com.julesmeister.tipid.core.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.julesmeister.tipid.ui.icons.TipidIcons

sealed class TipidDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {

    data object Discover : TipidDestination(
        route = "discover",
        label = "Discover",
        icon = TipidIcons.Discover
    )

    data object Calendar : TipidDestination(
        route = "calendar",
        label = "Calendar",
        icon = TipidIcons.Calendar
    )

    data object Pantry : TipidDestination(
        route = "pantry",
        label = "Pantry",
        icon = TipidIcons.Pantry
    )

    data object NextGrocery : TipidDestination(
        route = "next_grocery",
        label = "Next grocery",
        icon = TipidIcons.Receipt
    )

    data object Profile : TipidDestination(
        route = "profile",
        label = "Profile",
        icon = TipidIcons.Profile
    )

    companion object {

        /** Order matters: two destinations sit on each side of the central Add action. */
        val primary: List<TipidDestination>
            get() = listOf(Discover, Calendar, Pantry, Profile)

        /** Tablets add Next grocery beside Pantry. Add stays in the middle. */
        val tablet: List<TipidDestination>
            get() = listOf(Discover, Calendar, Pantry, NextGrocery, Profile)

        /** Compatibility alias for code written before the Discover rename. */
        val Home: TipidDestination
            get() = Discover

        /** Compatibility alias for code written before the Calendar rename. */
        val Planner: TipidDestination
            get() = Calendar
    }
}
