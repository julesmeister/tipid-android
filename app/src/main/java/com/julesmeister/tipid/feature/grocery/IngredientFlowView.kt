package com.julesmeister.tipid.feature.grocery

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.julesmeister.tipid.data.local.purchase.PriceObservationEntity
import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.feature.home.PantryRecipeIngredient
import com.julesmeister.tipid.ui.components.TipidChip
import com.julesmeister.tipid.ui.components.TipidChipSize
import com.julesmeister.tipid.ui.components.TipidEyebrow
import com.julesmeister.tipid.ui.components.TipidFormField
import com.julesmeister.tipid.ui.components.TipidListBadge
import com.julesmeister.tipid.ui.components.TipidListEmpty
import com.julesmeister.tipid.ui.components.TipidListGroup
import com.julesmeister.tipid.ui.components.TipidListItem
import com.julesmeister.tipid.ui.components.TipidListTone
import com.julesmeister.tipid.ui.components.TipidPrimaryButton
import com.julesmeister.tipid.ui.components.TipidSheetOrPanel
import com.julesmeister.tipid.ui.components.TipidSheetTitle
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class FlowFilter(val label: String) { ALL("All"), BUY("To buy"), PANTRY("From pantry"), SHARED("Shared") }
private const val PICKED_DAY = -1L

private fun scopeFlow(flow: IngredientFlow, day: Long?, filter: FlowFilter): IngredientFlow {
    val meals = if (day == null) flow.meals else flow.meals.filter { (it.date?.toEpochDay() ?: PICKED_DAY) == day }
    val ids = meals.map { it.id }.toSet()
    val shown = flow.ingredients.filter { i -> i.mealIds.any { it in ids } }.filter { i ->
        when (filter) { FlowFilter.ALL -> true; FlowFilter.BUY -> !i.covered; FlowFilter.PANTRY -> i.inPantry > 0.0; FlowFilter.SHARED -> i.shared }
    }
    val keys = shown.map { it.key }.toSet()
    return flow.copy(meals = meals, ingredients = shown, links = flow.links.filter { it.mealId in ids && it.ingredientKey in keys })
}

private fun mealDay(meal: FlowMeal): String =
    meal.date?.format(DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.getDefault())) ?: "Picked from the gallery"

