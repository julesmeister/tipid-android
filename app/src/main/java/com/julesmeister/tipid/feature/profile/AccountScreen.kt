package com.julesmeister.tipid.feature.profile
import com.julesmeister.tipid.ui.components.TipidProfileHeader

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.icons.TipidIcons
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.julesmeister.tipid.BuildConfig
import com.julesmeister.tipid.domain.model.UserProfile
import com.julesmeister.tipid.feature.profile.setup.ProfileSetupPresentation
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidListRow
import com.julesmeister.tipid.ui.components.TipidPageHeader
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidScreen
import com.julesmeister.tipid.ui.components.TipidSidePanelHost
import com.julesmeister.tipid.ui.components.tipidUseSidePanel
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
    var showHousehold by rememberSaveable(profile?.id) { mutableStateOf(false) }
    var showPreferences by rememberSaveable(profile?.id) { mutableStateOf(false) }
    var showNotifications by rememberSaveable(profile?.id) { mutableStateOf(false) }
    var listVersion by remember { mutableIntStateOf(0) }
    val householdVisible = profile != null && showHousehold
    val preferencesVisible = profile != null && showPreferences
    val notificationsVisible = profile != null && showNotifications
    val sidePanel = tipidUseSidePanel()
    fun openOnly(which: Int) {
        showHousehold = which == 1
        showPreferences = which == 2
        showNotifications = which == 3
        listVersion += 1
    }
    val page = when {
        householdVisible -> 1
        preferencesVisible -> 2
        notificationsVisible -> 3
        else -> 0
    }
    val lastPage = remember { intArrayOf(1) }
    if (page != 0) lastPage[0] = page
    val closePanel: () -> Unit = { openOnly(0) }
    if (!sidePanel) {
        BackHandler(enabled = page != 0, onBack = closePanel)
        AnimatedContent(
            targetState = page,
            transitionSpec = { accountPageTransition(initialState, targetState) },
            label = "accountPages"
        ) { target ->
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                when (target) {
                    1 -> HouseholdScreen(onBack = closePanel)
                    2 -> PreferencesScreen(onBack = closePanel)
                    3 -> NotificationCenterScreen(onBack = closePanel, onOpenPreferences = { openOnly(2) })
                    else -> AccountList(
                        profile = profile,
                        onSignOut = onSignOut,
                        onOpenHousehold = { openOnly(1) },
                        onOpenPreferences = { openOnly(2) },
                        onOpenNotifications = { openOnly(3) },
                        refresh = listVersion,
                        modifier = Modifier
                    )
                }
            }
        }
        return
    }
    Row(modifier = Modifier.fillMaxSize()) {
        AccountList(
            profile = profile,
            onSignOut = onSignOut,
            onOpenHousehold = { openOnly(1) },
            onOpenPreferences = { openOnly(2) },
            onOpenNotifications = { openOnly(3) },
            refresh = listVersion,
            modifier = Modifier.weight(1f)
        )
        TipidSidePanelHost(open = page != 0, onClose = closePanel) {
            AnimatedContent(
                targetState = lastPage[0],
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                label = "accountPanel"
            ) { target ->
                when (target) {
                    1 -> HouseholdScreen(onBack = closePanel)
                    2 -> PreferencesScreen(onBack = closePanel)
                    3 -> NotificationCenterScreen(onBack = closePanel, onOpenPreferences = { openOnly(2) })
                    else -> Unit
                }
            }
        }
    }
}

