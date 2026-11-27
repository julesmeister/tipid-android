package com.julesmeister.tipid.feature.home

import com.julesmeister.tipid.domain.model.GroceryItem
import com.julesmeister.tipid.domain.model.PantryItem
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class ExpiryUrgency {
    EXPIRED,
    URGENT,
    SOON,
    NONE
}

/*
 * Pure, testable presentation logic for the Discover screen.
 * Everything derives from real Room data exposed by HomeViewModel.
 */
object DiscoverLogic {

    private const val URGENT_DAYS = 2L
    private const val PESO = "\u20B1"
    private val DATE_LINE = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.US)

    fun greeting(hourOfDay: Int): String =
        when {
            hourOfDay < 12 -> "Good morning"
            hourOfDay < 18 -> "Good afternoon"
            else -> "Good evening"
        }

    fun dateLine(date: LocalDate): String =
        date.format(DATE_LINE).uppercase(Locale.US)

    fun daysUntil(today: LocalDate, date: LocalDate): Long =
        ChronoUnit.DAYS.between(today, date)

    fun urgency(today: LocalDate, expiryDate: LocalDate?): ExpiryUrgency {
        if (expiryDate == null) {
            return ExpiryUrgency.NONE
        }
        val days = daysUntil(today, expiryDate)
        return when {
            days < 0 -> ExpiryUrgency.EXPIRED
            days <= URGENT_DAYS -> ExpiryUrgency.URGENT
            else -> ExpiryUrgency.SOON
        }
    }

    fun expiryLabel(today: LocalDate, expiryDate: LocalDate?): String {
        if (expiryDate == null) {
            return "No expiry"
        }
        val days = daysUntil(today, expiryDate)
        return when {
            days < 0 -> "Expired"
            days == 0L -> "Today"
            days == 1L -> "Tomorrow"
            else -> "$days days"
        }
    }

    fun formatQuantity(quantity: Double): String =
        if (quantity % 1.0 == 0.0) {
            quantity.toLong().toString()
        } else {
            String.format(Locale.US, "%.1f", quantity)
        }

    fun formatUnit(unitName: String): String =
        unitName.lowercase(Locale.US).replace('_', ' ')

    fun formatPeso(amount: Double): String =
        PESO + String.format(Locale.US, "%,.0f", amount)

    fun filterPantry(items: List<PantryItem>, query: String): List<PantryItem> {
        val trimmed = query.trim()
        return items
            .filter { item ->
                trimmed.isEmpty() ||
                    item.name.contains(trimmed, ignoreCase = true) ||
                    item.category.displayName.contains(trimmed, ignoreCase = true)
            }
            .sortedWith(
                compareBy<PantryItem, LocalDate?>(nullsLast()) { it.expiryDate }
                    .thenBy { it.name.lowercase(Locale.US) }
            )
    }

    fun filterGroceries(items: List<GroceryItem>, query: String): List<GroceryItem> {
        val trimmed = query.trim()
        return items
            .filter { item ->
                trimmed.isEmpty() ||
                    item.name.contains(trimmed, ignoreCase = true) ||
                    item.store.orEmpty().contains(trimmed, ignoreCase = true)
            }
            .sortedBy { it.name.lowercase(Locale.US) }
    }

    fun pantrySummary(itemCount: Int, expiringCount: Int): String {
        val ingredients = if (itemCount == 1) "1 ingredient" else "$itemCount ingredients"
        return if (expiringCount == 0) {
            "$ingredients \u00B7 nothing expiring this week"
        } else {
            "$ingredients \u00B7 $expiringCount expiring this week"
        }
    }

    fun heroIngredients(items: List<PantryItem>, limit: Int = 3): String =
        items.take(limit).joinToString(" \u00B7 ") { it.name }

    fun heroTitle(expiringCount: Int): String =
        when (expiringCount) {
            0 -> "Nothing to rush today"
            1 -> "1 ingredient to use soon"
            else -> "$expiringCount ingredients to use soon"
        }

    fun heroSubtitle(items: List<PantryItem>): String =
        if (items.isEmpty()) {
            "Your pantry is in good shape this week."
        } else {
            heroIngredients(items)
        }

    /* Share of grocery money already spent versus still estimated, 0..1. */
    fun spentShare(spent: Double, remainingEstimate: Double): Float {
        val total = spent + remainingEstimate
        if (total <= 0.0) {
            return 0f
        }
        return (spent / total).toFloat().coerceIn(0f, 1f)
    }
}