/** The week as an ingredient flow: what each meal needs, what the pantry covers, what is left to buy. */
@Composable
internal fun IngredientFlowView(plans: List<MealPlan>, picked: Map<String, Int>, recipes: List<PantryRecipe>,
    pantry: List<PantryItem>, onAddToGrocery: (NextGrocerySuggestion) -> Unit, prices: List<PriceObservationEntity> = emptyList()) {
    var edits by remember { mutableStateOf(FlowEdits()) }
    var focus by remember { mutableStateOf(FlowFocus()) }
    var filter by rememberSaveable { mutableStateOf(FlowFilter.ALL) }
    var day by rememberSaveable { mutableStateOf<Long?>(null) }
    var openMeal by remember { mutableStateOf<String?>(null) }
    var openItem by remember { mutableStateOf<String?>(null) }
    val meals = remember(plans, picked, recipes) {
        val byId = recipes.associateBy { it.id }
        plans.filter { it.recipeId != null }.sortedWith(compareBy<MealPlan>({ it.date }, { it.slot.ordinal }))
            .map { FlowMeal(it.id, it.title, it.date, it.servings, it.recipeId) } +
            picked.mapNotNull { (id, servings) -> byId[id]?.let { FlowMeal("pick:" + id, it.name, null, servings, id) } }
    }
    val full = remember(meals, recipes, pantry, edits) { IngredientFlowLogic.build(meals, recipes, pantry, edits) }
    val priced = remember(full, prices) { flowPrices(full, prices) }
    val scoped = remember(full, day, filter) { scopeFlow(full, day, filter) }
    val days = meals.mapNotNull { it.date }.distinct().sorted()
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        FlowSummary(full)
        FlowPriceTotal(full, priced)
        FlowMealCosts(full, priced) { openMeal = it }
        if (edits.count > 0) FlowEditsBar(edits.count) { edits = FlowEdits() }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TipidChip(label = "Whole week", selected = day == null, size = TipidChipSize.Medium, onClick = { day = null })
            days.forEach { d -> TipidChip(label = d.format(DateTimeFormatter.ofPattern("EEE d", Locale.getDefault())),
                selected = day == d.toEpochDay(), size = TipidChipSize.Medium, onClick = { day = d.toEpochDay() }) }
            if (picked.isNotEmpty()) TipidChip(label = "Picked", selected = day == PICKED_DAY, size = TipidChipSize.Medium, onClick = { day = PICKED_DAY })
        }
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowFilter.entries.forEach { f -> TipidChip(label = f.label, selected = filter == f, onClick = { filter = f }) }
        }
        FlowLegend()
        focus.ingredientKey?.let { k -> full.ingredient(k)?.let { FlowPriceCard(it, priced[k]) } }
        when {
            meals.isEmpty() -> TipidListEmpty(title = "No meals this week", message = "Plan meals in the Week tab, or pick some above. Their ingredients flow in here.")
            scoped.ingredients.isEmpty() -> TipidListEmpty(title = "Nothing matches", message = "Try another day or filter.")
            else -> IngredientFlowDiagram(flow = isolateFlow(scoped, focus), focus = focus, colorOrder = full.meals.map { it.id }, price = { priced[it] },
                onMeal = { focus = if (focus.mealId == it.id) FlowFocus() else FlowFocus(mealId = it.id) },
                onIngredient = { focus = if (focus.ingredientKey == it.key) FlowFocus() else FlowFocus(ingredientKey = it.key) },
                onMealDetails = { openMeal = it.id },
                onIngredientDetails = { openItem = it.key },
                onIngredientBuy = { ing -> onAddToGrocery(NextGrocerySuggestion(ing.name, ing.toBuy, ing.unit, NextGroceryPriority.MEAL_PLAN,
                    "From ingredient flow", ing.mealIds.mapNotNull { id -> full.meals.firstOrNull { it.id == id }?.title }.distinct())) },
                onClear = { focus = FlowFocus() })
        }
        if (focus.active) TipidChip(label = "Show all", size = TipidChipSize.Medium, onClick = { focus = FlowFocus() })
        if (full.spare.isNotEmpty()) FlowSpareList(full.spare)
    }
    val meal = openMeal?.let { id -> full.meals.firstOrNull { it.id == id } }
    if (meal != null) FlowMealSheet(meal, full, recipes.firstOrNull { it.id == meal.recipeId }, edits, { edits = it }) { openMeal = null }
    val item = openItem?.let { full.ingredient(it) }
    if (item != null) {
        FlowIngredientSheet(item, full, edits, { edits = it }, price = priced[item.key], onAdd = {
            onAddToGrocery(NextGrocerySuggestion(item.name, item.toBuy, item.unit, NextGroceryPriority.MEAL_PLAN, "From ingredient flow",
                item.mealIds.mapNotNull { id -> full.meals.firstOrNull { it.id == id }?.title }.distinct()))
            openItem = null
        }) { openItem = null }
    }
}

@Composable
private fun FlowStat(label: String, value: String, modifier: Modifier) {
    Column(modifier = modifier) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun FlowSummary(flow: IngredientFlow) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowStat("Meals", flow.meals.size.toString(), Modifier.weight(1f))
            FlowStat("Ingredients", flow.ingredients.size.toString(), Modifier.weight(1f))
            FlowStat("Shared", flow.ingredients.count { it.shared }.toString(), Modifier.weight(1f))
            FlowStat("Pantry", flow.ingredients.count { it.covered }.toString(), Modifier.weight(1f))
            FlowStat("To buy", flow.ingredients.count { !it.covered }.toString(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun FlowEditsBar(count: Int, onReset: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer) {
        Row(modifier = Modifier.padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text = count.toString() + (if (count == 1) " what-if change" else " what-if changes") + " \u00B7 recipes unchanged",
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onReset) { Text("Reset") }
        }
    }
}

@Composable
private fun FlowSpareList(spare: List<FlowSpare>) {
    TipidListGroup(title = "Also in your Pantry", count = spare.size) {
        val shown = spare.take(8)
        shown.forEachIndexed { i, s ->
            val use = if (s.recipeCount > 0) "used by " + s.recipeNames.joinToString(", ") else "no saved recipe uses it yet"
            TipidListItem(title = s.item.name, supporting = flowAmount(s.item.quantity, s.item.unit) + " \u00B7 " + use,
                trailing = { if (s.item.expiryDate != null) TipidListBadge(text = "Expires " + s.item.expiryDate.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())), tone = TipidListTone.Warning) },
                showDivider = i < shown.lastIndex)
        }
    }
}

