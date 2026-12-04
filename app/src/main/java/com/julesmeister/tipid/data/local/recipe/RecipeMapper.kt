package com.julesmeister.tipid.data.local.recipe

import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.feature.home.PantryRecipeIngredient

internal data class RecipeRows(
    val recipe: RecipeEntity,
    val ingredients: List<RecipeIngredientEntity>,
    val steps: List<RecipeStepEntity>
)

internal fun RecipeWithDetails.toDomain(): PantryRecipe =
    PantryRecipe(
        id = recipe.id,
        name = recipe.name,
        category = recipe.category,
        servings = recipe.servings,
        ingredients = ingredients
            .sortedBy { it.position }
            .mapNotNull { row ->
                val unit = runCatching { PantryUnit.valueOf(row.unit) }.getOrNull()
                    ?: return@mapNotNull null
                PantryRecipeIngredient(
                    productKey = row.productKey,
                    displayName = row.displayName,
                    quantity = row.quantity,
                    unit = unit,
                    optional = row.optional
                )
            },
        steps = steps.sortedBy { it.position }.map { it.text },
            stepSeconds = steps.filter { it.durationSeconds != null }.associate { it.position to (it.durationSeconds ?: 0) }.filterValues { it > 0 },
        artworkSeed = recipe.artworkSeed
    )

internal fun PantryRecipe.toRows(
    source: String,
    createdAtEpochMillis: Long,
    updatedAtEpochMillis: Long
): RecipeRows {
    val recipeId = this.id
    return RecipeRows(
        recipe = RecipeEntity(
            id = recipeId,
            name = name.trim(),
            category = category,
            servings = servings,
            artworkSeed = artworkSeed,
            source = source,
            createdAtEpochMillis = createdAtEpochMillis,
            updatedAtEpochMillis = updatedAtEpochMillis
        ),
        ingredients = ingredients.mapIndexed { index, ingredient ->
            RecipeIngredientEntity(
                id = recipeId + "#" + index,
                recipeId = recipeId,
                position = index,
                productKey = ingredient.productKey,
                displayName = ingredient.displayName,
                quantity = ingredient.quantity,
                unit = ingredient.unit.name,
                optional = ingredient.optional
            )
        },
        steps = steps.mapIndexed { index, step ->
            RecipeStepEntity(recipeId = recipeId, position = index, text = step, durationSeconds = stepSeconds[index])
        }
    )
}
