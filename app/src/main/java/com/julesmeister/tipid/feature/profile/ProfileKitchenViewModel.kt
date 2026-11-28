package com.julesmeister.tipid.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.data.local.cooking.CookingDao
import com.julesmeister.tipid.data.local.cooking.CookedMealRatingDao
import com.julesmeister.tipid.data.local.cooking.MealReactionDao
import com.julesmeister.tipid.domain.repository.RecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class ProfileKitchenStats(
    val cooked: Int?,
    val rated: Int,
    val average: Double?,
    val favorites: Int
)

@HiltViewModel
class ProfileKitchenViewModel @Inject constructor(
    cookingDao: CookingDao,
    ratingDao: CookedMealRatingDao,
    reactionDao: MealReactionDao,
    recipeRepository: RecipeRepository
) : ViewModel() {
    private val cookedFlow: Flow<Int?> = cookingDao.observeCookingHistory().map { it.size }

    val stats: StateFlow<ProfileKitchenStats> =
        combine(
            cookedFlow,
            ratingDao.observeAll(),
            reactionDao.observeAll(),
            recipeRepository.observeFavoriteIds()
        ) { cooked, ratings, reactions, favoriteIds ->
            val scores = ratings.map { it.stars } +
                reactions.map { it.stars }.filter { it in 1..5 }
            val communityFavorites = reactions.count {
                it.favorite && !it.mealKey.startsWith("recipe:")
            }
            ProfileKitchenStats(
                cooked = cooked,
                rated = scores.size,
                average = if (scores.isEmpty()) null else scores.average(),
                favorites = favoriteIds.size + communityFavorites
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000L),
            ProfileKitchenStats(null, 0, null, 0)
        )
}
