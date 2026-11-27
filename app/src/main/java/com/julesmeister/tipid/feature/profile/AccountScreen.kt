package com.julesmeister.tipid.feature.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.julesmeister.tipid.domain.model.UserProfile
import com.julesmeister.tipid.ui.components.TipidEmptyState
import com.julesmeister.tipid.ui.components.TipidListRow
import com.julesmeister.tipid.ui.components.TipidScreen
import com.julesmeister.tipid.ui.components.TipidSecondaryButton
import com.julesmeister.tipid.ui.components.TipidSection
import com.julesmeister.tipid.ui.components.TipidStaticScreen
import com.julesmeister.tipid.ui.components.TipidTopBar

@Composable
fun AccountScreen(
    profile: UserProfile?,
    onSignOut: () -> Unit
) {
    TipidScreen {
        item {
            TipidTopBar(
                title = profile?.displayName ?: "Profile",
                subtitle = profile?.email ?: "Signed in"
            )
        }

        if (profile != null) {
            item {
                TipidSection(title = "ACCOUNT") {
                    Column {
                        TipidListRow(title = "Display name", metadata = profile.displayName)
                        TipidListRow(title = "Username", metadata = profile.username)
                        TipidListRow(
                            title = "Email",
                            metadata = profile.email ?: "Not provided",
                            showDivider = false
                        )
                    }
                }
            }
        }

        item {
            TipidSecondaryButton(
                text = "Sign out",
                onClick = onSignOut
            )
        }
    }
}

@Composable
fun GuestProfileScreen(
    onSignIn: () -> Unit
) {
    TipidStaticScreen {
        TipidTopBar(
            title = "Profile",
            subtitle = "Browsing as a guest"
        )

        TipidEmptyState(
            title = "Make Tipid yours",
            message = "Sign in to save your profile, sync your pantry, and plan meals across devices.",
            actionLabel = "Sign in or create account",
            onActionClick = onSignIn
        )
    }
}