@Composable
private fun AccountList(
    profile: UserProfile?,
    onSignOut: () -> Unit,
    onOpenHousehold: () -> Unit,
    onOpenPreferences: () -> Unit,
    onOpenNotifications: () -> Unit,
    refresh: Int,
    modifier: Modifier = Modifier
) {
    TipidScreen(modifier = modifier) {
        item {
            TipidProfileHeader(
                name = ProfileSetupPresentation.previewName(profile?.displayName.orEmpty()),
                initials = ProfileSetupPresentation.initials(
                    profile?.displayName.orEmpty(),
                    profile?.username.orEmpty()
                ),
                subtitle = ProfilePresentation.identitySubtitle(profile),
                seed = ProfilePresentation.artworkSeed(profile),
                positiveChip = "Signed in"
            )
        }
        if (profile != null) {
            item {
                ProfileKitchenCard()
            }
            item {
                HouseholdEntryCard(onOpen = onOpenHousehold)
            }

            item {
                key(refresh) { PreferencesEntryCard(onOpen = onOpenPreferences) }
            }

            item {
                key(refresh) { NotificationEntryCard(onOpen = onOpenNotifications) }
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
            SwipeToSignOut(
                onSignOut = onSignOut
            )
        }
    }
}

/**
 * Deliberately requires a full gesture instead of an accidental tap.
 * The thumb tracks the finger, settles back when released early, and only
 * invokes the existing sign-out callback after crossing the completion mark.
 */
@Composable
private fun SwipeToSignOut(
    onSignOut: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }

    var trackWidth by remember { mutableStateOf(0f) }
    val thumbSize = 52.dp
    val horizontalInset = 6.dp
    val density = androidx.compose.ui.platform.LocalDensity.current

    val thumbPixels = with(density) { thumbSize.toPx() }
    val horizontalInsetPixels = with(density) { horizontalInset.toPx() }

    val maximumOffset =
        (trackWidth - thumbPixels - (horizontalInsetPixels * 2f))
            .coerceAtLeast(0f)

    val progress =
        if (maximumOffset > 0f) {
            (offset.value / maximumOffset).coerceIn(0f, 1f)
        } else {
            0f
        }

    val complete = progress >= 0.82f

    val trackColor =
        Color(
            red = lerpChannel(
                MaterialTheme.colorScheme.surfaceContainer.red,
                MaterialTheme.colorScheme.errorContainer.red,
                progress
            ),
            green = lerpChannel(
                MaterialTheme.colorScheme.surfaceContainer.green,
                MaterialTheme.colorScheme.errorContainer.green,
                progress
            ),
            blue = lerpChannel(
                MaterialTheme.colorScheme.surfaceContainer.blue,
                MaterialTheme.colorScheme.errorContainer.blue,
                progress
            ),
            alpha = 1f
        )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        color = trackColor,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        ),
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .onSizeChanged { size ->
                    trackWidth = size.width.toFloat()
                }
                .semantics {
                    role = Role.Button
                    contentDescription =
                        "Swipe right to sign out of Tipid"
                }
                .pointerInput(maximumOffset) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()

                            scope.launch {
                                offset.snapTo(
                                    (offset.value + dragAmount)
                                        .coerceIn(0f, maximumOffset)
                                )
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                if (maximumOffset > 0f &&
                                    offset.value >= maximumOffset * 0.82f
                                ) {
                                    offset.animateTo(
                                        targetValue = maximumOffset,
                                        animationSpec = tween(
                                            durationMillis = 120,
                                            easing = FastOutSlowInEasing
                                        )
                                    )

                                    onSignOut()
                                } else {
                                    offset.animateTo(
                                        targetValue = 0f,
                                        animationSpec = tween(
                                            durationMillis = 260,
                                            easing = FastOutSlowInEasing
                                        )
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                offset.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(
                                        durationMillis = 220,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 70.dp)
                    .graphicsLayer {
                        alpha = 1f - (progress * 0.55f)
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text =
                        if (complete) {
                            "Release to sign out"
                        } else {
                            "Swipe to sign out"
                        },
                    style = MaterialTheme.typography.labelLarge,
                    color =
                        if (complete) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    maxLines = 1
                )

                Text(
                    text = "Guest mode stays available",
                    style = MaterialTheme.typography.labelSmall,
                    color =
                        if (complete) {
                            MaterialTheme.colorScheme.onErrorContainer
                                .copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = horizontalInset)
                    .graphicsLayer {
                        translationX = offset.value
                        scaleX = 1f + (progress * 0.05f)
                        scaleY = 1f + (progress * 0.05f)
                    }
                    .size(thumbSize)
                    .clip(CircleShape)
                    .background(
                        if (complete) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onBackground
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = TipidIcons.ChevronRight,
                    contentDescription = null,
                    tint =
                        if (complete) {
                            MaterialTheme.colorScheme.onError
                        } else {
                            MaterialTheme.colorScheme.background
                        },
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            translationX = progress * 2.dp.toPx()
                        }
                )
            }

            if (progress < 0.08f) {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SwipeHintDot(alpha = 0.28f)
                    SwipeHintDot(alpha = 0.48f)
                    SwipeHintDot(alpha = 0.72f)
                }
            }
        }
    }
}

@Composable
private fun SwipeHintDot(
    alpha: Float
) {
    Box(
        modifier = Modifier
            .size(4.dp)
            .clip(CircleShape)
            .background(
                MaterialTheme.colorScheme.onSurfaceVariant.copy(
                    alpha = alpha
                )
            )
    )
}

private fun lerpChannel(
    start: Float,
    end: Float,
    fraction: Float
): Float =
    start + ((end - start) * fraction.coerceIn(0f, 1f))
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

/** Slide in from the right when opening, slide out to the right when closing. */
private fun accountPageTransition(from: Int, to: Int): ContentTransform {
    val slide = tween<IntOffset>(300, easing = FastOutSlowInEasing)
    val fade = tween<Float>(220)
    return when {
        from == 0 && to != 0 -> (
            slideInHorizontally(slide) { it } + fadeIn(fade)
        ) togetherWith (
            slideOutHorizontally(slide) { -it / 4 } + fadeOut(fade)
        )
        to == 0 -> (
            (slideInHorizontally(slide) { -it / 4 } + fadeIn(fade)) togetherWith
                (slideOutHorizontally(slide) { it } + fadeOut(fade))
        ).apply { targetContentZIndex = -1f }
        else -> fadeIn(fade) togetherWith fadeOut(fade)
    }
}
