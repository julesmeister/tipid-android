package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.domain.model.PantryUnit
import java.util.Locale

data class MealIdeaDraftIngredient(val name: String, val quantity: Double, val unit: PantryUnit, val optional: Boolean)

data class MealIdeaDraft(
    val name: String,
    val category: String,
    val servings: Int,
    val minutes: Int?,
    val ingredients: List<MealIdeaDraftIngredient>,
    val steps: List<String>,
    val duplicate: Boolean = false
)

data class MealIdeaImportResult(val ideas: List<MealIdeaDraft>, val error: String?)

/** Reads an external AI reply into meal idea drafts. Nothing is saved here. */
object MealIdeasImport {
    fun parse(raw: String, existingNames: Collection<String> = emptyList()): MealIdeaImportResult {
        if (raw.contains("Reply with JSON only")) {
            return MealIdeaImportResult(emptyList(), "That is the prompt, not the AI reply. " +
                "Paste it into your AI, copy its answer, then paste that here.")
        }
        val cleaned = clean(raw)
        if (cleaned.isEmpty()) return MealIdeaImportResult(emptyList(), "No meal ideas found. Ask the AI to reply with JSON only.")
        val root = runCatching { JsonText(cleaned).read() }.getOrNull()
            ?: return MealIdeaImportResult(emptyList(), "Could not read that reply. Ask the AI to reply with JSON only.")
        val items: List<Any?> = when (root) {
            is Map<*, *> -> ((root["ideas"] ?: root["recipes"] ?: root["meals"]) as? List<Any?>) ?: listOf(root)
            is List<*> -> root.toList()
            else -> emptyList()
        }
        val known = existingNames.map { key(it) }.toSet()
        val seen = mutableSetOf<String>()
        val ideas = items.mapNotNull { toDraft(it) }
            .filter { seen.add(key(it.name)) }
            .map { it.copy(duplicate = key(it.name) in known) }
        if (ideas.isEmpty()) return MealIdeaImportResult(emptyList(), "No meal ideas found in that reply.")
        return MealIdeaImportResult(ideas, null)
    }

    fun key(name: String): String = name.trim().lowercase(Locale.US).replace(Regex("\\s+"), " ")

    private fun clean(raw: String): String {
        val text = raw.replace("\u201C", "\"").replace("\u201D", "\"")
            .replace("\u2018", "'").replace("\u2019", "'")
            .replace("```json", "").replace("```", "").trim()
        val start = text.indexOfFirst { it == '{' || it == '[' }
        val end = text.indexOfLast { it == '}' || it == ']' }
        if (start < 0 || end <= start) return ""
        return text.substring(start, end + 1).replace(Regex(",\\s*([}\\]])"), "$1")
    }

    private fun text(value: Any?): String = when (value) {
        null -> ""
        is String -> value.trim()
        else -> value.toString().trim()
    }

    private fun number(value: Any?): Double? = when (value) {
        is Double -> value
        is String -> value.trim().toDoubleOrNull()
        else -> null
    }

    private fun cleanStep(step: String): String =
        step.replace(Regex("^\\s*(step\\s*)?\\d+\\s*[.):\\-]?\\s*", RegexOption.IGNORE_CASE), "").trim()

    private fun toDraft(item: Any?): MealIdeaDraft? {
        val map = item as? Map<*, *> ?: return null
        val name = text(map["name"] ?: map["title"]).take(80)
        if (name.isBlank()) return null
        val raw = text(map["category"] ?: map["type"]).ifBlank { "Dinner" }
        val category = MealIdeaTypes.firstOrNull { it.equals(raw, ignoreCase = true) } ?: raw.take(24)
        val servings = (number(map["servings"])?.toInt() ?: 2).coerceIn(1, 12)
        val minutes = number(map["minutes"] ?: map["time"])?.toInt()?.takeIf { it > 0 }
        val ingredients = ((map["ingredients"] as? List<*>) ?: emptyList<Any?>()).mapNotNull { ingredient(it) }
        val steps = ((map["steps"] ?: map["method"]) as? List<*> ?: emptyList<Any?>())
            .map { cleanStep(text(it)) }.filter { it.isNotBlank() }
        return MealIdeaDraft(name, category, servings, minutes, ingredients, steps)
    }

