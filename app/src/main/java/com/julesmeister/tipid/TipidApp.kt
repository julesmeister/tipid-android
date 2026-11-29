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
import androidx.compose.ui.graphics.graphicsLayer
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
    var isReceiptImportVisible by rememberSaveable { mutableStateOf(false) }
    var isGroceryVisible by rememberSaveable { mutableStateOf(false) }

    val tabletNav = androidx.compose.ui.platform.LocalConfiguration.current
          .smallestScreenWidthDp >= 600
      val navDestinations = if (tabletNav) TipidDestination.tablet else TipidDestination.primary
      val navItems = navDestinations.map { destination ->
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

    val addBackdropScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isAddSheetVisible) 0.985f else 1f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 280),
        label = "addBackdropScale"
    )

    Scaffold(        containerColor = MaterialTheme.colorScheme.background,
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
            modifier = Modifier
                .padding(innerPadding)
                .graphicsLayer {
                    scaleX = addBackdropScale
                    scaleY = addBackdropScale
                }
        )
    }

    if (isSignedIn && isAddSheetVisible) {
        com.julesmeister.tipid.ui.add.TipidAddSheet(
            onDismiss = { isAddSheetVisible = false },
            onAction = { action ->
                isAddSheetVisible = false

                when (action) {
                    com.julesmeister.tipid.ui.add.TipidAddAction.RECEIPT -> {
                        isReceiptImportVisible = true
                    }

                    com.julesmeister.tipid.ui.add.TipidAddAction.INGREDIENT -> {
                        navigateTo(TipidDestination.Pantry.route)
                    }

                    com.julesmeister.tipid.ui.add.TipidAddAction.MEAL -> {
                        navigateTo(TipidDestination.Calendar.route)
                    }

                    com.julesmeister.tipid.ui.add.TipidAddAction.GROCERY -> {
                        isGroceryVisible = true
                    }
                }
            }
        )
    }

    if (isSignedIn && isGroceryVisible) {
        com.julesmeister.tipid.feature.grocery.GroceryQuickSheet(
            onDismiss = { isGroceryVisible = false }
        )
    }

    if (isSignedIn && isReceiptImportVisible) {
        com.julesmeister.tipid.feature.receipt.ReceiptCaptureFlow(
            onDismiss = {
                isReceiptImportVisible = false
            },
            onImported = {
                isReceiptImportVisible = false
                navigateTo(TipidDestination.Pantry.route)
            }
        )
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
