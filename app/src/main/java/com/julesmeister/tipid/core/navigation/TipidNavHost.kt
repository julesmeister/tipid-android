package com.julesmeister.tipid.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.julesmeister.tipid.feature.home.HomeScreen
import com.julesmeister.tipid.feature.pantry.PantryScreen
import com.julesmeister.tipid.feature.planner.PlannerScreen
import com.julesmeister.tipid.feature.profile.ProfileScreen

@Composable
fun TipidNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = TipidDestination.Home.route,
        modifier = modifier
    ) {
        composable(TipidDestination.Home.route) {
            HomeScreen()
        }

        composable(TipidDestination.Pantry.route) {
            PantryScreen()
        }

        composable(TipidDestination.Planner.route) {
            PlannerScreen()
        }

        composable(TipidDestination.Profile.route) {
            ProfileScreen()
        }
    }
}