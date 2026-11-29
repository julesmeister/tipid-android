package com.julesmeister.tipid.feature.grocery

import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.MealPlan
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.feature.home.PantryRecipe
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** Combines the existing repository flows into Next Grocery suggestions. */
internal class NextGroceryLiveData(
    private val meals: Flow<List<MealPlan>>,
    private val recipes: Flow<List<PantryRecipe>>,
    private val pantry: Flow<List<PantryItem>>,
    private val groceries: Flow<List<GroceryItem>>,
    private val today: () -> LocalDate = { LocalDate.now() }
) {
    val suggestions: Flow<List<NextGrocerySuggestion>> = combine(
        meals, recipes, pantry, groceries
    ) { currentMeals, currentRecipes, currentPantry, currentGroceries ->
        NextGroceryLogic.build(
            today = today(),
            plans = currentMeals,
            recipes = currentRecipes,
            pantry = currentPantry,
            groceries = currentGroceries
        )
    }.distinctUntilChanged()
}
