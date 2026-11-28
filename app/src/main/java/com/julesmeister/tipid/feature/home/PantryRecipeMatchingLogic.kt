package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.domain.model.PantryItem
import com.julesmeister.tipid.domain.model.PantryUnit
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

object PantryRecipeMatchingLogic {

    private const val URGENT_DAYS = 2L

    fun recommend(
        recipes: List<PantryRecipe>,
        pantryItems: List<PantryItem>,
        prices: StorePricesSnapshot,
        today: LocalDate
    ): PantryRecipeRecommendations {
        val matches = recipes
            .map { recipe ->
                match(
                    recipe = recipe,
                    pantryItems = pantryItems,
                    prices = prices,
                    today = today
                )
            }
            .sortedWith(
                compareByDescending<PantryRecipeMatch> {
                    it.recommendationScore
                }.thenByDescending {
                    it.weightedPantryCoverage
                }.thenBy {
                    it.missingIngredientCount
                }.thenBy {
                    it.recipe.name.lowercase(Locale.US)
                }
            )

        val urgent = matches.filter {
            it.expiringIngredientsUsed > 0 &&
                it.weightedPantryCoverage > 0
        }

        val cookNow = matches.filter {
            it.canCookNow
        }

        val almostThere = matches.filter {
            !it.canCookNow &&
                it.missingIngredientCount in 1..2 &&
                it.weightedPantryCoverage >= 40
        }

        return PantryRecipeRecommendations(
            useTheseFirst = urgent.take(5),
            cookNow = cookNow.take(5),
            almostThere = almostThere.take(5),
            all = matches
        )
    }

    fun match(
        recipe: PantryRecipe,
        pantryItems: List<PantryItem>,
        prices: StorePricesSnapshot,
        today: LocalDate
    ): PantryRecipeMatch {
        val usableItems = pantryItems.filter { item ->
            item.quantity > 0.0 &&
                (
                    item.expiryDate == null ||
                        !item.expiryDate.isBefore(today)
                )
        }

        val ingredientMatches = recipe.ingredients.map { ingredient ->
            matchIngredient(
                ingredient = ingredient,
                pantryItems = usableItems,
                prices = prices,
                today = today
            )
        }

        val required = ingredientMatches.filter {
            !it.ingredient.optional
        }

        val requiredWeight = required.sumOf {
            it.requiredQuantity.coerceAtLeast(0.0001)
        }

        val matchedWeight = required.sumOf {
            it.matchedQuantity.coerceAtMost(
                it.requiredQuantity
            )
        }

        val coverage =
            if (requiredWeight <= 0.0) {
                100
            } else {
                (
                    matchedWeight /
                        requiredWeight *
                        100.0
                ).roundToInt().coerceIn(0, 100)
            }

        val missing = required.count { it.isMissing }
        val urgent = required.count {
            it.hasUrgentStock &&
                it.availableQuantity > 0.0
        }
        val canCook = required.all {
            it.isSatisfied
        }

        val knownSpend = required.sumOf {
            it.estimatedMissingSpend ?: 0.0
        }

        val unknownPrices = required.count {
            it.isMissing &&
                !it.missingPriceKnown
        }

        val score =
            coverage +
                (if (canCook) 80 else 0) +
                urgent * 25 -
                missing * 15 -
                unknownPrices * 3

        return PantryRecipeMatch(
            recipe = recipe,
            ingredients = ingredientMatches,
            weightedPantryCoverage = coverage,
            missingIngredientCount = missing,
            expiringIngredientsUsed = urgent,
            canCookNow = canCook,
            estimatedAdditionalSpend = knownSpend,
            unknownPriceCount = unknownPrices,
            recommendationScore = score
        )
    }

    private fun matchIngredient(
        ingredient: PantryRecipeIngredient,
        pantryItems: List<PantryItem>,
        prices: StorePricesSnapshot,
        today: LocalDate
    ): PantryRecipeIngredientMatch {
        val targetUnit = ingredient.unit
        val targetKey = normalizeName(
            ingredient.productKey.ifBlank {
                ingredient.displayName
            }
        )

        val candidates = pantryItems.filter { item ->
            namesMatch(
                pantryName = item.name,
                ingredientKey = targetKey
            ) &&
                canConvert(
                    from = item.unit,
                    to = targetUnit
                )
        }

        val available = candidates.sumOf { item ->
            convert(
                value = item.quantity,
                from = item.unit,
                to = targetUnit
            ) ?: 0.0
        }

        val required = ingredient.quantity
        val matched = available.coerceAtMost(required)
        val missingQuantity =
            (required - available).coerceAtLeast(0.0)

        val urgent = candidates.any { item ->
            val expiry = item.expiryDate
            if (expiry == null) {
                false
            } else {
                val days = java.time.temporal.ChronoUnit.DAYS
                    .between(today, expiry)

                days in 0..URGENT_DAYS
            }
        }

        val estimate = estimateMissingSpend(
            productKey = targetKey,
            missingQuantity = missingQuantity,
            targetUnit = targetUnit,
            prices = prices
        )

        return PantryRecipeIngredientMatch(
            ingredient = ingredient,
            availableQuantity = available,
            requiredQuantity = required,
            matchedQuantity = matched,
            displayUnit = targetUnit,
            pantryItems = candidates,
            isSatisfied =
                ingredient.optional ||
                    available + 0.0001 >= required,
            isMissing =
                !ingredient.optional &&
                    available + 0.0001 < required,
            hasUrgentStock = urgent,
            estimatedMissingSpend = estimate,
            missingPriceKnown =
                missingQuantity <= 0.0001 ||
                    estimate != null
        )
    }

