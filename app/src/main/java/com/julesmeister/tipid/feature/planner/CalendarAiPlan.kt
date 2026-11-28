package com.julesmeister.tipid.feature.planner

import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import com.julesmeister.tipid.feature.home.DiscoverLogic
import com.julesmeister.tipid.feature.home.PantryRecipe
import com.julesmeister.tipid.feature.home.PantryRecipeIngredient
import com.julesmeister.tipid.feature.home.PantryRecipeMatchingLogic
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

internal enum class CalendarAiScope { DAY, WEEK }

internal data class CalendarAiMeal(
    val date: LocalDate,
    val slot: CalendarMealSlot,
    val title: String,
    val servings: Int,
    val note: String?,
    val recipe: PantryRecipe? = null,
    val reused: Boolean = false
)

internal data class CalendarAiIssue(val line: Int, val message: String)

internal data class CalendarAiParseResult(
    val meals: List<CalendarAiMeal>,
    val issues: List<CalendarAiIssue>
)

private class CalendarAiRecipeDraft(val name: String, val line: Int) {
    var servings: Int? = null
    val ingredients = mutableListOf<PantryRecipeIngredient>()
    val steps = mutableListOf<String>()
}

/** Builds the AI prompt from on-hand ingredients and reads the meal plan and recipes back. */
internal object CalendarAiPlan {
    const val HEADER = "TIPID MEAL PLAN v1"
    private const val MAX_TEXT = 48000
    private const val MAX_MEALS = 60
    private const val MAX_INGREDIENTS = 80
    private const val NOTE_LIMIT = 80
    private const val STEP_LIMIT = 200
    private const val MAX_RECIPE_INGREDIENTS = 25
    private const val MAX_STEPS = 15
    private const val MAX_SAVED = 40
    private val datePattern = Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")

