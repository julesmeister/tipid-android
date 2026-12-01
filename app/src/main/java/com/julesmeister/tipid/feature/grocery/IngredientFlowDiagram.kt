package com.julesmeister.tipid.feature.grocery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.zIndex
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.planner.TipidViewState
import com.julesmeister.tipid.ui.components.TipidWidthClass
import com.julesmeister.tipid.ui.components.tipidWidthClassFor
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FlowPalette = listOf(Color(0xFFE76F51), Color(0xFF2A9D8F), Color(0xFFE9B44C), Color(0xFF5C85BD),
    Color(0xFFB56576), Color(0xFF7D9D5C), Color(0xFF9B72AA), Color(0xFFD08C60))

/** The focused node: a meal id or an ingredient key. */
data class FlowFocus(val mealId: String? = null, val ingredientKey: String? = null) {
    val active: Boolean get() = mealId != null || ingredientKey != null
}

/** Recorded price for one flow ingredient. perUnit is per one [unit]. */
data class FlowPrice(val perUnit: Double, val unit: PantryUnit, val toBuyCost: Double, val neededCost: Double, val store: String, val stores: Int)

internal fun flowPeso(value: Double): String = String.format(Locale.US, "\u20B1%,.2f", value)

internal fun flowUnitPrice(p: FlowPrice): String = when (p.unit) {
    PantryUnit.GRAM, PantryUnit.MILLILITER -> flowPeso(p.perUnit * 100.0) + " / 100 " + p.unit.abbreviation
    else -> flowPeso(p.perUnit) + " / " + p.unit.abbreviation
}

internal fun flowAmount(value: Double, unit: PantryUnit): String =
    BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + " " + unit.abbreviation

internal fun flowStatus(item: FlowIngredient): String {
    val base = when {
        item.covered && item.leftover > 0.000001 -> "Pantry \u2713 \u00B7 " + flowAmount(item.leftover, item.unit) + " left"
        item.covered -> "Pantry \u2713 \u00B7 uses it all"
        item.inPantry > 0.0 -> "Have " + flowAmount(item.inPantry, item.unit) + " \u00B7 buy " + flowAmount(item.toBuy, item.unit)
        else -> "Buy " + flowAmount(item.toBuy, item.unit)
    }
    return if (item.expiresSoon) base + " \u00B7 expiring" else base
}

/** Keeps only the focused node and what it connects to. Unconnected nodes are removed. */
internal fun isolateFlow(flow: IngredientFlow, focus: FlowFocus): IngredientFlow {
    val mealId = focus.mealId
    val key = focus.ingredientKey
    if (mealId == null && key == null) return flow
    val links = flow.links.filter { (mealId != null && it.mealId == mealId) || (key != null && it.ingredientKey == key) }
    val mealIds = links.map { it.mealId }.toSet()
    val keys = links.map { it.ingredientKey }.toSet()
    return flow.copy(meals = flow.meals.filter { it.id == mealId || it.id in mealIds },
        ingredients = flow.ingredients.filter { it.key in keys }, links = links)
}

