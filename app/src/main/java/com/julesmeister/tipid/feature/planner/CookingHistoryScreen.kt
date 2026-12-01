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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.RectangleShape
import com.julesmeister.tipid.ui.components.TipidWidthClass
import com.julesmeister.tipid.ui.components.tipidWidthClassFor
import com.julesmeister.tipid.ui.components.tipidScreenWidth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import java.time.Instant
import java.time.ZoneOffset

private enum class HistoryPeriod(val label: String) { ALL("Any time"), WEEK("This week"), MONTH("This month"), QUARTER("Last 3 months"), YEAR("This year") }
private enum class HistoryRating(val label: String) { ANY("Any rating"), TOP("4\u2605 and up"), RATED("Rated"), UNRATED("Not rated") }
private enum class HistoryCost(val label: String) { ANY("Any cost"), LOW("Under \u20B1100"), MID("\u20B1100\u2013300"), HIGH("Over \u20B1300"), NONE("No cost") }
private enum class HistorySort(val label: String) { NEWEST("Newest"), OLDEST("Oldest"), TOP("Top rated"), PRICEY("Priciest"), CHEAP("Cheapest"), FREQUENT("Most cooked") }

private fun inPeriod(e: CookedEntry, p: HistoryPeriod, today: LocalDate): Boolean = when (p) {
    HistoryPeriod.ALL -> true
    HistoryPeriod.WEEK -> !e.cookedOn.isBefore(CalendarLogic.weekStart(today))
    HistoryPeriod.MONTH -> YearMonth.from(e.cookedOn) == YearMonth.from(today)
    HistoryPeriod.QUARTER -> !e.cookedOn.isBefore(today.minusMonths(3))
    HistoryPeriod.YEAR -> e.cookedOn.year == today.year
}

private fun inRating(e: CookedEntry, r: HistoryRating): Boolean = when (r) {
    HistoryRating.ANY -> true
    HistoryRating.TOP -> e.stars >= 4
    HistoryRating.RATED -> e.stars > 0
    HistoryRating.UNRATED -> e.stars == 0
}

private fun inCost(e: CookedEntry, c: HistoryCost): Boolean {
    val v = e.cost
    return when (c) {
        HistoryCost.ANY -> true
        HistoryCost.LOW -> v != null && v < 100.0
        HistoryCost.MID -> v != null && v >= 100.0 && v <= 300.0
        HistoryCost.HIGH -> v != null && v > 300.0
        HistoryCost.NONE -> v == null
    }
}

private fun sortHistory(list: List<CookedEntry>, s: HistorySort, counts: Map<String, Int>): List<CookedEntry> = when (s) {
    HistorySort.NEWEST -> list.sortedByDescending { it.cookedAtEpochMillis }
    HistorySort.OLDEST -> list.sortedBy { it.cookedAtEpochMillis }
    HistorySort.TOP -> list.sortedWith(compareByDescending<CookedEntry> { it.stars }.thenByDescending { it.cookedAtEpochMillis })
    HistorySort.PRICEY -> list.sortedByDescending { it.cost ?: -1.0 }
    HistorySort.CHEAP -> list.sortedBy { it.cost ?: Double.MAX_VALUE }
    HistorySort.FREQUENT -> list.sortedWith(compareByDescending<CookedEntry> { counts[it.recipeId] ?: 0 }.thenByDescending { it.cookedAtEpochMillis })
}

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