    fun prompt(items: List<PantryItem>, dates: List<LocalDate>, today: LocalDate, servings: Int = 2,
        saved: List<PantryRecipe> = emptyList()
    ): String {
        val lines = mutableListOf<String>()
        val sampleDate = dates.firstOrNull() ?: today
        val unitNames = PantryUnit.entries.joinToString(", ") { it.name }
        lines.add("You are a meal planner for a home cook.")
        lines.add("Plan meals using ONLY the ingredients on hand listed below, plus basic staples such as salt, pepper, cooking oil, water and sugar.")
        lines.add("Do not add other ingredients. Do not use anything that is not listed.")
        lines.add("")
        lines.add("INGREDIENTS ON HAND (not expired as of " + today + "):")
        items.take(MAX_INGREDIENTS).forEach { item ->
            lines.add(
                "- " + item.name + " | " + formatQuantity(item.quantity) + " " +
                    DiscoverLogic.formatUnit(item.unit.name) + " | " + expiryText(item, today)
            )
        }
        lines.add("")
        if (saved.isNotEmpty()) {
            lines.add("RECIPES ALREADY SAVED (id | name | servings):")
            saved.take(MAX_SAVED).forEach { recipe ->
                val label = recipe.name.replace("|", "/")
                lines.add("- " + recipe.id + " | " + label + " | " + recipe.servings)
            }
            lines.add("")
        }
        lines.add(if (dates.size == 1) "PLAN THIS DAY:" else "PLAN THESE DAYS:")
        dates.forEach { date ->
            lines.add(date.toString() + " (" + date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US) + ")")
        }
        lines.add("Slots you may use: BREAKFAST, LUNCH, SNACK, DINNER")
        lines.add("")
        lines.add("RULES:")
        lines.add("- Portion every meal. Give SERVINGS as a whole number from 1 to 12 and say in NOTE how much of each ingredient the meal uses.")
        lines.add("- Plan for " + servings + " servings per meal unless the ingredients clearly allow a different number.")
        lines.add("- Across ALL meals, never use more of an ingredient than is on hand. Subtract what earlier meals already use.")
        lines.add("- Use ingredients that expire soonest first.")
        lines.add("- Leave a slot out if nothing sensible can be made.")
        lines.add("- Meal names under 60 characters. Notes under 80 characters. Never use the pipe character inside a name, note or step.")
        lines.add("- After all meal lines, write one RECIPE block for every meal, scaled to that meal SERVINGS.")
        lines.add("- The RECIPE name must match the MEAL name exactly.")
        lines.add("- In recipes, write on-hand ingredient names exactly as they appear in the list above.")
        lines.add("- Ingredient quantity is a plain number with a decimal point. Unit is one of: " + unitNames + ".")
        lines.add("- Mark staples that are not in the list, such as salt or cooking oil, by adding | OPTIONAL at the end.")
        lines.add("- Write 3 to 8 short steps per recipe.")
        if (saved.isNotEmpty()) {
            lines.add("- Prefer a saved recipe from the list above when it fits the ingredients.")
            lines.add("- For a saved recipe, write the meal line and directly under it" +
                " one line USE RECIPE: and its id, for example USE RECIPE: chicken-adobo." +
                " Do not write a RECIPE block for that meal.")
            lines.add("- Write a RECIPE block only for a new dish clearly different from saved ones.")
        }
        lines.add("")
        lines.add("Output plain text only. No markdown and no explanations. Use exactly this format:")
        lines.add(HEADER)
        lines.add("DATE | SLOT | MEAL | SERVINGS | NOTE")
        lines.add(sampleDate.toString() + " | DINNER | Garlic fried rice with egg | " + servings + " | Uses 300 g rice and 2 eggs")
        lines.add("RECIPE: Garlic fried rice with egg")
        lines.add("SERVINGS: " + servings)
        lines.add("INGREDIENT: Rice | 300 | GRAM")
        lines.add("INGREDIENT: Eggs | 2 | PIECE")
        lines.add("INGREDIENT: Cooking oil | 15 | MILLILITER | OPTIONAL")
        lines.add("STEP: Toast sliced garlic in the oil until golden.")
        lines.add("STEP: Add the rice and toss until hot.")
        lines.add("STEP: Push the rice aside, scramble the eggs, then mix everything together.")
        lines.add("END RECIPE")
        lines.add("END")
        return lines.joinToString("\n")
    }

    fun parse(text: String, allowed: List<LocalDate>, defaultDate: LocalDate?,
        saved: List<PantryRecipe> = emptyList()
    ): CalendarAiParseResult {
        if (text.length > MAX_TEXT) {
            return CalendarAiParseResult(emptyList(), listOf(CalendarAiIssue(0, "That text is too long.")))
        }
        val meals = mutableListOf<CalendarAiMeal>()
        val issues = mutableListOf<CalendarAiIssue>()
        val drafts = mutableListOf<CalendarAiRecipeDraft>()
        var current: CalendarAiRecipeDraft? = null
        val rows = text.removePrefix("\uFEFF").lines()
        for ((index, source) in rows.withIndex()) {
            val number = index + 1
            val line = source.trim().removePrefix("- ").removePrefix("* ").trim()
            if (line.isEmpty() || line.startsWith("\u0060")) continue
            val upper = line.uppercase(Locale.ROOT)
            if (upper.startsWith("RECIPE:")) {
                current?.let { drafts.add(it) }
                current = CalendarAiRecipeDraft(line.substringAfter(":").trim(), number)
                continue
            }
            if (upper.startsWith("USE RECIPE:")) {
                current?.let { drafts.add(it) }
                current = null
                val reference = line.substringAfter(":").trim()
                val found = CalendarRecipeDuplicates.findByReference(reference, saved)
                val last = meals.lastIndex
                if (found != null && last >= 0) {
                    meals[last] = meals[last].copy(recipe = found, reused = true)
                } else {
                    issues.add(CalendarAiIssue(number, "Saved recipe not found: " + reference))
                }
                continue
            }
            val draft = current
            if (draft != null) {
                var handled = true
                when {
                    upper == "END RECIPE" || upper == "END" -> {
                        drafts.add(draft)
                        current = null
                    }
                    upper.startsWith("SERVINGS:") ->
                        draft.servings = line.substringAfter(":").trim().takeWhile { it.isDigit() }.toIntOrNull()
                    upper.startsWith("INGREDIENT:") ->
                        addIngredient(line.substringAfter(":"), number, draft, issues)
                    upper.startsWith("STEP:") -> {
                        val step = line.substringAfter(":").trim()
                        if (step.isNotEmpty() && draft.steps.size < MAX_STEPS) draft.steps.add(step.take(STEP_LIMIT))
                    }
                    else -> {
                        drafts.add(draft)
                        current = null
                        handled = false
                    }
                }
                if (handled) continue
            }
            if (upper == "END" || upper.startsWith("TIPID MEAL PLAN")) continue
            if (!line.contains("|")) continue
            val parts = line.split("|").map { it.trim() }
            if (parts[0].uppercase(Locale.ROOT) == "DATE") continue
            if (parts.size < 3) {
                issues.add(CalendarAiIssue(number, "Use DATE | SLOT | MEAL | SERVINGS | NOTE."))
                continue
            }
            val dateText = datePattern.find(parts[0])?.value
            val date = when {
                dateText != null -> runCatching { LocalDate.parse(dateText) }.getOrNull()
                parts[0].isEmpty() -> defaultDate
                else -> null
            }
            if (date == null) {
                issues.add(CalendarAiIssue(number, "Use a date such as " + (defaultDate ?: LocalDate.now()) + "."))
                continue
            }
            if (allowed.isNotEmpty() && date !in allowed) {
                issues.add(CalendarAiIssue(number, date.toString() + " is outside the selected " + (if (allowed.size == 1) "day." else "week.")))
                continue
            }
            val slot = resolveSlot(parts[1])
            if (slot == null) {
                issues.add(CalendarAiIssue(number, "Unknown slot " + parts[1] + ". Use BREAKFAST, LUNCH, SNACK or DINNER."))
                continue
            }
            val problem = CalendarLogic.validateTitle(parts[2])
            if (problem != null) {
                issues.add(CalendarAiIssue(number, problem))
                continue
            }
            val title = parts[2].trim()
            val servings = CalendarLogic.clampServings(
                parts.getOrNull(3).orEmpty().takeWhile { it.isDigit() }.toIntOrNull() ?: 2
            )
            val note = parts.drop(4).joinToString(" - ").trim().take(NOTE_LIMIT).ifEmpty { null }
            val duplicate = meals.any {
                it.date == date && it.slot == slot && it.title.equals(title, ignoreCase = true)
            }
            if (duplicate) continue
            if (meals.size >= MAX_MEALS) {
                issues.add(CalendarAiIssue(number, "Add at most " + MAX_MEALS + " meals at once."))
                break
            }
            meals.add(CalendarAiMeal(date, slot, title, servings, note))
        }
        current?.let { drafts.add(it) }
        val recipes = linkedMapOf<String, PantryRecipe>()
        for (draft in drafts) {
            val recipe = buildRecipe(draft, issues) ?: continue
            recipes[draft.name.trim().lowercase(Locale.ROOT)] = recipe
        }
        if (meals.isEmpty() && issues.isEmpty()) {
            issues.add(CalendarAiIssue(0, "No meal lines found. Use DATE | SLOT | MEAL | SERVINGS | NOTE."))
        }
        val linked = meals.map { meal ->
            if (meal.reused) {
                meal
            } else {
                val fresh = recipes[meal.title.lowercase(Locale.ROOT)]
                val same = fresh?.let { CalendarRecipeDuplicates.findSaved(it, saved) }
                if (same != null) {
                    meal.copy(recipe = same, reused = true)
                } else {
                    meal.copy(recipe = fresh)
                }
            }
        }
        val sorted = linked.sortedWith(compareBy<CalendarAiMeal> { it.date }.thenBy { it.slot.ordinal })
        return CalendarAiParseResult(sorted, issues)
    }

    private fun addIngredient(
        text: String,
        line: Int,
        draft: CalendarAiRecipeDraft,
        issues: MutableList<CalendarAiIssue>
    ) {
        val parts = text.split("|").map { it.trim() }
        val name = parts.getOrNull(0).orEmpty()
        val quantity = parts.getOrNull(1)?.replace(",", ".")?.toDoubleOrNull()
        val unit = resolveUnit(parts.getOrNull(2))
        if (name.isEmpty() || name.length > 80 || quantity == null || !quantity.isFinite() || quantity <= 0.0 || unit == null) {
            issues.add(CalendarAiIssue(line, draft.name + ": use INGREDIENT: name | quantity | unit."))
            return
        }
        if (draft.ingredients.size >= MAX_RECIPE_INGREDIENTS) return
        val optional = parts.drop(3).any { it.equals("OPTIONAL", ignoreCase = true) }
        draft.ingredients.add(
            PantryRecipeIngredient(
                productKey = PantryRecipeMatchingLogic.normalizeName(name),
                displayName = name,
                quantity = quantity,
                unit = unit,
                optional = optional
            )
        )
    }

    private fun buildRecipe(
        draft: CalendarAiRecipeDraft,
        issues: MutableList<CalendarAiIssue>
    ): PantryRecipe? {
        val name = draft.name.trim()
        if (name.isEmpty()) {
            issues.add(CalendarAiIssue(draft.line, "A recipe is missing its name, so it was skipped."))
            return null
        }
        if (draft.ingredients.isEmpty()) {
            issues.add(CalendarAiIssue(draft.line, name + ": recipe has no ingredients, so it was skipped."))
            return null
        }
        val servings = CalendarLogic.clampServings(draft.servings ?: 2)
        val fingerprint = (
            name.lowercase(Locale.ROOT) + "|" + servings + "|" +
                draft.ingredients.joinToString(";") { it.productKey + ":" + it.quantity + ":" + it.unit.name }
            ).hashCode()
        val slug = PantryRecipeMatchingLogic.normalizeName(name).replace(" ", "-").take(40)
        return PantryRecipe(
            id = "ai-" + slug + "-" + Integer.toHexString(fingerprint),
            name = name.take(60),
            category = "AI suggestion",
            servings = servings,
            artworkSeed = fingerprint and 0xFF,
            ingredients = draft.ingredients.toList(),
            steps = if (draft.steps.isEmpty()) listOf("Cook the ingredients together until done.") else draft.steps.toList()
        )
    }

    private fun resolveUnit(text: String?): PantryUnit? {
        val token = text.orEmpty().trim().uppercase(Locale.ROOT).removeSuffix(".")
        if (token.isEmpty()) return null
        val alias = when (token) {
            "G", "GR", "GRAMS" -> "GRAM"
            "KG", "KGS", "KILOGRAMS" -> "KILOGRAM"
            "ML", "MILLILITERS", "MILLILITRE", "MILLILITRES" -> "MILLILITER"
            "L", "LITERS", "LITRE", "LITRES" -> "LITER"
            "PC", "PCS", "PIECES", "EACH", "EA" -> "PIECE"
            else -> token
        }
        return PantryUnit.entries.firstOrNull { it.name == alias || it.name == alias.removeSuffix("S") }
    }

    private fun resolveSlot(text: String): CalendarMealSlot? {
        val key = text.trim().uppercase(Locale.ROOT).removeSuffix("S")
        return CalendarMealSlot.entries.firstOrNull {
            it.name == key || it.label.uppercase(Locale.ROOT) == key
        }
    }

    private fun expiryText(item: PantryItem, today: LocalDate): String {
        val expiry = item.expiryDate ?: return "no expiry date"
        val days = ChronoUnit.DAYS.between(today, expiry)
        val base = when {
            days <= 0L -> "expires today"
            days == 1L -> "expires tomorrow"
            else -> "expires in " + days + " days"
        }
        return if (item.isFrozen) base + ", frozen" else base
    }

    private fun formatQuantity(value: Double): String =
        BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
}