/** Meals left, ingredients right, labelled connectors. Fixed node sizes, so lines never drift on scroll. */
@Composable
internal fun IngredientFlowDiagram(
    flow: IngredientFlow,
    focus: FlowFocus,
    onMeal: (FlowMeal) -> Unit,
    onIngredient: (FlowIngredient) -> Unit,
    modifier: Modifier = Modifier,
    colorOrder: List<String> = emptyList(),
    price: (String) -> FlowPrice? = { null },
    onMealDetails: (FlowMeal) -> Unit = {},
    onIngredientDetails: (FlowIngredient) -> Unit = {},
    onIngredientBuy: ((FlowIngredient) -> Unit)? = null,
    onClear: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val context = LocalContext.current
    var mealFraction by remember { mutableStateOf(TipidViewState.loadFlowMealFraction(context)) }
    val labelInk = colors.onSurfaceVariant
    val labelBg = colors.surface
    val order = if (colorOrder.isEmpty()) flow.meals.map { it.id } else colorOrder
    fun mealColor(id: String): Color = FlowPalette[order.indexOf(id).coerceAtLeast(0) % FlowPalette.size]
    val mealIndex = flow.meals.mapIndexed { i, m -> m.id to i }.toMap()
    val ingredients = flow.ingredients.sortedWith(compareBy<FlowIngredient>({ ing ->
        val idx = flow.links.filter { it.ingredientKey == ing.key }.mapNotNull { mealIndex[it.mealId] }
        if (idx.isEmpty()) 0.0 else idx.average()
    }, { it.name.lowercase(Locale.US) }))
    val ingIndex = ingredients.mapIndexed { i, ing -> ing.key to i }.toMap()
    val showLabels = focus.active || flow.links.size <= 14
    val pricedLabels = focus.ingredientKey != null
    BoxWithConstraints(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        val widthClass = tipidWidthClassFor(maxWidth)
        val total = when (widthClass) {
            TipidWidthClass.Compact -> maxWidth
            TipidWidthClass.Medium -> minOf(maxWidth, 820.dp)
            TipidWidthClass.Expanded -> minOf(maxWidth, 1180.dp)
        }
        val minGap = total * when (widthClass) {
            TipidWidthClass.Compact -> 0.15f
            TipidWidthClass.Medium -> 0.26f
            TipidWidthClass.Expanded -> 0.32f
        }
        val mealW = minOf(total * mealFraction, 380.dp)
        val ingW = minOf(total - mealW - minGap, 340.dp)
        val gap = total - mealW - ingW
        val totalPx = with(LocalDensity.current) { total.toPx() }
        val resize: (Float) -> Unit = { px -> mealFraction = (mealFraction + px / totalPx).coerceIn(0.32f, 0.58f) }
        val mealH = 62.dp
        val mealGap = 10.dp
        val ingH = 54.dp
        val ingGap = 8.dp
        val mealCol = if (flow.meals.isEmpty()) 0.dp else mealH * flow.meals.size + mealGap * (flow.meals.size - 1)
        val ingCol = if (ingredients.isEmpty()) 0.dp else ingH * ingredients.size + ingGap * (ingredients.size - 1)
        val height = maxOf(mealCol, ingCol)
        val mealTop = (height - mealCol) / 2f
        val ingTop = (height - ingCol) / 2f
        Box(modifier = Modifier.padding(top = if (focus.active) 52.dp else 0.dp).width(total).height(height).drawBehind {
            flow.links.forEach { link ->
                val mi = mealIndex[link.mealId]
                val ii = ingIndex[link.ingredientKey]
                if (mi != null && ii != null) {
                    val sy = (mealTop + (mealH + mealGap) * mi + mealH / 2f).toPx()
                    val ey = (ingTop + (ingH + ingGap) * ii + ingH / 2f).toPx()
                    val sx = mealW.toPx()
                    val ex = (mealW + gap).toPx()
                    val bend = (ex - sx) * 0.3f
                    val path = Path().apply { moveTo(sx, sy); cubicTo(sx + bend, sy, ex - bend, ey, ex, ey) }
                    val ink = mealColor(link.mealId)
                    val dash = if (link.added) PathEffect.dashPathEffect(floatArrayOf(12f, 9f)) else null
                    drawPath(path, ink.copy(alpha = 0.9f), style = Stroke(width = 2.5.dp.toPx(), pathEffect = dash, cap = StrokeCap.Round))
                    drawCircle(ink, 3.5.dp.toPx(), Offset(sx, sy))
                    drawCircle(ink, 3.5.dp.toPx(), Offset(ex, ey))
                    val unit = flow.ingredient(link.ingredientKey)?.unit
                    if (showLabels && unit != null) {
                        val cost = if (pricedLabels) price(link.ingredientKey)?.let { " \u00B7 " + flowPeso(link.amount * it.perUnit) } ?: "" else ""
                        val text = measurer.measure(flowAmount(link.amount, unit) + cost, TextStyle(fontSize = 10.sp, color = labelInk))
                        val pad = 4.dp.toPx()
                        val lx = sx + (ex - sx) * 0.5f
                        val ly = sy + (ey - sy) * 0.5f
                        val tl = Offset(lx - text.size.width / 2f, ly - text.size.height / 2f)
                        drawRoundRect(labelBg, Offset(tl.x - pad, tl.y - pad / 2f),
                            Size(text.size.width + pad * 2f, text.size.height + pad), CornerRadius(pad * 2f))
                        drawText(text, topLeft = tl)
                    }
                }
            }
        }) {
            flow.meals.forEachIndexed { i, meal ->
                val top = mealTop + (mealH + mealGap) * i
                FlowMealNode(meal, flow.linksFor(meal.id).size, mealColor(meal.id), focus.mealId == meal.id, { onMeal(meal) },
                    Modifier.offset(0.dp, top).width(mealW).height(mealH))
                FlowResizeHandle(onResize = resize, onDone = { TipidViewState.saveFlowMealFraction(context, mealFraction) },
                    modifier = Modifier.offset(mealW - 18.dp, top).width(18.dp).height(mealH))
            }
            ingredients.forEachIndexed { i, item ->
                val dots = flow.linksTo(item.key).map { mealColor(it.mealId) }.distinct().take(4)
                FlowIngredientNode(item, dots, price(item.key), focus.ingredientKey == item.key, { onIngredient(item) },
                    Modifier.offset(mealW + gap, ingTop + (ingH + ingGap) * i).width(ingW).height(ingH))
            }
            focus.mealId?.let { id -> mealIndex[id]?.let { i ->
                val meal = flow.meals[i]
                val top = mealTop + (mealH + mealGap) * i
                FlowNodeToolbar(Modifier.offset(4.dp, top - 46.dp).zIndex(2f)) {
                    FlowToolButton("\u24D8", "Details") { onMealDetails(meal) }
                    FlowToolButton("+", "Ingredient") { onMealDetails(meal) }
                    FlowToolButton("\u2715", "") { onClear() }
                }
            } }
            focus.ingredientKey?.let { key -> ingIndex[key]?.let { i ->
                val item = ingredients[i]
                val top = ingTop + (ingH + ingGap) * i
                val buy = onIngredientBuy
                FlowNodeToolbar(Modifier.offset(mealW + gap, top - 46.dp).zIndex(2f)) {
                    FlowToolButton("\u24D8", "Details") { onIngredientDetails(item) }
                    if (!item.covered && buy != null) FlowToolButton("+", "Grocery") { buy(item) }
                    FlowToolButton("\u2715", "") { onClear() }
                }
            } }
        }
    }
}

