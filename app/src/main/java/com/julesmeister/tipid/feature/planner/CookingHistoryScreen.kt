package com.julesmeister.tipid.feature.planner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.julesmeister.tipid.data.local.cooking.PantryConsumptionEntity
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.grocery.MealThumbnail
import com.julesmeister.tipid.feature.home.DiscoverLogic
import com.julesmeister.tipid.ui.components.TipidChip
import com.julesmeister.tipid.ui.components.TipidChipSize
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidFormField
import com.julesmeister.tipid.ui.components.TipidListBadge
import com.julesmeister.tipid.ui.components.TipidListEmpty
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.TipidSheetOrPanel
import com.julesmeister.tipid.ui.components.TipidSheetTitle
import com.julesmeister.tipid.ui.components.tipidUseSidePanel
import com.julesmeister.tipid.ui.icons.TipidIcons
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class HistoryFilter(val label: String) { ALL("All"), MONTH("This month"), RATED("Rated"), UNRATED("Not rated") }

private fun historyMeta(e: CookedEntry): String = listOfNotNull("Serves " + e.servings,
    e.cost?.let { DiscoverLogic.formatPeso(it) + (if (e.costComplete) "" else "+") }).joinToString(" \u00B7 ")

private fun usedAmount(row: PantryConsumptionEntity): String {
    val unit = runCatching { PantryUnit.valueOf(row.unit).abbreviation }.getOrDefault(row.unit.lowercase(Locale.US))
    return BigDecimal.valueOf(row.quantity).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + " " + unit
}

/** Cook today tile that opens the Cooking history screen. Hidden until a meal is cooked. */
@Composable
internal fun CookingHistoryEntry() {
    val model: CookedMealsViewModel = hiltViewModel()
    val entries by model.entries.collectAsStateWithLifecycle()
    var open by rememberSaveable { mutableStateOf(false) }
    if (entries.isNotEmpty()) {
        val last = entries.first()
        val colors = MaterialTheme.colorScheme
        Surface(modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).clickable(role = Role.Button) { open = true },
            shape = MaterialTheme.shapes.large, color = colors.surfaceContainer) {
            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                MealThumbnail(recipeId = last.recipeId, seed = last.recipeName.hashCode(), size = 44.dp, description = last.recipeName)
                Column(modifier = Modifier.weight(1f)) {
                    TipidEyebrow(text = "Cooking history")
                    Text(text = entries.size.toString() + (if (entries.size == 1) " meal cooked" else " meals cooked"),
                        style = MaterialTheme.typography.titleSmall)
                    Text(text = "Last: " + last.recipeName + ", " + cookedDateLabel(last.cookedOn),
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                }
                Icon(imageVector = TipidIcons.ChevronRight, contentDescription = null, tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp))
            }
        }
    }
    if (open) CookingHistoryScreen(model = model, onBack = { open = false })
}

/** Full-screen Cooking history. Two panes on landscape tablets. */
@Composable
internal fun CookingHistoryScreen(model: CookedMealsViewModel, onBack: () -> Unit) {
    Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val entries by model.entries.collectAsStateWithLifecycle()
        var query by rememberSaveable { mutableStateOf("") }
        var filter by rememberSaveable { mutableStateOf(HistoryFilter.ALL) }
        var openId by rememberSaveable { mutableStateOf<String?>(null) }
        val wide = tipidUseSidePanel()
        val colors = MaterialTheme.colorScheme
        val month = remember { YearMonth.from(LocalDate.now()) }
        val needle = query.trim().lowercase(Locale.getDefault())
        val visible = remember(entries, filter, needle) {
            entries.filter { e ->
                val ok = when (filter) {
                    HistoryFilter.ALL -> true
                    HistoryFilter.MONTH -> YearMonth.from(e.cookedOn) == month
                    HistoryFilter.RATED -> e.stars > 0
                    HistoryFilter.UNRATED -> e.stars == 0
                }
                ok && (needle.isEmpty() || e.recipeName.lowercase(Locale.getDefault()).contains(needle))
            }
        }
        val selected = entries.firstOrNull { it.id == openId } ?: if (wide) visible.firstOrNull() else null
        BackHandler(enabled = !wide && openId != null) { openId = null }
        Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = "Back", onClick = onBack),
                        contentAlignment = Alignment.Center) { Text(text = "\u2190", style = MaterialTheme.typography.titleLarge) }
                    Text(text = "Cooking history", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp))
                }
                val list: @Composable (Modifier) -> Unit = { m ->
                    Column(modifier = m.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        HistoryHero(entries = entries, month = month)
                        TipidFormField(value = query, onValueChange = { query = it.take(40) }, label = "Search", placeholder = "Meal name")
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HistoryFilter.entries.forEach { f ->
                                TipidChip(label = f.label, selected = filter == f, size = TipidChipSize.Medium, onClick = { filter = f })
                            }
                        }
                        if (visible.isEmpty()) TipidListEmpty(title = "No meals here", message = "Cook a planned meal from Calendar to start your history.")
                        visible.groupBy { YearMonth.from(it.cookedOn) }.forEach { (ym, group) ->
                            TipidListGroup(title = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())), count = group.size) {
                                group.forEachIndexed { i, e ->
                                    TipidListItem(title = e.recipeName,
                                        overline = e.cookedOn.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())),
                                        supporting = historyMeta(e),
                                        leading = { MealThumbnail(recipeId = e.recipeId, seed = e.recipeName.hashCode(), size = 48.dp, description = e.recipeName) },
                                        trailing = { if (e.stars > 0) RatingStars(stars = e.stars) else TipidListBadge(text = "Rate", tone = TipidListTone.Warning) },
                                        selected = wide && selected?.id == e.id,
                                        showDivider = i < group.lastIndex, onClick = { openId = e.id })
                                }
                            }
                        }
                    }
                }
                if (wide) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        list(Modifier.weight(1f).fillMaxHeight())
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            if (selected != null) CookedMealDetail(entry = selected, model = model)
                        }
                    }
                } else {
                    list(Modifier.fillMaxSize())
                }
            }
        }
        if (!wide && selected != null) {
            TipidSheetOrPanel(asPanel = false, onDismiss = { openId = null }) {
                CookedMealDetail(entry = selected, model = model)
            }
        }
    }
}

