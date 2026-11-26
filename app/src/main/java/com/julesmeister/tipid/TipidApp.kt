package com.julesmeister.tipid

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.julesmeister.tipid.core.navigation.TipidDestination
import com.julesmeister.tipid.core.navigation.TipidNavHost

@Composable
fun TipidApp() {

    val navController = rememberNavController()

    val destinations = listOf(
        TipidDestination.Home,
        TipidDestination.Pantry,
        TipidDestination.Planner,
        TipidDestination.Profile
    )

    val backStackEntry by navController.currentBackStackEntryAsState()

    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                destinations.forEach { destination ->

                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(TipidDestination.Home.route) {
                                    saveState = true
                                }

                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Text(destination.emoji)
                        },
                        label = {
                            Text(destination.label)
                        }
                    )
                }
            }
        }
    ) { innerPadding ->

        TipidNavHost(
            navController = navController,
            modifier = Modifier.padding(innerPadding)
        )
    }
}