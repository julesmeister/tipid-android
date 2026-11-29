package com.julesmeister.tipid.feature.profile

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.feature.pantry.PantrySoftField
import com.julesmeister.tipid.ui.components.TipidArtwork
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidListAvatar
import com.julesmeister.tipid.ui.components.TipidListBadge
import com.julesmeister.tipid.ui.components.TipidListChevron
import com.julesmeister.tipid.ui.components.TipidListDensity
import com.julesmeister.tipid.ui.components.TipidListDot
import com.julesmeister.tipid.ui.components.TipidListFilterBar
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListIcon
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidScreen
import com.julesmeister.tipid.ui.components.TipidSecondaryButton
import com.julesmeister.tipid.ui.components.TipidSectionTitle
import com.julesmeister.tipid.ui.icons.TipidIcons
import com.julesmeister.tipid.ui.theme.TipidThemeTokens

// Artwork is always light-toned, so overlay text uses fixed ink in both themes.
private val HouseholdInk = Color(0xFF1A1A18)
private val HouseholdInkSoft = Color(0xFF4A4740)

private val HouseholdNameSuggestions = listOf("Home", "Family", "Roommates", "Our kitchen")

private enum class HouseholdSetupStep { Overview, Edit, Review }

/** Profile entry: one tappable row in the same grouped style as the rest of Profile. */
@Composable
internal fun HouseholdEntryCard(onOpen: () -> Unit) {
    val entryModel: HouseholdViewModel = hiltViewModel()
    val household by entryModel.household.collectAsStateWithLifecycle()
    val spacing = TipidThemeTokens.spacing

    Column(verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
        TipidSectionTitle(text = "Household")

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 0.dp
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                TipidListItem(
                    title = household?.name ?: "Your household",
                    supporting = household?.let { householdMembersLabel(it.members.size) }
                          ?: "Share a pantry, grocery list, and meal plan",
                    leading = {
                        TipidListIcon(icon = TipidIcons.Profile, emphasized = true)
                    },
                    trailing = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TipidListBadge(text = if (household != null) "Manage" else "Set up")
                            TipidListChevron()
                        }
                    },
                    showDivider = false,
                    onClick = onOpen
                )
            }
        }
    }
}