@Composable
private fun FlowMealNode(meal: FlowMeal, count: Int, color: Color, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val day = meal.date?.format(DateTimeFormatter.ofPattern("EEE d", Locale.getDefault())) ?: "Picked"
    Surface(modifier = modifier.clip(MaterialTheme.shapes.large).clickable(role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.large, color = colors.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant)) {
        Row(modifier = Modifier.fillMaxSize().padding(start = 8.dp, end = 18.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
            MealThumbnail(recipeId = meal.recipeId, seed = meal.title.hashCode(), size = 28.dp, description = meal.title)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = meal.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(text = day + " \u00B7 " + meal.servings + " srv \u00B7 " + count + " ing", style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun FlowIngredientNode(item: FlowIngredient, dots: List<Color>, price: FlowPrice?, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val ink = when { item.covered -> colors.primary; item.inPantry > 0.0 -> colors.tertiary; else -> colors.outline }
    Surface(modifier = modifier.clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.medium, color = colors.surface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) ink else colors.outlineVariant)) {
        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 9.dp), horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(ink))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false))
                    if (item.shared) Text(text = "\u00D7" + item.mealIds.size, style = MaterialTheme.typography.labelMedium, color = colors.primary)
                    if (price != null && !item.covered) Text(text = flowPeso(price.toBuyCost), style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurface, maxLines = 1)
                }
                Text(text = flowStatus(item), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                dots.forEach { Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(it)) }
            }
        }
    }
}

/** Key for the diagram. */
@Composable
internal fun FlowLegend() {
    val colors = MaterialTheme.colorScheme
    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(text = "Dot and line colour = meal", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        FlowLegendDot(colors.primary, "Pantry covers")
        FlowLegendDot(colors.tertiary, "Partly")
        FlowLegendDot(colors.outline, "To buy")
        Text(text = "- - Added by you", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        Text(text = "Drag the right edge of any meal to resize all", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun FlowLegendDot(color: Color, label: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The whole right edge of every meal node. Dragging any one resizes all meals; the width is saved on release. */
@Composable
private fun FlowResizeHandle(onResize: (Float) -> Unit, onDone: () -> Unit, modifier: Modifier) {
    val state = rememberDraggableState { onResize(it) }
    Box(modifier = modifier.draggable(state = state, orientation = Orientation.Horizontal, onDragStopped = { onDone() }),
        contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.width(4.dp).fillMaxHeight(0.62f).clip(CircleShape)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)))
    }
}

/** Small dark pill of actions that floats just above the selected node. */
@Composable
private fun FlowNodeToolbar(modifier: Modifier, content: @Composable RowScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier = modifier, shape = CircleShape, color = colors.inverseSurface,
        contentColor = colors.inverseOnSurface, shadowElevation = 6.dp) {
        Row(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

@Composable
private fun FlowToolButton(glyph: String, label: String, onClick: () -> Unit) {
    Row(modifier = Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 10.dp, vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(text = glyph, style = MaterialTheme.typography.labelLarge)
        if (label.isNotEmpty()) Text(text = label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}