/** Full-screen Cooking history: filters, masonry on tablet portrait, list plus detail on landscape. */
@Composable
internal fun CookingHistoryScreen(model: CookedMealsViewModel, onBack: () -> Unit) {
    Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val entries by model.entries.collectAsStateWithLifecycle()
        var query by rememberSaveable { mutableStateOf("") }
        var period by rememberSaveable { mutableStateOf(HistoryPeriod.ALL) }
        var weekMode by rememberSaveable { mutableStateOf(true) }
        var weekEpoch by rememberSaveable { mutableStateOf(CalendarLogic.weekStart(LocalDate.now()).toEpochDay()) }
        var rating by rememberSaveable { mutableStateOf(HistoryRating.ANY) }
        var cost by rememberSaveable { mutableStateOf(HistoryCost.ANY) }
        var sort by rememberSaveable { mutableStateOf(HistorySort.NEWEST) }
        var filtersOpen by rememberSaveable { mutableStateOf(false) }
        var heroExpanded by rememberSaveable { mutableStateOf(false) }
        var openId by rememberSaveable { mutableStateOf<String?>(null) }
        val wide = tipidUseSidePanel()
        val masonry = !wide && tipidWidthClassFor(tipidScreenWidth()) != TipidWidthClass.Compact
        val colors = MaterialTheme.colorScheme
        val today = remember { LocalDate.now() }
        val needle = query.trim().lowercase(Locale.getDefault())
        val counts = remember(entries) { entries.groupingBy { it.recipeId }.eachCount() }
        val visible = remember(entries, needle, period, rating, cost, sort, counts) {
            sortHistory(entries.filter { e ->
                inPeriod(e, period, today) && inRating(e, rating) && inCost(e, cost) &&
                    (needle.isEmpty() || e.recipeName.lowercase(Locale.getDefault()).contains(needle))
            }, sort, counts)
        }
        val active = listOf(period != HistoryPeriod.ALL, rating != HistoryRating.ANY, cost != HistoryCost.ANY, sort != HistorySort.NEWEST).count { it }
        val selected = entries.firstOrNull { it.id == openId } ?: if (wide) visible.firstOrNull() else null
        BackHandler(enabled = !wide && openId != null) { openId = null }
        Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = "Back", onClick = onBack),
                        contentAlignment = Alignment.Center) { Text(text = "\u2190", style = MaterialTheme.typography.titleLarge) }
                    Text(text = "Cooking history", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp))
                }
                val list: @Composable (Modifier) -> Unit = { m ->
                    Column(modifier = m.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        HistoryHero(entries = entries, today = today, expanded = heroExpanded, onToggle = { heroExpanded = !heroExpanded })
                        TipidFormField(value = query, onValueChange = { query = it.take(40) }, label = "Search", placeholder = "Meal name")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TipidChip(label = "Week", selected = weekMode, size = TipidChipSize.Medium, onClick = { weekMode = true })
                            TipidChip(label = "List", selected = !weekMode, size = TipidChipSize.Medium, onClick = { weekMode = false })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            TipidChip(label = if (active > 0) "Filters \u00B7 " + active else "Filters", selected = filtersOpen,
                                size = TipidChipSize.Medium, onClick = { filtersOpen = !filtersOpen })
                            if (active > 0) TipidChip(label = "Clear", size = TipidChipSize.Medium, onClick = {
                                period = HistoryPeriod.ALL; rating = HistoryRating.ANY; cost = HistoryCost.ANY; sort = HistorySort.NEWEST })
                            Text(text = visible.size.toString() + " of " + entries.size + " meals", style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant)
                        }
                        AnimatedVisibility(visible = filtersOpen, enter = fadeIn(tween(160)) + expandVertically(tween(220)),
                            exit = fadeOut(tween(120)) + shrinkVertically(tween(180))) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                HistoryFilterRow("When", HistoryPeriod.entries, period, { it.label }) { period = it }
                                HistoryFilterRow("Rating", HistoryRating.entries, rating, { it.label }) { rating = it }
                                HistoryFilterRow("Cost", HistoryCost.entries, cost, { it.label }) { cost = it }
                                HistoryFilterRow("Sort", HistorySort.entries, sort, { it.label }) { sort = it }
                            }
                        }
                        CookedRemovedBar(model = model)
                        if (weekMode) {
                            HistoryWeekView(
                                items = entries.filter { inRating(it, rating) && inCost(it, cost) &&
                                    (needle.isEmpty() || it.recipeName.lowercase(Locale.getDefault()).contains(needle)) },
                                weekStart = LocalDate.ofEpochDay(weekEpoch), today = today,
                                onShift = { weekEpoch = LocalDate.ofEpochDay(weekEpoch).plusWeeks(it.toLong()).toEpochDay() },
                                onToday = { weekEpoch = CalendarLogic.weekStart(today).toEpochDay() },
                                onOpen = { openId = it }, onRemove = { model.remove(it) })
                        } else if (visible.isEmpty()) {
                            TipidListEmpty(title = "No meals here", message = if (entries.isEmpty()) "Cook a planned meal from Calendar to start your history." else "Try clearing a filter.")
                        } else if (masonry) {
                            HistoryMasonry(items = visible, counts = counts, onOpen = { openId = it }, onRemove = { model.remove(it) })
                        } else {
                            val groups = if (sort == HistorySort.NEWEST || sort == HistorySort.OLDEST)
                                visible.groupBy { it.cookedOn.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())) }
                            else mapOf(sort.label to visible)
                            groups.forEach { (title, group) ->
                                TipidListGroup(title = title, count = group.size) {
                                    group.forEachIndexed { i, e ->
                                        CookedSwipeRow(id = e.id, onRemove = { model.remove(e.id) }) {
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
                    }
                }
                if (wide) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        list(Modifier.weight(1f).fillMaxHeight())
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) { if (selected != null) CookedMealDetail(entry = selected, model = model) }
                    }
                } else {
                    list(Modifier.fillMaxSize())
                }
            }
        }
        if (!wide && selected != null) {
            TipidSheetOrPanel(asPanel = false, onDismiss = { openId = null }) { CookedMealDetail(entry = selected, model = model) }
        }
    }
}

