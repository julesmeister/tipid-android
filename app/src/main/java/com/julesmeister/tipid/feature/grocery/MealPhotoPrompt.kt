package com.julesmeister.tipid.feature.grocery

import com.julesmeister.tipid.feature.home.PantryRecipe

/** An image-generation prompt for one meal, built from its recipe. */
internal fun buildMealPhotoPrompt(recipe: PantryRecipe): String {
    val shown = recipe.ingredients.take(20)
    val main = shown.filter { !it.optional }.take(6).joinToString(", ") { it.displayName.lowercase() }
    val parts = mutableListOf<String>()
    parts.add(
        "Photorealistic food photograph of " + recipe.name + ", a " +
            recipe.category.lowercase() + " dish that serves " + recipe.servings + "."
    )
    if (main.isNotBlank()) {
        parts.add("Show the finished, plated dish. Make these ingredients clearly visible: " + main + ".")
    }
    if (shown.isNotEmpty()) {
        val lines = shown.joinToString("\n") { item ->
            val amount = if (item.quantity > 0.0) nextGroceryAmount(item.quantity, item.unit) + " " else ""
            val tag = if (item.optional) " (optional garnish)" else ""
            "- " + amount + item.displayName + tag
        }
        parts.add("Full recipe, so the dish looks accurate:\n" + lines)
    }
    parts.add(
        "Style: shot at a 3/4 angle in soft natural window light, shallow depth of field, " +
            "served on a simple ceramic plate, warm and appetizing, square 1:1 framing. " +
            "No text, no watermark, no people, no hands."
    )
    return parts.joinToString("\n\n")
}
