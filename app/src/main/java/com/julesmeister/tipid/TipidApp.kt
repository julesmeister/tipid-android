package com.julesmeister.tipid

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.julesmeister.tipid.core.navigation.TipidDestination
import com.julesmeister.tipid.core.navigation.TipidNavHost
import com.julesmeister.tipid.feature.auth.AuthScreen
import com.julesmeister.tipid.feature.profile.setup.CompleteProfileScreen
import com.julesmeister.tipid.ui.components.TipidActionTile
import com.julesmeister.tipid.ui.components.TipidFloatingNavigationBar
import com.julesmeister.tipid.ui.components.TipidFullScreenLoading
import com.julesmeister.tipid.ui.components.TipidNavItem
import com.julesmeister.tipid.ui.components.TipidNotice
import com.julesmeister.tipid.ui.icons.TipidIcons
import com.julesmeister.tipid.ui.theme.TipidThemeTokens

@Composable
fun TipidApp(
    viewModel: AppViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var isAuthVisible by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState) {
        if (uiState !is AppUiState.Guest) {
            isAuthVisible = false
        }
    }

    when (val state = uiState) {
        AppUiState.Loading -> {
            TipidFullScreenLoading(message = "Getting things ready...")
        }

        AppUiState.ProfileRequired -> {
            CompleteProfileScreen(onCompleted = viewModel::refreshProfile)
        }

        else -> {
            Box(modifier = Modifier.fillMaxSize()) {
                MainTipidApp(
                    state = state,
                    onRequestSignIn = { isAuthVisible = true },
                    onSignOut = viewModel::signOut,
                    onRetry = viewModel::refreshProfile
                )

                if (isAuthVisible && state is AppUiState.Guest) {
                    AuthScreen(onClose = { isAuthVisible = false })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainTipidApp(
    state: AppUiState,
    onRequestSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onRetry: () -> Unit
) {
    val isSignedIn = state !is AppUiState.Guest
    val profile = (state as? AppUiState.Ready)?.profile

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var isAddSheetVisible by rememberSaveable { mutableStateOf(false) }

    val navItems = TipidDestination.primary.map { destination ->
        TipidNavItem(
            key = destination.route,
            label = destination.label,
            icon = destination.icon
        )
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            val bottomBanner =
                when (state) {
                    AppUiState.Guest -> {
                        com.julesmeister.tipid.ui.navigation.TipidBottomBanner(
                            title = "Browsing as a guest",
                            message = "Sign in to sync your pantry and plan meals.",
                            actionLabel = "Sign in",
                            onAction = onRequestSignIn
                        )
                    }

                    is AppUiState.Error -> {
                        com.julesmeister.tipid.ui.navigation.TipidBottomBanner(
                            title = "Couldn't load your profile",
                            message = state.message,
                            actionLabel = "Retry",
                            onAction = onRetry
                        )
                    }

                    else -> null
                }

            com.julesmeister.tipid.ui.navigation.TipidBottomNavigation(
                items = navItems.map { item ->
                    com.julesmeister.tipid.ui.navigation.TipidBottomNavItem(
                        key = item.key,
                        label = item.label,
                        icon = item.icon
                    )
                },
                selectedKey = currentRoute,
                onItemSelected = { item ->
                    navigateTo(item.key)
                },
                onAddClick = {
                    if (isSignedIn) {
                        isAddSheetVisible = true
                    } else {
                        onRequestSignIn()
                    }
                },
                banner = bottomBanner
            )
        }
    ) { innerPadding ->
        TipidNavHost(
            navController = navController,
            isSignedIn = isSignedIn,
            profile = profile,
            onRequestSignIn = onRequestSignIn,
            onSignOut = onSignOut,
            modifier = Modifier.padding(innerPadding)
        )
    }

    if (isAddSheetVisible) {
        ModalBottomSheet(
            onDismissRequest = { isAddSheetVisible = false },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = TipidThemeTokens.spacing.screenHorizontal)
                    .padding(bottom = TipidThemeTokens.spacing.extraLarge),
                verticalArrangement = Arrangement.spacedBy(TipidThemeTokens.spacing.small)
            ) {
                Text(
                    text = "Add to Tipid",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Text(
                    text = "What would you like to record?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                TipidActionTile(
                    label = "Pantry item",
                    supportingText = "Record ingredients you already have",
                    onClick = {
                        isAddSheetVisible = false
                        navigateTo(TipidDestination.Pantry.route)
                    },
                    icon = {
                        Icon(
                            imageVector = TipidIcons.Pantry,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                )

                TipidActionTile(
                    label = "Meal plan",
                    supportingText = "Schedule meals on your calendar",
                    onClick = {
                        isAddSheetVisible = false
                        navigateTo(TipidDestination.Calendar.route)
                    },
                    icon = {
                        Icon(
                            imageVector = TipidIcons.Calendar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                )

                TipidNotice(
                    title = "Receipt scanning",
                    message = "Coming soon. Scanned receipts will always be reviewed before anything is added to your pantry."
                )
            }
        }
    }
}

@Composable
private fun AccountBanner(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    val spacing = TipidThemeTokens.spacing

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenHorizontal)
            .padding(top = spacing.small),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Row(
            modifier = Modifier.padding(
                start = spacing.medium,
                end = spacing.extraSmall,
                top = spacing.extraSmall,
                bottom = spacing.extraSmall
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2
                )
            }

            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}