@Composable
private fun HistoryHero(entries: List<CookedEntry>, month: YearMonth) {
    val colors = MaterialTheme.colorScheme
    val last = entries.firstOrNull()
    val rated = entries.filter { it.stars > 0 }
    val spent = entries.mapNotNull { it.cost }.sum()
    Box(modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge).background(colors.surfaceContainer)) {
        if (last != null) {
            MealThumbnail(recipeId = last.recipeId, seed = last.recipeName.hashCode(), size = 900.dp,
                modifier = Modifier.fillMaxWidth().padding(0.dp), description = last.recipeName)
            Box(modifier = Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.7f))))
        }
        Column(modifier = Modifier.align(Alignment.BottomStart).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val ink = if (last != null) Color.White else colors.onSurface
            Text(text = entries.size.toString() + " meals cooked", style = MaterialTheme.typography.headlineSmall, color = ink)
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                HeroStat("This month", entries.count { YearMonth.from(it.cookedOn) == month }.toString(), ink)
                HeroStat("Spent", if (spent > 0.0) DiscoverLogic.formatPeso(spent) else "\u2013", ink)
                HeroStat("Avg rating", if (rated.isEmpty()) "\u2013" else String.format(Locale.US, "%.1f \u2605", rated.map { it.stars }.average()), ink)
            }
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String, ink: Color) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.75f))
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = ink)
    }
}

@Composable
private fun CookedMealDetail(entry: CookedEntry, model: CookedMealsViewModel) {
    val usedFlow = remember(entry.id) { model.ingredientsUsed(entry.id) }
    val used by usedFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var rating by rememberSaveable(entry.id) { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TipidSheetTitle(eyebrow = "Cooked " + entry.cookedOn.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault())),
            title = entry.recipeName)
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            MealThumbnail(recipeId = entry.recipeId, seed = entry.recipeName.hashCode(), size = 88.dp, description = entry.recipeName)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = historyMeta(entry), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                if (entry.stars > 0) RatingStars(stars = entry.stars)
                entry.review?.let { Text(text = "\u201C" + it + "\u201D", style = MaterialTheme.typography.bodySmall) }
            }
        }
        TipidChip(label = if (entry.stars > 0) "Edit rating" else "Rate this meal", size = TipidChipSize.Medium, onClick = { rating = true })
        TipidListGroup(title = "Ingredients used", count = used.size) {
            if (used.isEmpty()) Text(text = "No pantry items were recorded.", style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant, modifier = Modifier.padding(16.dp))
            used.forEachIndexed { i, row ->
                TipidListItem(title = row.ingredientName, supporting = usedAmount(row),
                    trailing = { row.cost?.let { Text(text = DiscoverLogic.formatPeso(it), style = MaterialTheme.typography.labelLarge) } },
                    showDivider = i < used.lastIndex)
            }
        }
    }
    if (rating) {
        MealRatingSheet(mealName = entry.recipeName, initialStars = entry.stars, initialReview = entry.review.orEmpty(),
            onSave = { s, r -> model.rate(entry, s, r); rating = false },
            onClear = if (entry.stars > 0) { { model.clearRating(entry); rating = false } } else null,
            onDismiss = { rating = false })
    }
}