@Composable
private fun <T> HistoryFilterRow(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TipidEyebrow(text = title)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { o -> TipidChip(label = label(o), selected = o == selected, size = TipidChipSize.Medium, onClick = { onSelect(o) }) }
        }
    }
}

/** Two-column masonry of history cards for tablet portrait. */
@Composable
private fun HistoryMasonry(items: List<CookedEntry>, counts: Map<String, Int>, onOpen: (String) -> Unit, onRemove: (String) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        for (col in 0..1) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items.forEachIndexed { i, e ->
                    if (i % 2 == col) {
                        CookedSwipeRow(id = e.id, onRemove = { onRemove(e.id) }) {
                            HistoryCard(entry = e, cooks = counts[e.recipeId] ?: 1, tall = (i / 2 + col) % 2 == 0, onClick = { onOpen(e.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(entry: CookedEntry, cooks: Int, tall: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).clickable(role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.large, color = colors.surface, border = BorderStroke(1.dp, colors.outlineVariant)) {
        Column {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(if (tall) 200.dp else 140.dp).clip(RectangleShape)) {
                MealThumbnail(recipeId = entry.recipeId, seed = entry.recipeName.hashCode(), size = maxWidth,
                    modifier = Modifier.align(Alignment.Center), description = entry.recipeName)
                if (cooks > 1) Text(text = "Cooked " + cooks + "\u00D7", style = MaterialTheme.typography.labelSmall, color = Color.White,
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 8.dp, vertical = 3.dp))
            }
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = entry.cookedOn.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault())),
                    style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Text(text = entry.recipeName, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(text = historyMeta(entry), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                if (entry.stars > 0) RatingStars(stars = entry.stars) else TipidListBadge(text = "Rate", tone = TipidListTone.Warning)
            }
        }
    }
}

/** One week of cooked meals: navigator, day strip and meals grouped by day. */
@Composable
private fun HistoryWeekView(
    items: List<CookedEntry>, weekStart: LocalDate, today: LocalDate, onShift: (Int) -> Unit,
    onToday: () -> Unit, onOpen: (String) -> Unit, onRemove: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val days = remember(weekStart) { CalendarLogic.weekDays(weekStart) }
    var pickedEpoch by rememberSaveable(weekStart.toEpochDay()) { mutableStateOf<Long?>(null) }
    val inWeek = items.filter { it.cookedOn in days }
    val byDay = inWeek.groupBy { it.cookedOn }
    val shown = if (pickedEpoch == null) days else days.filter { it.toEpochDay() == pickedEpoch }
    val spent = inWeek.mapNotNull { it.cost }.sum()
    val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(colors.surfaceContainer)
                .clickable(role = Role.Button, onClickLabel = "Previous week", onClick = { onShift(-1) }),
                contentAlignment = Alignment.Center) { Text(text = "\u2039", style = MaterialTheme.typography.titleMedium) }
            Text(text = days.first().format(fmt) + " \u2013 " + days.last().format(fmt) + " " + days.last().year,
                style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (CalendarLogic.weekStart(today) != weekStart) {
                TipidChip(label = "This week", size = TipidChipSize.Medium, onClick = onToday)
            }
            Box(modifier = Modifier.size(36.dp).clip(CircleShape).background(colors.surfaceContainer)
                .clickable(role = Role.Button, onClickLabel = "Next week", onClick = { onShift(1) }),
                contentAlignment = Alignment.Center) { Text(text = "\u203A", style = MaterialTheme.typography.titleMedium) }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            days.forEach { day ->
                val count = byDay[day]?.size ?: 0
                val picked = pickedEpoch == day.toEpochDay()
                val isToday = day == today
                Surface(
                    modifier = Modifier.weight(1f).clip(MaterialTheme.shapes.medium).clickable(role = Role.Button) {
                        pickedEpoch = if (picked) null else day.toEpochDay()
                    },
                    shape = MaterialTheme.shapes.medium,
                    color = if (picked) colors.onBackground else colors.surfaceContainer,
                    border = if (isToday && !picked) BorderStroke(1.dp, colors.primary) else null
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val ink = if (picked) colors.background else colors.onSurface
                        Text(text = day.format(DateTimeFormatter.ofPattern("EEE", Locale.getDefault())),
                            style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.7f))
                        Text(text = day.dayOfMonth.toString(), style = MaterialTheme.typography.titleSmall, color = ink)
                        Text(text = if (count > 0) count.toString() + " \u2022" else " ",
                            style = MaterialTheme.typography.labelSmall, color = if (picked) ink else colors.primary)
                    }
                }
            }
        }
        Text(text = inWeek.size.toString() + (if (inWeek.size == 1) " meal" else " meals") +
            (if (spent > 0.0) " \u00B7 " + DiscoverLogic.formatPeso(spent) else "") + " this week",
            style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        if (inWeek.isEmpty()) {
            TipidListEmpty(title = "Nothing cooked this week", message = "Cook a planned meal from Calendar and it appears here.")
        }
        shown.forEach { day ->
            val meals = byDay[day].orEmpty().sortedBy { it.cookedAtEpochMillis }
            if (meals.isNotEmpty()) {
                TipidListGroup(title = day.format(DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.getDefault())), count = meals.size) {
                    meals.forEachIndexed { i, e ->
                        CookedSwipeRow(id = e.id, onRemove = { onRemove(e.id) }) {
                            TipidListItem(title = e.recipeName, supporting = historyMeta(e),
                                leading = { MealThumbnail(recipeId = e.recipeId, seed = e.recipeName.hashCode(), size = 48.dp, description = e.recipeName) },
                                trailing = { if (e.stars > 0) RatingStars(stars = e.stars) else TipidListBadge(text = "Rate", tone = TipidListTone.Warning) },
                                showDivider = i < meals.lastIndex, onClick = { onOpen(e.id) })
                        }
                    }
                }
            }
        }
    }
}

