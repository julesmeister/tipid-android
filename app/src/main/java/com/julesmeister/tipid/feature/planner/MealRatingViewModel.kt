package com.julesmeister.tipid.feature.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.data.local.cooking.MealReactionDao
import com.julesmeister.tipid.data.local.cooking.MealReactionEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A rating given right after cooking. Stored in meal_reactions as "cooked:" + id. */
data class CookedMealRating(
    val cookedMealId: String,
    val recipeName: String,
    val stars: Int,
    val review: String?,
    val updatedAtEpochMillis: Long
)

private const val COOKED_PREFIX = "cooked:"

@HiltViewModel
class MealRatingViewModel @Inject constructor(
    private val dao: MealReactionDao
) : ViewModel() {
    val ratings: StateFlow<List<CookedMealRating>> =
        dao.observeAll()
            .map { rows ->
                rows.filter { it.mealKey.startsWith(COOKED_PREFIX) && it.stars in 1..5 }
                    .map {
                        CookedMealRating(
                            it.mealKey.removePrefix(COOKED_PREFIX),
                            it.title,
                            it.stars,
                            it.review,
                            it.updatedAtEpochMillis
                        )
                    }
                    .sortedByDescending { it.updatedAtEpochMillis }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    @Suppress("UNUSED_PARAMETER")
    fun save(mealId: String, recipeId: String, recipeName: String, stars: Int, review: String) {
        if (stars !in 1..5) return
        val note = review.trim().take(500).takeIf { it.isNotEmpty() }
        viewModelScope.launch {
            dao.upsert(
                MealReactionEntity(
                    COOKED_PREFIX + mealId, recipeName, false, stars, note, System.currentTimeMillis()
                )
            )
        }
    }

    fun clear(mealId: String) {
        viewModelScope.launch {
            val current = dao.find(COOKED_PREFIX + mealId) ?: return@launch
            dao.upsert(current.copy(stars = 0, review = null, updatedAtEpochMillis = System.currentTimeMillis()))
        }
    }
}