    private fun estimateMissingSpend(
        productKey: String,
        missingQuantity: Double,
        targetUnit: PantryUnit,
        prices: StorePricesSnapshot
    ): Double? {
        if (missingQuantity <= 0.0001) {
            return 0.0
        }

        val compatible = prices.observations.mapNotNull { observation ->
            if (
                !namesMatch(
                    pantryName = observation.productName,
                    ingredientKey = productKey
                ) &&
                normalizeName(observation.productKey) != productKey
            ) {
                return@mapNotNull null
            }

            val observedUnit = pantryUnitFor(
                observation.unit
            ) ?: return@mapNotNull null

            val convertedQuantity = convert(
                value = 1.0,
                from = observedUnit,
                to = targetUnit
            ) ?: return@mapNotNull null

            if (convertedQuantity <= 0.0) {
                return@mapNotNull null
            }

            observation.unitPrice /
                convertedQuantity
        }

        val bestUnitPrice = compatible.minOrNull()
            ?: return null

        return bestUnitPrice * missingQuantity
    }

    fun normalizeName(value: String): String =
        normalizeRaw(
            com.julesmeister.tipid.feature.receipt.ReceiptNameNormalizer.expand(value)
        )

    private fun normalizeRaw(value: String): String =
        value.trim()
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")

    fun namesMatch(
        pantryName: String,
        ingredientKey: String
    ): Boolean {
        val pantry = normalizeName(pantryName)
        val target = normalizeName(ingredientKey)

        if (pantry == target) {
            return true
        }

        val pantrySingular = singularize(pantry)
        val targetSingular = singularize(target)

        if (pantrySingular == targetSingular) {
            return true
        }

        return pantrySingular.contains(targetSingular) ||
            targetSingular.contains(pantrySingular)
    }

    fun canConvert(
        from: PantryUnit,
        to: PantryUnit
    ): Boolean =
        from == to ||
            (
                from in MASS_UNITS &&
                    to in MASS_UNITS
            ) ||
            (
                from in VOLUME_UNITS &&
                    to in VOLUME_UNITS
            )

    fun convert(
        value: Double,
        from: PantryUnit,
        to: PantryUnit
    ): Double? {
        if (from == to) {
            return value
        }

        if (
            from in MASS_UNITS &&
            to in MASS_UNITS
        ) {
            val grams =
                when (from) {
                    PantryUnit.KILOGRAM -> value * 1_000.0
                    PantryUnit.GRAM -> value
                    else -> return null
                }

            return when (to) {
                PantryUnit.KILOGRAM -> grams / 1_000.0
                PantryUnit.GRAM -> grams
                else -> null
            }
        }

        if (
            from in VOLUME_UNITS &&
            to in VOLUME_UNITS
        ) {
            val milliliters =
                when (from) {
                    PantryUnit.LITER -> value * 1_000.0
                    PantryUnit.MILLILITER -> value
                    else -> return null
                }

            return when (to) {
                PantryUnit.LITER -> milliliters / 1_000.0
                PantryUnit.MILLILITER -> milliliters
                else -> null
            }
        }

        return null
    }

    private fun pantryUnitFor(
        normalizedUnit: String
    ): PantryUnit? =
        when (
            normalizedUnit.trim()
                .lowercase(Locale.US)
        ) {
            "kg", "kilogram", "kilograms" ->
                PantryUnit.KILOGRAM
            "g", "gram", "grams" ->
                PantryUnit.GRAM
            "l", "liter", "liters", "litre", "litres" ->
                PantryUnit.LITER
            "ml", "milliliter", "milliliters",
            "millilitre", "millilitres" ->
                PantryUnit.MILLILITER
            "pc", "piece", "pieces", "each" ->
                PantryUnit.PIECE
            else -> null
        }

    private fun singularize(
        value: String
    ): String =
        when {
            value.endsWith("ies") &&
                value.length > 3 ->
                value.dropLast(3) + "y"
            value.endsWith("oes") &&
                value.length > 3 ->
                value.dropLast(2)
            value.endsWith("s") &&
                !value.endsWith("ss") &&
                value.length > 1 ->
                value.dropLast(1)
            else -> value
        }

    private val MASS_UNITS =
        setOf(
            PantryUnit.GRAM,
            PantryUnit.KILOGRAM
        )

    private val VOLUME_UNITS =
        setOf(
            PantryUnit.MILLILITER,
            PantryUnit.LITER
        )
}