/** Latest meal photo with stats. 200dp, expands to 440dp on tap. */
@Composable
private fun HistoryHero(entries: List<CookedEntry>, today: LocalDate, expanded: Boolean, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val last = entries.firstOrNull()
    val month = YearMonth.from(today)
    val rated = entries.filter { it.stars > 0 }
    val spent = entries.mapNotNull { it.cost }.sum()
    val height by animateDpAsState(if (expanded) 440.dp else 200.dp, tween(320), label = "historyHeroHeight")
    Box(modifier = Modifier.fillMaxWidth().height(height).clip(MaterialTheme.shapes.extraLarge).background(colors.surfaceContainer)) {
        if (last != null) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize().clickable(role = Role.Button, onClickLabel = if (expanded) "Collapse photo" else "Expand photo", onClick = onToggle)) {
                MealThumbnail(recipeId = last.recipeId, seed = last.recipeName.hashCode(), size = maxWidth,
                    modifier = Modifier.align(Alignment.Center), description = last.recipeName)
            }
            Box(modifier = Modifier.matchParentSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.72f))))
            Text(text = if (expanded) "Collapse" else "Expand", style = MaterialTheme.typography.labelLarge, color = Color.White,
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                    .clickable(role = Role.Button, onClick = onToggle).padding(horizontal = 12.dp, vertical = 7.dp))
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CookedMealDetail(entry: CookedEntry, model: CookedMealsViewModel) {
    val usedFlow = remember(entry.id) { model.ingredientsUsed(entry.id) }
    val used by usedFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var rating by rememberSaveable(entry.id) { mutableStateOf(false) }
    var picking by rememberSaveable(entry.id) { mutableStateOf(false) }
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TipidChip(label = if (entry.stars > 0) "Edit rating" else "Rate this meal", size = TipidChipSize.Medium, onClick = { rating = true })
            TipidChip(label = "Change date", size = TipidChipSize.Medium, onClick = { picking = true })
            TipidChip(label = "Remove", size = TipidChipSize.Medium, tone = TipidListTone.Critical, onClick = { model.remove(entry.id) })
        }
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
    if (picking) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = entry.cookedOn.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        model.changeDate(entry, Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    picking = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text("Cancel") } }
        ) { DatePicker(state = pickerState) }
    }
    if (rating) {
        MealRatingSheet(mealName = entry.recipeName, initialStars = entry.stars, initialReview = entry.review.orEmpty(),
            onSave = { s, r -> model.rate(entry, s, r); rating = false },
            onClear = if (entry.stars > 0) { { model.clearRating(entry); rating = false } } else null,
            onDismiss = { rating = false })
    }
}
