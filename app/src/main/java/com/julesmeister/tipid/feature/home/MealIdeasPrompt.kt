package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.domain.model.PantryItem
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/** What the user wants the external AI to suggest. */
data class MealIdeaPromptOptions(
    val usePantry: Boolean = true,
    val mealTypes: Set<String> = emptySet(),
    val cuisine: String = "",
    val budget: String = "",
    val maxMinutes: Int? = null,
    val diet: String = "",
    val count: Int = 5,
    val servings: Int = 2,
    val note: String = ""
)

val MealIdeaTypes = listOf("Breakfast", "Lunch", "Dinner", "Snack", "Dessert", "Baon")
val MealIdeaBudgets = listOf("Tipid", "Moderate", "Treat")
val MealIdeaTimes = listOf(15, 30, 45, 60)

private fun promptAmount(value: Double): String =
    BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

/** Builds a prompt for an external AI. The reply format matches MealIdeasImport. */
fun buildMealIdeasPrompt(
    options: MealIdeaPromptOptions,
    pantry: List<PantryItem>,
    existing: List<PantryRecipe>,
    today: LocalDate = LocalDate.now()
): String {
    val count = options.count.coerceIn(1, 12)
    val servings = options.servings.coerceIn(1, 12)
    val out = StringBuilder()
    out.append("You are helping a home cook in the Philippines plan affordable meals.\n")
    out.append("Suggest ").append(count).append(" new meal ideas, each for ")
    out.append(servings).append(" servings.\n\n")
    val wants = mutableListOf<String>()
    if (options.mealTypes.isNotEmpty()) wants.add("Meal types: " + options.mealTypes.joinToString(", "))
    if (options.cuisine.isNotBlank()) wants.add("Cuisine: " + options.cuisine.trim())
    if (options.budget.isNotBlank()) wants.add("Budget: " + options.budget.trim())
    options.maxMinutes?.let { wants.add("Ready in " + it + " minutes or less") }
    if (options.diet.isNotBlank()) wants.add("Diet: " + options.diet.trim())
    if (options.note.isNotBlank()) wants.add("Also: " + options.note.trim())
    if (wants.isNotEmpty()) {
        out.append("Preferences:\n")
        wants.forEach { out.append("- ").append(it).append("\n") }
        out.append("\n")
    }
    if (options.usePantry) {
        val usable = pantry.filter { it.quantity > 0.0 }
            .sortedWith(compareBy<PantryItem> { it.expiryDate ?: LocalDate.MAX }.thenBy { it.name.lowercase() })
            .take(60)
        if (usable.isEmpty()) {
            out.append("My pantry is empty, so suggest meals with common, cheap ingredients.\n\n")
        } else {
            out.append("Use what I already have as much as possible, starting with items that expire soonest.\n")
            out.append("My pantry:\n")
            usable.forEach { item ->
                out.append("- ").append(item.name).append(", ")
                out.append(promptAmount(item.quantity)).append(" ").append(item.unit.abbreviation)
                item.expiryDate?.let { date ->
                    val days = date.toEpochDay() - today.toEpochDay()
                    out.append(if (days < 0) " (expired)" else " (expires " + date + ")")
                }
                out.append("\n")
            }
            out.append("\n")
        }
    } else {
        out.append("Ignore what I have at home. Suggest anything good to cook.\n\n")
    }
    val names = existing.map { it.name.trim() }.filter { it.isNotEmpty() }.distinct().take(80)
    if (names.isNotEmpty()) {
        out.append("I already have these meal ideas, so do not repeat them:\n")
        names.forEach { out.append("- ").append(it).append("\n") }
        out.append("\n")
    }
    out.append("Reply with JSON only, no other text, in exactly this shape:\n")
    out.append("{\"ideas\": [{\"name\": \"Chicken Adobo\", \"category\": \"Dinner\", ")
    out.append("\"servings\": ").append(servings).append(", \"minutes\": 45, ")
    out.append("\"ingredients\": [{\"name\": \"Chicken\", \"quantity\": 500, \"unit\": \"g\", ")
    out.append("\"optional\": false}], \"steps\": [\"Marinate the chicken.\", \"Simmer until tender.\"]}]}\n\n")
    out.append("Rules:\n")
    out.append("- unit must be one of: g, kg, ml, l, pc, pack, can, bottle\n")
    out.append("- quantity is a number for the whole recipe\n")
    out.append("- category is one of: " + MealIdeaTypes.joinToString(", ") + "\n")
    out.append("- steps are short sentences without numbering\n")
    return out.toString().trimEnd()
}
