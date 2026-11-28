package com.julesmeister.tipid.feature.profile
import com.julesmeister.tipid.feature.notifications.TipidReminderScheduler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.Manifest
import com.julesmeister.tipid.ui.components.TipidSwitch
import com.julesmeister.tipid.ui.components.TipidChipSize
import com.julesmeister.tipid.ui.components.TipidChip

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.ui.components.TipidDetailHeader
import com.julesmeister.tipid.ui.components.TipidInverseHeader
import com.julesmeister.tipid.ui.components.TipidListBadge
import com.julesmeister.tipid.ui.components.TipidListChevron
import com.julesmeister.tipid.ui.components.TipidListDensity
import com.julesmeister.tipid.ui.components.TipidListEmpty
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListIcon
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListSectionHeader
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.TipidScreen
import com.julesmeister.tipid.ui.components.TipidSectionTitle
import com.julesmeister.tipid.ui.components.toneColor
import com.julesmeister.tipid.ui.icons.TipidIcons
import java.util.Locale

internal data class TipidUserPreferences(
    val diets: Set<String> = emptySet(),
    val avoid: Set<String> = emptySet(),
    val weeklyBudget: Int = 2500,
    val stores: Set<String> = emptySet(),
    val notifyExpiringToday: Boolean = true,
    val notifyExpiringSoon: Boolean = true,
    val notifyMeals: Boolean = false,
    val notifyGrocery: Boolean = false,
    val leadDays: Int = 2
)

/** Device-local preferences until account sync is available. */
internal object TipidPreferencesStore {
    private const val FILE = "tipid_user_preferences"

    fun load(context: Context): TipidUserPreferences {
        val p = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        return TipidUserPreferences(
            diets = p.getStringSet("diets", emptySet()).orEmpty().toSet(),
            avoid = p.getStringSet("avoid", emptySet()).orEmpty().toSet(),
            weeklyBudget = p.getInt("weeklyBudget", 2500),
            stores = p.getStringSet("stores", emptySet()).orEmpty().toSet(),
            notifyExpiringToday = p.getBoolean("notifyExpiringToday", true),
            notifyExpiringSoon = p.getBoolean("notifyExpiringSoon", true),
            notifyMeals = p.getBoolean("notifyMeals", false),
            notifyGrocery = p.getBoolean("notifyGrocery", false),
            leadDays = p.getInt("leadDays", 2)
        )
    }

    fun save(context: Context, value: TipidUserPreferences) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putStringSet("diets", value.diets)
            .putStringSet("avoid", value.avoid)
            .putInt("weeklyBudget", value.weeklyBudget)
            .putStringSet("stores", value.stores)
            .putBoolean("notifyExpiringToday", value.notifyExpiringToday)
            .putBoolean("notifyExpiringSoon", value.notifyExpiringSoon)
            .putBoolean("notifyMeals", value.notifyMeals)
            .putBoolean("notifyGrocery", value.notifyGrocery)
            .putInt("leadDays", value.leadDays)
            .apply()
    }
}

private val DietOptions = listOf("Vegetarian", "Pescatarian", "Halal", "Low carb", "High protein", "Budget meals", "Quick meals")
private val AvoidOptions = listOf("Peanuts", "Shellfish", "Dairy", "Eggs", "Gluten", "Soy", "Pork", "Spicy")
private val StoreOptions = listOf("SM", "Puregold", "Robinsons", "Savemore", "Waltermart", "Palengke", "Sari-sari")
private val BudgetPresets = listOf(1500, 2500, 4000, 6000)

private fun Set<String>.toggle(value: String): Set<String> =
    if (value in this) this - value else this + value

private fun peso(amount: Int): String =
    "\u20B1" + String.format(Locale.US, "%,d", amount)

private fun countLabel(values: Set<String>, empty: String): String =
    when (values.size) {
        0 -> empty
        1 -> values.first()
        else -> "${values.size} picked"
    }

