package com.julesmeister.tipid.feature.grocery

import com.julesmeister.tipid.data.local.purchase.PriceObservationEntity
import com.julesmeister.tipid.domain.model.PantryUnit
import java.util.Locale

data class NextGroceryPriceLine(
    val name: String,
    val store: String,
    val estimatedCost: Double,
    val observedAtEpochDay: Long
)

data class NextGroceryStoreEstimate(
    val store: String,
    val total: Double,
    val pricedItems: Int,
    val totalItems: Int,
    val lines: List<NextGroceryPriceLine>
) {
    val complete: Boolean get() = pricedItems == totalItems
}

data class NextGroceryPriceSummary(
    val lowestRecordedTotal: Double,
    val pricedItems: Int,
    val totalItems: Int,
    val stores: List<NextGroceryStoreEstimate>,
    val missingPriceNames: List<String>,
    val itemPrices: Map<String, NextGroceryPriceLine> = emptyMap()
) {
    val complete: Boolean get() = pricedItems == totalItems
}

private class PriceCandidate(
    val observation: PriceObservationEntity,
    val score: Int,
    val line: NextGroceryPriceLine
)

object NextGroceryPricing {
    private fun words(name: String): List<String> = name.trim()
        .lowercase(Locale.US)
        .replace(Regex("[^a-z0-9]+"), " ")
        .split(" ")
        .filter { it.isNotEmpty() }
        .map { if (it.length > 3 && it.endsWith("s")) it.dropLast(1) else it }

    fun keyOf(item: NextGrocerySuggestion): String =
        words(item.name).joinToString(" ") + "|" + family(item.unit)

    /** 2 for the same words, 1 when one name is fully inside the other, else 0. */
    private fun nameMatch(first: String, second: String): Int {
        val a = words(first)
        val b = words(second)
        if (a.isEmpty() || b.isEmpty()) return 0
        if (a == b) return 2
        val shorter = if (a.size <= b.size) a else b
        val longer = if (a.size <= b.size) b else a
        return if (longer.containsAll(shorter)) 1 else 0
    }

    private fun family(unit: PantryUnit): String = when (unit) {
        PantryUnit.GRAM, PantryUnit.KILOGRAM -> "mass"
        PantryUnit.MILLILITER, PantryUnit.LITER -> "volume"
        else -> unit.name
    }

    private fun parseUnit(value: String): PantryUnit? = when (value.trim().uppercase(Locale.US)) {
        "G", "GRAM", "GRAMS" -> PantryUnit.GRAM
        "KG", "KGS", "KILOGRAM", "KILOGRAMS" -> PantryUnit.KILOGRAM
        "ML", "MILLILITER", "MILLILITERS", "MILLILITRE" -> PantryUnit.MILLILITER
        "L", "LITER", "LITERS", "LITRE" -> PantryUnit.LITER
        "PC", "PCS", "PIECE", "PIECES", "EACH" -> PantryUnit.PIECE
        "PACK", "PACKS" -> PantryUnit.PACK
        "CAN", "CANS" -> PantryUnit.CAN
        "BOTTLE", "BOTTLES" -> PantryUnit.BOTTLE
        else -> null
    }

    private fun base(quantity: Double, unit: PantryUnit): Double =
        if (unit == PantryUnit.KILOGRAM || unit == PantryUnit.LITER) quantity * 1000.0 else quantity

    fun estimate(
        suggestions: List<NextGrocerySuggestion>,
        observations: List<PriceObservationEntity>
    ): NextGroceryPriceSummary {
        val needed = suggestions.filter {
            it.priority != NextGroceryPriority.SKIP && it.quantity > 0.0 && it.quantity.isFinite()
        }
        val valid = observations.filter {
            it.currency.equals("PHP", ignoreCase = true) && it.storeName.isNotBlank() &&
                it.unitPrice.isFinite() && it.unitPrice >= 0.0 && parseUnit(it.unit) != null
        }
        val choices = needed.map { item ->
            val candidates = valid.mapNotNull { observation ->
                val recorded = parseUnit(observation.unit) ?: return@mapNotNull null
                if (family(recorded) != family(item.unit)) return@mapNotNull null
                val score = maxOf(
                    nameMatch(observation.normalizedName, item.name),
                    nameMatch(observation.displayName, item.name)
                )
                if (score == 0) return@mapNotNull null
                val cost = base(item.quantity, item.unit) / base(1.0, recorded) * observation.unitPrice
                if (!cost.isFinite()) return@mapNotNull null
                val line = NextGroceryPriceLine(
                    item.name, observation.storeName.trim(), cost, observation.observedAtEpochDay
                )
                PriceCandidate(observation, score, line)
            }
            val bestPerStore = candidates.groupBy { it.line.store.lowercase(Locale.US) }
                .values.map { rows ->
                    rows.sortedWith(
                        compareByDescending<PriceCandidate> { it.score }
                            .thenByDescending { it.observation.observedAtEpochDay }
                            .thenByDescending { it.observation.createdAtEpochMillis }
                    ).first().line
                }
            item to bestPerStore
        }
        val missing = choices.filter { it.second.isEmpty() }.map { it.first.name }
        val best = choices.mapNotNull { pair ->
            pair.second.minByOrNull { it.estimatedCost }?.let { keyOf(pair.first) to it }
        }
        val stores = choices.flatMap { it.second }
            .groupBy { it.store.lowercase(Locale.US) }
            .map { (_, lines) ->
                NextGroceryStoreEstimate(
                    lines.first().store, lines.sumOf { it.estimatedCost },
                    lines.size, needed.size, lines
                )
            }
            .sortedWith(
                compareByDescending<NextGroceryStoreEstimate> { it.pricedItems }
                    .thenBy { it.total }
            )
        return NextGroceryPriceSummary(
            best.sumOf { it.second.estimatedCost }, needed.size - missing.size,
            needed.size, stores, missing, best.toMap()
        )
    }
}
