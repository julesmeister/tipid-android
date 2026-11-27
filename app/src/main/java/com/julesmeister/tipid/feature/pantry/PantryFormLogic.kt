package com.julesmeister.tipid.feature.pantry

import java.util.Locale

/**
 * Deterministic rules for the Add-to-Pantry form.
 */
object PantryFormLogic {

    /** Digits plus one decimal separator; commas become periods. */
    fun sanitizeQuantityInput(input: String): String {
        val result = StringBuilder()
        var hasDecimalPoint = false

        input.replace(',', '.').forEach { character ->
            when {
                character.isDigit() -> result.append(character)
                character == '.' && !hasDecimalPoint -> {
                    if (result.isEmpty()) {
                        result.append('0')
                    }
                    result.append(character)
                    hasDecimalPoint = true
                }
            }
        }

        return result.toString()
    }

    /** Sensible stepper increment for a unit enum name. */
    fun stepFor(unitName: String): Double {
        val name = unitName.uppercase(Locale.US)
        return when {
            name.contains("KILO") || name == "LITER" || name == "LITRE" -> 0.5
            name.contains("GRAM") || name.contains("MILLI") -> 50.0
            else -> 1.0
        }
    }

    /** Applies a stepper change, never going below zero. */
    fun adjust(text: String, delta: Double): String {
        val current = text.replace(',', '.').toDoubleOrNull() ?: 0.0
        return format((current + delta).coerceAtLeast(0.0))
    }

    fun format(value: Double): String =
        if (value % 1.0 == 0.0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }

    fun frozenDescription(checked: Boolean): String =
        if (checked) "Kept in the freezer" else "Kept in the pantry or fridge"
}