    private fun ingredient(item: Any?): MealIdeaDraftIngredient? {
        if (item is String) {
            val plain = item.trim()
            return if (plain.isBlank()) null else MealIdeaDraftIngredient(plain.take(60), 1.0, PantryUnit.PIECE, false)
        }
        val map = item as? Map<*, *> ?: return null
        val name = text(map["name"]).take(60)
        if (name.isBlank()) return null
        val amount = number(map["quantity"] ?: map["amount"]) ?: 1.0
        val (unit, factor) = unit(text(map["unit"]))
        val quantity = (amount * factor).takeIf { it.isFinite() && it > 0.0 } ?: 1.0
        return MealIdeaDraftIngredient(name, quantity, unit, map["optional"] == true)
    }

    fun unit(raw: String): Pair<PantryUnit, Double> = when (raw.trim().lowercase(Locale.US).removeSuffix(".")) {
        "g", "gram", "grams" -> PantryUnit.GRAM to 1.0
        "kg", "kgs", "kilogram", "kilograms" -> PantryUnit.KILOGRAM to 1.0
        "ml", "milliliter", "milliliters", "millilitre" -> PantryUnit.MILLILITER to 1.0
        "l", "liter", "liters", "litre" -> PantryUnit.LITER to 1.0
        "tbsp", "tablespoon", "tablespoons" -> PantryUnit.MILLILITER to 15.0
        "tsp", "teaspoon", "teaspoons" -> PantryUnit.MILLILITER to 5.0
        "cup", "cups" -> PantryUnit.MILLILITER to 240.0
        "pack", "packs" -> PantryUnit.PACK to 1.0
        "can", "cans" -> PantryUnit.CAN to 1.0
        "bottle", "bottles" -> PantryUnit.BOTTLE to 1.0
        else -> PantryUnit.PIECE to 1.0
    }
}

/** Small lenient JSON reader, so parsing works in plain JVM unit tests. */
private class JsonText(private val s: String) {
    private var i = 0
    fun read(): Any? = value()
    private fun skip() { while (i < s.length && s[i].isWhitespace()) i++ }
    private fun value(): Any? {
        skip()
        if (i >= s.length) throw IllegalStateException("end")
        return when (s[i]) {
            '{' -> obj()
            '[' -> arr()
            '"' -> str()
            't' -> { i += 4; true }
            'f' -> { i += 5; false }
            'n' -> { i += 4; null }
            else -> num()
        }
    }
    private fun obj(): Map<String, Any?> {
        val out = LinkedHashMap<String, Any?>()
        i++
        skip()
        if (i < s.length && s[i] == '}') { i++; return out }
        while (true) {
            skip()
            val name = str().lowercase(Locale.US)
            skip()
            if (s[i] != ':') throw IllegalStateException("colon")
            i++
            out[name] = value()
            skip()
            when (s[i]) {
                ',' -> i++
                '}' -> { i++; return out }
                else -> throw IllegalStateException("object")
            }
        }
    }
    private fun arr(): List<Any?> {
        val out = ArrayList<Any?>()
        i++
        skip()
        if (i < s.length && s[i] == ']') { i++; return out }
        while (true) {
            out.add(value())
            skip()
            when (s[i]) {
                ',' -> i++
                ']' -> { i++; return out }
                else -> throw IllegalStateException("array")
            }
        }
    }
    private fun str(): String {
        if (s[i] != '"') throw IllegalStateException("string")
        i++
        val b = StringBuilder()
        while (i < s.length && s[i] != '"') {
            if (s[i] == '\\' && i + 1 < s.length) {
                i++
                when (s[i]) {
                    'n' -> b.append('\n')
                    't' -> b.append(' ')
                    'u' -> { b.append(s.substring(i + 1, i + 5).toInt(16).toChar()); i += 4 }
                    else -> b.append(s[i])
                }
            } else {
                b.append(s[i])
            }
            i++
        }
        i++
        return b.toString()
    }
    private fun num(): Double {
        val start = i
        while (i < s.length && (s[i].isDigit() || s[i] in "+-.eE")) i++
        if (start == i) throw IllegalStateException("value")
        return s.substring(start, i).toDouble()
    }
}
