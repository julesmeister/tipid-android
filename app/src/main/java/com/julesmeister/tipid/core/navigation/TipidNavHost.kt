package com.julesmeister.tipid.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.julesmeister.tipid.domain.model.UserProfile
import com.julesmeister.tipid.feature.home.HomeScreen
import com.julesmeister.tipid.feature.pantry.PantryScreen
import com.julesmeister.tipid.feature.grocery.NextGroceryScreen
import com.julesmeister.tipid.feature.planner.PlannerScreen
import com.julesmeister.tipid.feature.profile.AccountScreen
import com.julesmeister.tipid.feature.profile.GuestProfileScreen

@Composable
fun TipidNavHost(
    navController: NavHostController,
    isSignedIn: Boolean,
    profile: UserProfile?,
    onRequestSignIn: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = TipidDestination.Discover.route,
        modifier = modifier
    ) {
        composable(TipidDestination.Discover.route) {
            HomeScreen()
        }

        composable(TipidDestination.Calendar.route) {
            PlannerScreen()
        }

        composable(TipidDestination.Pantry.route) {
            PantryScreen()
          }
          composable(TipidDestination.NextGrocery.route) {
              NextGroceryScreen()
        }

        composable(TipidDestination.Profile.route) {
            if (isSignedIn) {
                AccountScreen(profile = profile, onSignOut = onSignOut)
            } else {
                GuestProfileScreen(onSignIn = onRequestSignIn)
            }
        }
    }
}
