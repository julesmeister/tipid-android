package com.julesmeister.tipid.feature.planner

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.data.local.TipidDatabase
import com.julesmeister.tipid.data.local.cooking.MealReactionDao
import com.julesmeister.tipid.data.local.cooking.MealReactionEntity
import com.julesmeister.tipid.data.local.cooking.PantryConsumptionEntity
import com.julesmeister.tipid.ui.components.TipidListBadge
import com.julesmeister.tipid.ui.components.TipidListTone
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.julesmeister.tipid.data.local.cooking.CookedMealEntity

/** One cooked meal with its rating. */
data class CookedEntry(
    val id: String,
    val mealPlanId: String,
    val recipeId: String,
    val recipeName: String,
    val servings: Int,
    val cookedAtEpochMillis: Long,
    val cookedOn: LocalDate,
    val cost: Double?,
    val costComplete: Boolean,
    val stars: Int,
    val review: String?
)

data class RemovedCooked(val meal: CookedMealEntity, val rows: List<PantryConsumptionEntity>)

data class RecipeCookStats(val count: Int, val last: LocalDate)

private const val COOKED_KEY = "cooked:"

/** Cooking history from cooked_meals plus ratings from meal_reactions. */
@HiltViewModel
class CookedMealsViewModel @Inject constructor(
    private val database: TipidDatabase,
    private val reactions: MealReactionDao
) : ViewModel() {
    val entries: StateFlow<List<CookedEntry>> = combine(
        database.cookingDao().observeCookingHistory(),
        reactions.observeAll()
    ) { rows, rated ->
        val byKey = rated.associateBy { it.mealKey }
        val zone = ZoneId.systemDefault()
        rows.map { row ->
            val reaction = byKey[COOKED_KEY + row.id]
            CookedEntry(
                id = row.id, mealPlanId = row.mealPlanId, recipeId = row.recipeId, recipeName = row.recipeName,
                servings = row.servings, cookedAtEpochMillis = row.cookedAtEpochMillis,
                cookedOn = Instant.ofEpochMilli(row.cookedAtEpochMillis).atZone(zone).toLocalDate(),
                cost = row.actualCost, costComplete = row.costComplete,
                stars = reaction?.stars?.takeIf { it in 1..5 } ?: 0,
                review = reaction?.review
            )
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val byMealPlan: StateFlow<Map<String, CookedEntry>> = entries
        .map { list -> list.groupBy { it.mealPlanId }.mapValues { it.value.first() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyMap())

    val byRecipe: StateFlow<Map<String, RecipeCookStats>> = entries
        .map { list ->
            list.groupBy { it.recipeId }.mapValues { group ->
                RecipeCookStats(group.value.size, group.value.maxOf { it.cookedOn })
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyMap())

    fun ingredientsUsed(cookedMealId: String): Flow<List<PantryConsumptionEntity>> =
        database.cookingDao().observeConsumptionsForMeal(cookedMealId)

    private val removedState = MutableStateFlow<RemovedCooked?>(null)
    val removed: StateFlow<RemovedCooked?> = removedState.asStateFlow()

    fun remove(id: String) {
        viewModelScope.launch {
            runCatching {
                val dao = database.cookingDao()
                val meal = dao.getCookedMeal(id) ?: return@runCatching
                val rows = dao.getConsumptionsForMeal(id)
                dao.deleteCookedMeal(id)
                removedState.value = RemovedCooked(meal, rows)
            }
        }
    }

    fun undoRemove() {
        val last = removedState.value ?: return
        removedState.value = null
        viewModelScope.launch { runCatching { database.cookingDao().restoreCookedMeal(last.meal, last.rows) } }
    }

    fun dismissRemoved() {
        removedState.value = null
    }

    /** Moves the cooked date, keeping the time of day. */
    fun changeDate(entry: CookedEntry, date: LocalDate) {
        val zone = ZoneId.systemDefault()
        val at = Instant.ofEpochMilli(entry.cookedAtEpochMillis).atZone(zone).with(date).toInstant().toEpochMilli()
        viewModelScope.launch { runCatching { database.cookingDao().updateCookedAt(entry.id, at) } }
    }

    fun rate(entry: CookedEntry, stars: Int, review: String) {
        if (stars !in 1..5) return
        val note = review.trim().take(500).takeIf { it.isNotEmpty() }
        viewModelScope.launch {
            reactions.upsert(
                MealReactionEntity(COOKED_KEY + entry.id, entry.recipeName, false, stars, note, System.currentTimeMillis())
            )
        }
    }

    fun clearRating(entry: CookedEntry) {
        viewModelScope.launch {
            val current = reactions.find(COOKED_KEY + entry.id) ?: return@launch
            reactions.upsert(current.copy(stars = 0, review = null, updatedAtEpochMillis = System.currentTimeMillis()))
        }
    }
}

internal fun cookedDateLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> "today"
    today.minusDays(1) -> "yesterday"
    else -> date.format(
        DateTimeFormatter.ofPattern(if (date.year == today.year) "d MMM" else "d MMM yyyy", Locale.getDefault())
    )
}

/** Calendar card line: this planned meal was cooked, or how often its recipe was cooked before. */
@Composable
internal fun CookedStatusLine(mealId: String, recipeId: String?) {
    val model: CookedMealsViewModel = hiltViewModel()
    val byPlan by model.byMealPlan.collectAsStateWithLifecycle()
    val byRecipe by model.byRecipe.collectAsStateWithLifecycle()
    val cooked = byPlan[mealId]
    val stats = recipeId?.let { byRecipe[it] }
    if (cooked != null) {
        TipidListBadge(text = "\u2713 Cooked " + cookedDateLabel(cooked.cookedOn), tone = TipidListTone.Positive)
    } else if (stats != null) {
        Text(
            text = "Cooked " + stats.count + "\u00D7 \u00B7 last " + cookedDateLabel(stats.last),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