@Composable
internal fun HouseholdScreen(onBack: () -> Unit) {
    var stepName by rememberSaveable { mutableStateOf(HouseholdSetupStep.Overview.name) }
    var name by rememberSaveable { mutableStateOf("") }
    val step = HouseholdSetupStep.valueOf(stepName)
    val trimmedName = name.trim()
    val model: HouseholdViewModel = hiltViewModel()
    val household by model.household.collectAsStateWithLifecycle()

    fun goTo(next: HouseholdSetupStep) {
        stepName = next.name
    }

    fun goBack() {
        when (step) {
            HouseholdSetupStep.Overview -> onBack()
            HouseholdSetupStep.Edit -> goTo(HouseholdSetupStep.Overview)
            HouseholdSetupStep.Review -> goTo(HouseholdSetupStep.Edit)
        }
    }

    BackHandler(enabled = step != HouseholdSetupStep.Overview) { goBack() }
    val current = household
    if (current != null) {
        HouseholdManageScreen(state = current, model = model, onBack = onBack)
        return
    }

    TipidScreen {
        item {
            HouseholdTopBar(step = step, onBack = { goBack() })
        }

        item {
            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(120)) },
                label = "householdStep"
            ) { current ->
                when (current) {
                    HouseholdSetupStep.Overview -> HouseholdOverview(
                        draftName = trimmedName,
                        onStart = { goTo(HouseholdSetupStep.Edit) },
                        onDiscard = { name = "" }
                    )

                    HouseholdSetupStep.Edit -> HouseholdNameStep(
                        name = name,
                        onNameChange = { name = it.take(40) },
                        onContinue = { model.create(trimmedName) }
                    )

                    HouseholdSetupStep.Review -> HouseholdReview(
                        name = trimmedName,
                        onEdit = { goTo(HouseholdSetupStep.Edit) },
                        onDiscard = {
                            name = ""
                            goTo(HouseholdSetupStep.Overview)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HouseholdTopBar(step: HouseholdSetupStep, onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceContainer)
                    .clickable(role = Role.Button, onClickLabel = "Back", onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = TipidIcons.ChevronRight,
                    contentDescription = null,
                    tint = colors.onSurface,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(180f)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                TipidEyebrow(
                    text = if (step == HouseholdSetupStep.Overview) "Profile" else "Household setup"
                )
                Text(
                    text = when (step) {
                        HouseholdSetupStep.Overview -> "Household"
                        HouseholdSetupStep.Edit -> "Name your household"
                        HouseholdSetupStep.Review -> "Review and confirm"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (step != HouseholdSetupStep.Overview) {
                Text(
                    text = "Step 1 of 1",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }

        if (step != HouseholdSetupStep.Overview) {
            HouseholdProgress(filled = 2)
        }
    }
}

@Composable
private fun HouseholdProgress(filled: Int) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(2) { index ->
            val segment by animateColorAsState(
                targetValue = if (index < filled) colors.onBackground else colors.surfaceContainer,
                animationSpec = tween(240),
                label = "householdProgress$index"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(segment)
            )
        }
    }
}

@Composable
private fun HouseholdHero(
    title: String,
    subtitle: String,
    seed: Int,
    eyebrow: String? = null
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(MaterialTheme.shapes.extraLarge)
    ) {
        TipidArtwork(modifier = Modifier.fillMaxSize(), seed = seed)

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (eyebrow != null) {
                Text(
                    text = eyebrow.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = HouseholdInkSoft
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = HouseholdInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = HouseholdInkSoft,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HouseholdOverview(
    draftName: String,
    onStart: () -> Unit,
    onDiscard: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        HouseholdHero(
            title = "Cook and shop together",
            subtitle = "One pantry, one grocery list, and one meal plan for everyone at home.",
            seed = 3
        )

        TipidListGroup(title = "What you'll share") {
            TipidListItem(
                title = "Pantry",
                supporting = "Everyone sees what is in stock and what expires soon",
                leading = { TipidListIcon(icon = TipidIcons.Pantry, tone = TipidListTone.Positive) },
                density = TipidListDensity.Compact
            )
            TipidListItem(
                title = "Grocery list",
                supporting = "Add items and tick them off from any phone",
                leading = { TipidListIcon(icon = TipidIcons.Receipt, tone = TipidListTone.Accent) },
                density = TipidListDensity.Compact
            )
            TipidListItem(
                title = "Meal plans",
                supporting = "Plan the week together on one calendar",
                leading = { TipidListIcon(icon = TipidIcons.Calendar, tone = TipidListTone.Warning) },
                density = TipidListDensity.Compact,
                showDivider = false
            )
        }

        if (draftName.isNotEmpty()) {
            TipidListGroup(title = "Your draft") {
                TipidListItem(
                    title = draftName,
                    supporting = "Not created yet",
                    leading = { TipidListAvatar(name = draftName) },
                    trailing = {
                        TextButton(onClick = onDiscard) {
                            Text(text = "Discard", color = MaterialTheme.colorScheme.error)
                        }
                    },
                    showDivider = false
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TipidPrimaryButton(
                text = if (draftName.isEmpty()) "Set up a household" else "Continue setup",
                onClick = onStart
            )
            Text(
                text = "Saved on this device. Invitations and sharing come later.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun HouseholdNameStep(
    name: String,
    onNameChange: (String) -> Unit,
    onContinue: () -> Unit
) {
    val trimmed = name.trim()

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        PantrySoftField(
            value = name,
            onValueChange = onNameChange,
            label = "Household name",
            placeholder = "e.g. Home",
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done
            )
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TipidEyebrow(text = "Suggestions")
            TipidListFilterBar(
                options = HouseholdNameSuggestions,
                selected = HouseholdNameSuggestions.firstOrNull { it == trimmed },
                onSelect = onNameChange
            )
        }

        TipidListGroup(title = "Preview") {
            TipidListItem(
                title = trimmed.ifEmpty { "Your household" },
                supporting = "1 member \u00B7 You are the owner",
                leading = { TipidListAvatar(name = trimmed.ifEmpty { "H" }) },
                trailing = { TipidListBadge(text = "Owner", tone = TipidListTone.Accent) },
                showDivider = false
            )
        }

        TipidPrimaryButton(
            text = "Create household",
            onClick = onContinue,
            enabled = trimmed.isNotEmpty()
        )
    }
}

@Composable
private fun HouseholdReview(
    name: String,
    onEdit: () -> Unit,
    onDiscard: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        HouseholdHero(
            eyebrow = "Household",
            title = name,
            subtitle = "Ready to share with the people you cook for.",
            seed = name.hashCode()
        )

        TipidListGroup(title = "Summary") {
            TipidListItem(
                title = "Name",
                value = name,
                leading = { TipidListAvatar(name = name) },
                density = TipidListDensity.Compact
            )
            TipidListItem(
                title = "Members",
                supporting = "Just you for now",
                leading = { TipidListIcon(icon = TipidIcons.Profile) },
                trailing = { TipidListBadge(text = "Owner", tone = TipidListTone.Accent) },
                density = TipidListDensity.Compact
            )
            TipidListItem(
                title = "Invitations",
                supporting = "Invite people after the household is created",
                leading = { TipidListIcon(icon = TipidIcons.Add) },
                trailing = { TipidListBadge(text = "Soon") },
                density = TipidListDensity.Compact,
                showDivider = false
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = colors.surfaceContainer
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TipidListDot(tone = TipidListTone.Warning)
                Text(
                    text = "This is a preview. Nothing is sent to the server, and you can edit or discard this draft.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TipidSecondaryButton(text = "Edit name", onClick = onEdit)
            TextButton(
                onClick = onDiscard,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Discard draft", color = colors.error)
            }
        }
    }
}

@Composable
internal fun HouseholdManageScreen(
    state: HouseholdUiState,
    model: HouseholdViewModel,
    onBack: () -> Unit
) {
    var newMember by rememberSaveable { mutableStateOf("") }
    var nameDraft by rememberSaveable(state.id) { mutableStateOf(state.name) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val renamed = nameDraft.trim()
    val options = KeyboardOptions(
        capitalization = KeyboardCapitalization.Words,
        imeAction = ImeAction.Done
    )
    TipidScreen {
        item { HouseholdTopBar(step = HouseholdSetupStep.Overview, onBack = onBack) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                HouseholdHero(
                    eyebrow = "Household",
                    title = state.name,
                    subtitle = householdMembersLabel(state.members.size) + " \u00B7 saved on this device",
                    seed = state.name.hashCode()
                )
                TipidListGroup(title = "Members") {
                    state.members.forEachIndexed { index, member ->
                        TipidListItem(
                            title = member.displayName,
                            supporting = if (member.isOwner) "Owner" else "Member",
                            leading = { TipidListAvatar(name = member.displayName) },
                            trailing = {
                                if (member.isOwner) {
                                    TipidListBadge(text = "Owner", tone = TipidListTone.Accent)
                                } else {
                                    TextButton(onClick = { model.removeMember(member.id) }) {
                                        Text(text = "Remove", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            },
                            density = TipidListDensity.Compact,
                            showDivider = index < state.members.lastIndex
                        )
                    }
                }
                PantrySoftField(
                    value = newMember,
                    onValueChange = { newMember = it.take(40) },
                    label = "Add someone you cook for",
                    placeholder = "e.g. Mama",
                    keyboardOptions = options
                )
                TipidPrimaryButton(
                    text = "Add member",
                    onClick = {
                        model.addMember(state.id, newMember)
                        newMember = ""
                    },
                    enabled = newMember.trim().isNotEmpty()
                )
                PantrySoftField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it.take(40) },
                    label = "Household name",
                    placeholder = "e.g. Home",
                    keyboardOptions = options
                )
                TipidPrimaryButton(
                    text = "Save name",
                    onClick = { model.rename(state.id, renamed) },
                    enabled = renamed.isNotEmpty() && renamed != state.name
                )
                TextButton(
                    onClick = {
                        if (confirmDelete) {
                            model.delete()
                            onBack()
                        } else {
                            confirmDelete = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (confirmDelete) "Tap again to delete this household" else "Delete household",
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Text(
                    text = "Invitations and sharing come when accounts connect.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