@Composable
private fun FlowMealSheet(meal: FlowMeal, flow: IngredientFlow, recipe: PantryRecipe?, edits: FlowEdits, onEdits: (FlowEdits) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf(PantryUnit.GRAM) }
    val links = flow.linksFor(meal.id)
    val removed = recipe?.ingredients.orEmpty().filter { edits.isRemoved(meal.id, IngredientFlowLogic.groupKey(it)) }
    TipidSheetOrPanel(asPanel = false, onDismiss = onDismiss) {
        Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            TipidSheetTitle(eyebrow = mealDay(meal), title = meal.title, actionLabel = "Done", onAction = onDismiss)
            Text(text = "Serves " + meal.servings + " \u00B7 " + links.size + " ingredients \u00B7 " + links.count { it.fromPantry > 0.0 } + " from pantry",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TipidListGroup(title = "Ingredients", count = links.size) {
                links.forEachIndexed { i, link ->
                    val ing = flow.ingredient(link.ingredientKey)
                    val u = ing?.unit ?: PantryUnit.PIECE
                    val part = if (link.fromPantry > 0.0) " \u00B7 " + flowAmount(link.fromPantry, u) + " from pantry" else " \u00B7 to buy"
                    TipidListItem(title = ing?.name ?: link.ingredientKey, supporting = flowAmount(link.amount, u) + part + (if (link.added) " \u00B7 added" else ""),
                        trailing = { TipidChip(label = "Remove", onClick = {
                            if (link.added) onEdits(edits.copy(added = edits.added + (meal.id to edits.added[meal.id].orEmpty().filterNot { IngredientFlowLogic.groupKey(it) == link.ingredientKey })))
                            else onEdits(edits.copy(removed = edits.removed + (meal.id + "|" + link.ingredientKey))) }) },
                        showDivider = i < links.lastIndex)
                }
            }
            if (removed.isNotEmpty()) {
                TipidListGroup(title = "Left out this week", count = removed.size) {
                    removed.forEachIndexed { i, r ->
                        TipidListItem(title = r.displayName, supporting = "Not counted for shopping",
                            trailing = { TipidChip(label = "Restore", onClick = { onEdits(edits.copy(removed = edits.removed - (meal.id + "|" + IngredientFlowLogic.groupKey(r)))) }) },
                            showDivider = i < removed.lastIndex)
                    }
                }
            }
            TipidEyebrow(text = "Add an ingredient to this meal")
            TipidFormField(value = name, onValueChange = { name = it.take(40) }, label = "Ingredient", placeholder = "e.g. Garlic")
            TipidFormField(value = qty, onValueChange = { v -> qty = v.filter { "0123456789.".contains(it) }.take(8) }, label = "Quantity", placeholder = "0")
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PantryUnit.entries.forEach { x -> TipidChip(label = x.abbreviation, selected = unit == x, onClick = { unit = x }) }
            }
            TipidPrimaryButton(text = "Add to this meal", enabled = name.isNotBlank() && (qty.toDoubleOrNull() ?: 0.0) > 0.0, onClick = {
                val added = PantryRecipeIngredient(name.trim().lowercase(Locale.US), name.trim(), qty.toDouble(), unit)
                onEdits(edits.copy(added = edits.added + (meal.id to (edits.added[meal.id].orEmpty() + added))))
                name = ""; qty = "" })
            Text(text = "Changes here are a what-if for this week. Your saved recipe stays the same.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FlowIngredientSheet(item: FlowIngredient, flow: IngredientFlow, edits: FlowEdits, onEdits: (FlowEdits) -> Unit, price: FlowPrice?, onAdd: () -> Unit, onDismiss: () -> Unit) {
    val links = flow.linksTo(item.key)
    TipidSheetOrPanel(asPanel = false, onDismiss = onDismiss) {
        Column(modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            TipidSheetTitle(eyebrow = if (item.shared) "Shared by " + item.mealIds.size + " meals" else "Ingredient", title = item.name, actionLabel = "Done", onAction = onDismiss)
            Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowStat("Needed", flowAmount(item.needed, item.unit), Modifier.weight(1f))
                    FlowStat("In pantry", flowAmount(item.inPantry, item.unit), Modifier.weight(1f))
                    FlowStat(if (item.covered) "Left over" else "To buy", flowAmount(if (item.covered) item.leftover else item.toBuy, item.unit), Modifier.weight(1f))
                }
            }
            Text(text = flowStatus(item), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowPriceCard(item, price)
            TipidListGroup(title = "Used by", count = links.size) {
                links.forEachIndexed { i, link ->
                    val m = flow.meals.firstOrNull { it.id == link.mealId }
                    TipidListItem(title = m?.title ?: "Meal", overline = m?.let { mealDay(it) },
                        supporting = flowAmount(link.amount, item.unit) + (if (link.fromPantry > 0.0) " \u00B7 " + flowAmount(link.fromPantry, item.unit) + " from pantry" else ""),
                        showDivider = i < links.lastIndex)
                }
            }
            if (!item.covered) TipidPrimaryButton(text = "Add " + flowAmount(item.toBuy, item.unit) + " to Grocery", onClick = onAdd)
            TipidChip(label = "Leave out of every meal this week", size = TipidChipSize.Medium, tone = TipidListTone.Critical, onClick = {
                onEdits(edits.copy(removed = edits.removed + links.map { it.mealId + "|" + item.key })); onDismiss() })
        }
    }
}

