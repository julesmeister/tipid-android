package com.julesmeister.tipid.feature.grocery

import com.julesmeister.tipid.domain.model.GroceryItem
import java.time.LocalDate
import java.util.Locale

/** One price read from an AI reply, matched to a Grocery list item. */
data class AiPriceUpdate(val id: String, val name: String, val price: Double)

/** Builds the price prompt for an external AI and reads its reply back. */
object NextGroceryAiPrices {
    private val numberPattern = Regex("\\d[\\d,]*(?:\\.\\d+)?")
    private val leadingIndex = Regex("^(\\d+)[.)]?\\s")

    private fun key(value: String): String =
        value.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), " ").trim()

    fun prompt(items: List<GroceryItem>, today: LocalDate, area: String = "Metro Manila, Philippines"): String {
        val lines = items.mapIndexed { i, item ->
            (i + 1).toString() + " | " + item.name + " | " + nextGroceryAmount(item.quantity, item.unit)
        }
        return (listOf(
            "Estimate current supermarket prices in " + area + ", in Philippine pesos, as of " + today + ".",
            "Give the total price for the exact quantity on each line, not a unit price.",
            "Use typical prices at a regular supermarket such as SM, Puregold or Robinsons.",
            "",
            "Items:"
        ) + lines + listOf(
            "",
            "Reply with one line per item, in exactly this format and nothing else:",
            "number | price",
            "Example: 1 | 245.00",
            "Use plain numbers without the peso sign."
        )).joinToString("\n")
    }

    /** Reads "1 | 245", "2 | \u20B11,050.50", "Garlic | 25" or "1. Chicken - 230". Unknown lines are ignored. */
    fun parse(reply: String, items: List<GroceryItem>): List<AiPriceUpdate> {
        val byIndex = items.withIndex().associate { (i, item) -> (i + 1) to item }
        val byName = items.associateBy { key(it.name) }
        val found = linkedMapOf<String, AiPriceUpdate>()
        reply.lineSequence().map { it.trim().trim('`', '*').removePrefix("-").trim() }
            .filter { it.isNotBlank() }
            .forEach { line ->
                val cells = line.split('|').map { it.trim() }
                val item = if (cells.size >= 2) {
                    cells[0].trimEnd('.', ')').toIntOrNull()?.let { byIndex[it] }
                        ?: cells.firstNotNullOfOrNull { byName[key(it)] }
                } else {
                    leadingIndex.find(line)?.groupValues?.get(1)?.toIntOrNull()?.let { byIndex[it] }
                } ?: return@forEach
                val priceText = (if (cells.size >= 2) cells.last() else line.substringAfter(' ')).replace("\u20B1", "")
                val price = numberPattern.findAll(priceText).lastOrNull()?.value?.replace(",", "")?.toDoubleOrNull()
                    ?: return@forEach
                if (!price.isFinite() || price < 0.0 || price > 100_000.0) return@forEach
                found[item.id] = AiPriceUpdate(item.id, item.name, Math.round(price * 100.0) / 100.0)
            }
        return found.values.toList()
    }
}
