package com.julesmeister.tipid.feature.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.BuildConfig
import com.julesmeister.tipid.domain.model.UserProfile
import com.julesmeister.tipid.feature.profile.setup.ProfileSetupPresentation
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidListRow
import com.julesmeister.tipid.ui.components.TipidPageHeader
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidScreen
import com.julesmeister.tipid.ui.components.TipidSecondaryButton
import com.julesmeister.tipid.ui.components.TipidSectionTitle
import com.julesmeister.tipid.ui.components.TipidStatusDot
import com.julesmeister.tipid.ui.theme.TipidThemeTokens

// Artwork is always light-toned, so overlay text uses fixed ink in both themes.
private val ArtworkInk = Color(0xFF1A1A18)
private val ArtworkInkSoft = Color(0xFF4A4740)
private val ArtworkPaper = Color(0xFFF6F4EF)

@Composable
fun AccountScreen(
    profile: UserProfile?,
    onSignOut: () -> Unit
) {
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }

    TipidScreen {
        item {
            TipidPageHeader(
                eyebrow = "Profile",
                title = "Your account",
                supportingText = "How you appear across Tipid."
            )
        }

        item {
            IdentityCard(
                initials = ProfileSetupPresentation.initials(
                    profile?.displayName.orEmpty(),
                    profile?.username.orEmpty()
                ),
                name = ProfileSetupPresentation.previewName(profile?.displayName.orEmpty()),
                subtitle = ProfilePresentation.identitySubtitle(profile),
                seed = ProfilePresentation.artworkSeed(profile)
            )
        }

        if (profile != null) {
            item {
                ProfileGroup(title = "Account") {
                    val details = ProfilePresentation.accountDetails(profile)
                    details.forEachIndexed { index, detail ->
                        TipidListRow(
                            title = detail.label,
                            metadata = detail.value,
                            showDivider = index < details.lastIndex
                        )
                    }
                }
            }
        }

//        item {
//            ProfileGroup(title = "Security") {
//                TipidListRow(
//                    title = "Sign-in",
//                    supportingText = "Handled by Amazon Cognito. Tipid never stores your password.",
//                    showDivider = false
//                )
//            }
//        }

        item {
            ProfileGroup(title = "About") {
                TipidListRow(
                    title = "Version",
                    metadata = BuildConfig.VERSION_NAME,
                    showDivider = false
                )
            }
        }

        item {
            TipidSecondaryButton(
                text = "Sign out",
                onClick = { confirmSignOut = true }
            )
        }
    }

    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            containerColor = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp,
            title = {
                Text(
                    text = "Sign out of Tipid?",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "You can keep browsing as a guest and sign back in anytime.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmSignOut = false
                        onSignOut()
                    }
                ) {
                    Text("Sign out")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmSignOut = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun GuestProfileScreen(
    onSignIn: () -> Unit
) {
    TipidScreen {
        item {
            TipidPageHeader(
                eyebrow = "Profile",
                title = "Make Tipid yours",
                supportingText = "You're browsing as a guest."
            )
        }

        item {
            GuestHero()
        }

        item {
            ProfileGroup(title = "With an account") {
                val benefits = ProfilePresentation.guestBenefits
                benefits.forEachIndexed { index, benefit ->
                    TipidListRow(
                        title = benefit.title,
                        supportingText = benefit.description,
                        leading = {
                            TipidStatusDot(color = MaterialTheme.colorScheme.secondary)
                        },
                        showDivider = index < benefits.lastIndex
                    )
                }
            }
        }

        item {
            TipidPrimaryButton(
                text = "Sign in or create account",
                onClick = onSignIn
            )
        }

        item {
            ProfileGroup(title = "About") {
                TipidListRow(
                    title = "Version",
                    metadata = BuildConfig.VERSION_NAME,
                    showDivider = false
                )
            }
        }
    }
}

@Composable
private fun IdentityCard(
    initials: String,
    name: String,
    subtitle: String,
    seed: Int
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(MaterialTheme.shapes.extraLarge)
    ) {
        TipidArtwork(
            modifier = Modifier.fillMaxSize(),
            seed = seed
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(ArtworkInk),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleLarge,
                    color = ArtworkPaper
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleLarge,
                    color = ArtworkInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArtworkInkSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GuestHero() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clip(MaterialTheme.shapes.extraLarge)
    ) {
        TipidArtwork(
            modifier = Modifier.fillMaxSize(),
            seed = 5
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TipidEyebrow(text = "Guest")

            Text(
                text = "Your kitchen, saved",
                style = MaterialTheme.typography.headlineSmall,
                color = ArtworkInk
            )

            Text(
                text = "Sign in to keep everything in one place.",
                style = MaterialTheme.typography.bodyMedium,
                color = ArtworkInkSoft
            )
        }
    }
}

@Composable
private fun ProfileGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val spacing = TipidThemeTokens.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
        TipidSectionTitle(text = title)

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = spacing.medium),
                content = content
            )
        }
    }
}