/** Prices per flow ingredient from recorded receipts, using the same matching as the Next Grocery estimate. */
internal fun flowPrices(flow: IngredientFlow, observations: List<PriceObservationEntity>): Map<String, FlowPrice> {
    if (observations.isEmpty()) return emptyMap()
    val asks = flow.ingredients.filter { it.needed > 0.0 }.map {
        it to NextGrocerySuggestion(it.name, it.needed, it.unit, NextGroceryPriority.MEAL_PLAN, "", emptyList())
    }
    val summary = NextGroceryPricing.estimate(asks.map { it.second }, observations)
    return asks.mapNotNull { (ing, ask) ->
        val line = summary.itemPrices[NextGroceryPricing.keyOf(ask)] ?: return@mapNotNull null
        val perUnit = line.estimatedCost / ing.needed
        val stores = summary.stores.count { s -> s.lines.any { it.name == ask.name } }
        ing.key to FlowPrice(perUnit, ing.unit, perUnit * ing.toBuy, line.estimatedCost, line.store, stores)
    }.toMap()
}

@Composable
private fun FlowPriceTotal(flow: IngredientFlow, priced: Map<String, FlowPrice>) {
    val toBuy = flow.ingredients.filter { !it.covered }
    if (toBuy.isEmpty()) return
    val known = toBuy.mapNotNull { priced[it.key] }
    val text = if (known.isEmpty()) "No prices recorded for these yet. Scan receipts to see costs."
        else "To buy \u2248 " + flowPeso(known.sumOf { it.toBuyCost }) + " \u00B7 " + known.size + " of " + toBuy.size + " items priced"
    Text(text = text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Price details for one ingredient: unit price, cheapest store, week and to-buy cost. */
@Composable
internal fun FlowPriceCard(item: FlowIngredient, price: FlowPrice?) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = colors.surfaceContainer) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TipidEyebrow(text = "Price \u00B7 " + item.name)
            if (price == null) {
                Text(text = "No price recorded yet. Scan a receipt with this item to see costs.",
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            } else {
                Text(text = flowUnitPrice(price) + " at " + price.store + (if (price.stores > 1) " \u00B7 cheapest of " + price.stores + " stores" else ""),
                    style = MaterialTheme.typography.titleSmall)
                Text(text = "Whole week \u2248 " + flowPeso(price.neededCost) + " for " + flowAmount(item.needed, item.unit),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Text(text = if (item.covered) "Pantry covers it \u00B7 saves \u2248 " + flowPeso(price.neededCost)
                    else "To buy " + flowAmount(item.toBuy, item.unit) + " \u2248 " + flowPeso(price.toBuyCost),
                    style = MaterialTheme.typography.bodySmall, color = if (item.covered) colors.primary else colors.onSurface)
            }
        }
    }
}
