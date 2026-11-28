package com.julesmeister.tipid.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.julesmeister.tipid.domain.repository.RecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Single source of truth for recipe hearts: the recipe_favorites table. */
@HiltViewModel
class RecipeFavoritesViewModel @Inject constructor(
    private val repository: RecipeRepository
) : ViewModel() {
    val favoriteIds: StateFlow<Set<String>> =
        repository.observeFavoriteIds()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptySet())

    val favoriteRecipes: StateFlow<List<PantryRecipe>> =
        combine(repository.observeAll(), repository.observeFavoriteIds()) { recipes, ids ->
            recipes.filter { it.id in ids }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    fun toggle(recipeId: String) {
        viewModelScope.launch { runCatching { repository.toggleFavorite(recipeId) } }
    }
}
