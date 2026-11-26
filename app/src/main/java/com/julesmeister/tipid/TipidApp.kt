package com.julesmeister.tipid

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.julesmeister.tipid.core.navigation.TipidDestination
import com.julesmeister.tipid.core.navigation.TipidNavHost
import com.julesmeister.tipid.feature.auth.LoginScreen
import com.julesmeister.tipid.feature.profile.setup.CompleteProfileScreen

@Composable
fun TipidApp(
    onLogin: () -> Unit,
    viewModel: AppViewModel =
        hiltViewModel()
) {
    val uiState by
        viewModel.uiState
            .collectAsStateWithLifecycle()

    when (val state = uiState) {
        AppUiState.Loading -> {
            Box(
                modifier =
                    Modifier.fillMaxSize(),
                contentAlignment =
                    Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        AppUiState.SignedOut -> {
            LoginScreen(
                onLogin = onLogin
            )
        }

        AppUiState.ProfileRequired -> {
            CompleteProfileScreen(
                onCompleted =
                    viewModel::refreshProfile
            )
        }

        is AppUiState.Ready -> {
            MainTipidApp()
        }

        is AppUiState.Error -> {
            LoginScreen(
                onLogin = onLogin,
                errorMessage = state.message
            )
        }
    }
}

@Composable
private fun MainTipidApp() {
    val navController =
        rememberNavController()

    val destinations =
        listOf(
            TipidDestination.Home,
            TipidDestination.Pantry,
            TipidDestination.Planner,
            TipidDestination.Profile
        )

    val backStackEntry by
        navController
            .currentBackStackEntryAsState()

    val currentRoute =
        backStackEntry
            ?.destination
            ?.route

    Scaffold(
        bottomBar = {
            NavigationBar {
                destinations.forEach {
                        destination ->
                    NavigationBarItem(
                        selected =
                            currentRoute ==
                                destination.route,
                        onClick = {
                            navController.navigate(
                                destination.route
                            ) {
                                popUpTo(
                                    TipidDestination
                                        .Home
                                        .route
                                ) {
                                    saveState = true
                                }

                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Text(
                                destination.emoji
                            )
                        },
                        label = {
                            Text(
                                destination.label
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        TipidNavHost(
            navController =
                navController,
            modifier =
                Modifier.padding(
                    innerPadding
                )
        )
    }
}
