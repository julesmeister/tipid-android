package com.julesmeister.tipid.feature.planner

import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.feature.home.PantryRecipeMatchingLogic

/** Finds a saved recipe that is the same dish as a newly pasted one. */
internal object CalendarRecipeDuplicates {
    private val filler = setOf(
        "a", "an", "the", "and", "with", "of", "in", "style", "quick", "easy",
        "simple", "homemade", "classic", "best", "fresh", "my"
    )

    fun titleTokens(name: String): Set<String> =
        PantryRecipeMatchingLogic.normalizeName(name)
            .split(" ")
            .map { singular(it) }
            .filter { it.isNotEmpty() && it !in filler }
            .toSet()

    private fun singular(word: String): String =
        if (word.length > 3 && word.endsWith("s") && !word.endsWith("ss")) word.dropLast(1) else word

    private fun requiredKeys(recipe: PantryRecipe): Set<String> =
        recipe.ingredients
            .filter { !it.optional }
            .map {
                val raw = it.productKey.ifBlank { it.displayName }
                singular(PantryRecipeMatchingLogic.normalizeName(raw))
            }
            .toSet()

    private fun overlap(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        return a.intersect(b).size.toDouble() / a.union(b).size
    }

    /** Same id, same dish name, or a similar name with at least 80 percent shared ingredients. */
    fun findSaved(candidate: PantryRecipe, saved: List<PantryRecipe>): PantryRecipe? {
        val tokens = titleTokens(candidate.name)
        val keys = requiredKeys(candidate)
        for (recipe in saved) {
            if (recipe.id == candidate.id) return recipe
            if (tokens.isNotEmpty() && tokens == titleTokens(recipe.name)) return recipe
        }
        if (keys.size < 3) return null
        for (recipe in saved) {
            val sharedTitle = tokens.intersect(titleTokens(recipe.name)).isNotEmpty()
            if (sharedTitle && overlap(keys, requiredKeys(recipe)) >= 0.8) return recipe
        }
        return null
    }

    /** Resolves the text after USE RECIPE: by id first, then by dish name. */
    fun findByReference(reference: String, saved: List<PantryRecipe>): PantryRecipe? {
        val ref = reference.trim()
        saved.firstOrNull { it.id.equals(ref, ignoreCase = true) }?.let { return it }
        val tokens = titleTokens(ref)
        if (tokens.isEmpty()) return null
        return saved.firstOrNull { titleTokens(it.name) == tokens }
    }
}
