package com.julesmeister.tipid.feature.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.data.local.cooking.CookedMealRatingDao
import com.julesmeister.tipid.data.local.cooking.CookedMealRatingEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class MealRatingViewModel @Inject constructor(
    private val ratingDao: CookedMealRatingDao
) : ViewModel() {
    val ratings: StateFlow<List<CookedMealRatingEntity>> =
        ratingDao.observeAll().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    fun save(
        mealId: String,
        recipeId: String,
        recipeName: String,
        stars: Int,
        review: String
    ) {
        if (stars !in 1..5) return
        val note = review.trim().take(500).takeIf { it.isNotEmpty() }
        viewModelScope.launch {
            ratingDao.upsert(
                CookedMealRatingEntity(
                    cookedMealId = mealId,
                    recipeId = recipeId,
                    recipeName = recipeName,
                    stars = stars,
                    review = note,
                    updatedAtEpochMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun clear(mealId: String) {
        viewModelScope.launch { ratingDao.delete(mealId) }
    }
}
