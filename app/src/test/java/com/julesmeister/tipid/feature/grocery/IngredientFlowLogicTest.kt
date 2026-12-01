package com.julesmeister.tipid.feature.grocery

import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.feature.home.PantryRecipeIngredient
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IngredientFlowLogicTest {
    private val today = LocalDate.of(2026, 12, 1)
    private val adobo = PantryRecipe("r1", "Adobo", "Dinner", 2, listOf(
        PantryRecipeIngredient("soy sauce", "Soy sauce", 100.0, PantryUnit.MILLILITER),
        PantryRecipeIngredient("chicken", "Chicken", 500.0, PantryUnit.GRAM)), emptyList(), 0)
    private val pancit = PantryRecipe("r2", "Pancit", "Lunch", 2, listOf(
        PantryRecipeIngredient("soy sauce", "Soy sauce", 0.05, PantryUnit.LITER)), emptyList(), 0)
    private val meals = listOf(FlowMeal("m1", "Adobo", today, 4, "r1"), FlowMeal("m2", "Pancit", today.plusDays(1), 2, "r2"))
    private fun stock(name: String, qty: Double, unit: PantryUnit) =
        PantryItem(name, name, qty, unit, PantryCategory.entries.first(), null, false, 0L, 0L)

    @Test fun sharedIngredientMergesAndPantryIsUsedOnce() {
        val flow = IngredientFlowLogic.build(meals, listOf(adobo, pancit), listOf(stock("Soy sauce", 150.0, PantryUnit.MILLILITER)), today = today)
        val soy = flow.ingredients.first { it.name == "Soy sauce" }
        assertEquals(250.0, soy.needed, 0.001)
        assertEquals(100.0, soy.toBuy, 0.001)
        assertTrue(soy.shared)
        assertEquals(150.0, flow.linksTo(soy.key).sumOf { it.fromPantry }, 0.001)
    }

    @Test fun editsAddAndRemoveIngredients() {
        val chicken = IngredientFlowLogic.groupKey(adobo.ingredients[1])
        val edits = FlowEdits(added = mapOf("m2" to listOf(PantryRecipeIngredient("garlic", "Garlic", 3.0, PantryUnit.PIECE))),
            removed = setOf("m1|" + chicken))
        val flow = IngredientFlowLogic.build(meals, listOf(adobo, pancit), emptyList(), edits, today)
        assertTrue(flow.ingredients.none { it.name == "Chicken" })
        val garlic = flow.linksTo(flow.ingredients.first { it.name == "Garlic" }.key).single()
        assertTrue(garlic.added)
        assertEquals(3.0, garlic.amount, 0.001)
    }

    @Test fun unusedPantryStockIsOfferedWithRecipesThatUseIt() {
        val flow = IngredientFlowLogic.build(listOf(meals[1]), listOf(adobo, pancit), listOf(stock("Chicken", 300.0, PantryUnit.GRAM)), today = today)
        val spare = flow.spare.single()
        assertEquals("Chicken", spare.item.name)
        assertEquals(1, spare.recipeCount)
    }
}
