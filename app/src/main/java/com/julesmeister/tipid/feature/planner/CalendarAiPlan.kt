package com.julesmeister.tipid.feature.planner

import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.feature.home.DiscoverLogic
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
    val note: String?
)

internal data class CalendarAiIssue(val line: Int, val message: String)

internal data class CalendarAiParseResult(
    val meals: List<CalendarAiMeal>,
    val issues: List<CalendarAiIssue>
)

/** Builds the AI prompt from on-hand ingredients and reads the AI answer back. */
internal object CalendarAiPlan {
    const val HEADER = "TIPID MEAL PLAN v1"
    private const val MAX_TEXT = 24000
    private const val MAX_MEALS = 60
    private const val MAX_INGREDIENTS = 80
    private const val NOTE_LIMIT = 80
    private val datePattern = Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")

    fun prompt(items: List<PantryItem>, dates: List<LocalDate>, today: LocalDate, servings: Int = 2): String {
        val lines = mutableListOf<String>()
        val sampleDate = dates.firstOrNull() ?: today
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
        lines.add("- Meal names under 60 characters. Notes under 80 characters. Never use the pipe character inside a name or note.")
        lines.add("")
        lines.add("Output plain text only. No markdown and no explanations. Use exactly this format:")
        lines.add(HEADER)
        lines.add("DATE | SLOT | MEAL | SERVINGS | NOTE")
        lines.add(sampleDate.toString() + " | DINNER | Garlic fried rice with egg | " + servings + " | Uses 300 g rice and 2 eggs")
        lines.add("END")
        return lines.joinToString("\n")
    }

    fun parse(text: String, allowed: List<LocalDate>, defaultDate: LocalDate?): CalendarAiParseResult {
        if (text.length > MAX_TEXT) {
            return CalendarAiParseResult(emptyList(), listOf(CalendarAiIssue(0, "That text is too long.")))
        }
        val meals = mutableListOf<CalendarAiMeal>()
        val issues = mutableListOf<CalendarAiIssue>()
        val rows = text.removePrefix("\uFEFF").lines()
        for ((index, source) in rows.withIndex()) {
            val number = index + 1
            val line = source.trim().removePrefix("- ").removePrefix("* ").trim()
            if (line.isEmpty() || line.startsWith("\u0060")) continue
            val upper = line.uppercase(Locale.ROOT)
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
        if (meals.isEmpty() && issues.isEmpty()) {
            issues.add(CalendarAiIssue(0, "No meal lines found. Use DATE | SLOT | MEAL | SERVINGS | NOTE."))
        }
        val sorted = meals.sortedWith(compareBy<CalendarAiMeal> { it.date }.thenBy { it.slot.ordinal })
        return CalendarAiParseResult(sorted, issues)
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