/** Profile entry row. Reloads each time Profile is shown. */
@Composable
internal fun PreferencesEntryCard(onOpen: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { TipidPreferencesStore.load(context) }
    val colors = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TipidSectionTitle(text = "Preferences")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                TipidListItem(
                    title = "Food, budget & reminders",
                    supporting = peso(prefs.weeklyBudget) + " weekly \u00B7 " + countLabel(prefs.diets, "Any diet"),
                    leading = { TipidListIcon(icon = TipidIcons.Pantry, tone = TipidListTone.Accent) },
                    trailing = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (prefs.avoid.isNotEmpty()) {
                                TipidListBadge(text = "${prefs.avoid.size} avoid", tone = TipidListTone.Critical)
                            }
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
internal fun PreferencesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var prefs by remember { mutableStateOf(TipidPreferencesStore.load(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    fun update(next: TipidUserPreferences) {
        prefs = next
        TipidPreferencesStore.save(context, next)
        TipidReminderScheduler.sync(context, next)
        if (TipidReminderScheduler.needsPermission(context, next)) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    TipidScreen {
        item {
            TipidDetailHeader(
                eyebrow = "Profile",
                title = "Preferences",
                supporting = "Shape meal ideas, budgets, and reminders",
                onBack = onBack
            )
        }

        item {
            TipidInverseHeader(
                label = "Weekly grocery budget",
                value = peso(prefs.weeklyBudget),
                supporting = "About " + peso(prefs.weeklyBudget / 7) + " a day",
                stats = listOf(
                    "Diet" to countLabel(prefs.diets, "Any"),
                    "Avoid" to countLabel(prefs.avoid, "None"),
                    "Stores" to countLabel(prefs.stores, "Any")
                )
            )
        }

        item {
            PreferenceChipSection(
                title = "Food style",
                subtitle = "Meal ideas lean toward these",
                options = DietOptions,
                selected = prefs.diets,
                tone = TipidListTone.Positive,
                onToggle = { update(prefs.copy(diets = prefs.diets.toggle(it))) }
            )
        }

        item {
            PreferenceChipSection(
                title = "Avoid",
                subtitle = "Allergens and foods to keep out of suggestions",
                options = AvoidOptions,
                selected = prefs.avoid,
                tone = TipidListTone.Critical,
                onToggle = { update(prefs.copy(avoid = prefs.avoid.toggle(it))) }
            )
        }

        item {
            BudgetSection(
                amount = prefs.weeklyBudget,
                onChange = { update(prefs.copy(weeklyBudget = it)) }
            )
        }

        item {
            PreferenceChipSection(
                title = "Preferred stores",
                subtitle = "Used to rank prices and plan trips",
                options = StoreOptions,
                selected = prefs.stores,
                tone = TipidListTone.Accent,
                onToggle = { update(prefs.copy(stores = prefs.stores.toggle(it))) }
            )
        }

        item {
            ReminderSection(prefs = prefs, onChange = { update(it) })
        }

        item {
            ReminderPreview(prefs = prefs)
        }

        item {
            Text(
                text = "Saved on this device. These will sync with your account in a later update.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun PreferencePill(
    label: String,
    selected: Boolean,
    tone: TipidListTone,
    onClick: () -> Unit
) {
    TipidChip(
        label = label,
        selected = selected,
        onClick = onClick,
        tone = tone,
        size = TipidChipSize.Small
    )
}
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreferenceChipSection(
    title: String,
    subtitle: String,
    options: List<String>,
    selected: Set<String>,
    tone: TipidListTone,
    onToggle: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TipidListSectionHeader(
            title = title,
            count = selected.size.takeIf { it > 0 },
            subtitle = subtitle
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant)
        ) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { option ->
                    PreferencePill(
                        label = option,
                        selected = option in selected,
                        tone = tone,
                        onClick = { onToggle(option) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetStepButton(label: String, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun BudgetSection(amount: Int, onChange: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TipidListSectionHeader(title = "Budget", subtitle = "Weekly target for groceries")
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BudgetStepButton("\u2212", "Decrease budget") { onChange((amount - 250).coerceAtLeast(0)) }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = peso(amount),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.onSurface
                        )
                        Text(
                            text = "per week",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    BudgetStepButton("+", "Increase budget") { onChange(amount + 250) }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BudgetPresets.forEach { preset ->
                        PreferencePill(
                            label = peso(preset),
                            selected = amount == preset,
                            tone = TipidListTone.Accent,
                            onClick = { onChange(preset) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReminderSection(
    prefs: TipidUserPreferences,
    onChange: (TipidUserPreferences) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TipidListGroup(
            title = "Reminders",
            subtitle = "Choose what Tipid nudges you about"
        ) {
            ReminderRow(
                title = "Expiring today",
                supporting = "Items that need to be used today",
                tone = TipidListTone.Critical,
                checked = prefs.notifyExpiringToday,
                onChecked = { onChange(prefs.copy(notifyExpiringToday = it)) }
            )
            ReminderRow(
                title = "Expiring soon",
                supporting = "Heads-up ${prefs.leadDays} day(s) before expiry",
                tone = TipidListTone.Warning,
                checked = prefs.notifyExpiringSoon,
                onChecked = { onChange(prefs.copy(notifyExpiringSoon = it)) }
            )
            ReminderRow(
                title = "Planned meals",
                supporting = "Before each meal on your Calendar",
                tone = TipidListTone.Accent,
                checked = prefs.notifyMeals,
                onChecked = { onChange(prefs.copy(notifyMeals = it)) }
            )
            ReminderRow(
                title = "Grocery list",
                supporting = "When items are still waiting to be bought",
                tone = TipidListTone.Positive,
                checked = prefs.notifyGrocery,
                onChecked = { onChange(prefs.copy(notifyGrocery = it)) },
                showDivider = false
            )
        }

        if (prefs.notifyExpiringSoon) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Warn me",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                listOf(1, 2, 3).forEach { days ->
                    PreferencePill(
                        label = if (days == 1) "1 day" else "$days days",
                        selected = prefs.leadDays == days,
                        tone = TipidListTone.Warning,
                        onClick = { onChange(prefs.copy(leadDays = days)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReminderRow(
    title: String,
    supporting: String,
    tone: TipidListTone,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
    showDivider: Boolean = true
) {
    TipidListItem(
        title = title,
        supporting = supporting,
        leading = { TipidListIcon(icon = TipidIcons.Calendar, tone = if (checked) tone else TipidListTone.Neutral) },
        trailing = { TipidSwitch(checked = checked, onCheckedChange = onChecked) },
        density = TipidListDensity.Compact,
        showDivider = showDivider,
        onClick = { onChecked(!checked) }
    )
}

@Composable
private fun ReminderPreview(prefs: TipidUserPreferences) {
    val examples = buildList {
        if (prefs.notifyExpiringToday) add(Triple("Chicken thigh expires today", "Cook it tonight or freeze it", TipidListTone.Critical))
        if (prefs.notifyExpiringSoon) add(Triple("3 items expire in ${prefs.leadDays} day(s)", "Tomatoes, milk, and spinach", TipidListTone.Warning))
        if (prefs.notifyMeals) add(Triple("Adobo is planned for dinner", "All ingredients are in your Pantry", TipidListTone.Accent))
        if (prefs.notifyGrocery) add(Triple("5 grocery items still to buy", "About " + peso(420) + " estimated", TipidListTone.Positive))
    }

    if (examples.isEmpty()) {
        TipidListEmpty(
            title = "Reminders are off",
            message = "Turn on a reminder above to preview how it will look."
        )
        return
    }

    TipidListGroup(
        title = "Preview",
        subtitle = "How your reminders will read",
        count = examples.size
    ) {
        examples.forEachIndexed { index, example ->
            TipidListItem(
                title = example.first,
                supporting = example.second,
                accent = example.third,
                leading = { TipidListIcon(icon = TipidIcons.Pantry, tone = example.third) },
                trailing = { TipidListBadge(text = "Example") },
                density = TipidListDensity.Compact,
                showDivider = index < examples.lastIndex
            )
        }
    }
}
