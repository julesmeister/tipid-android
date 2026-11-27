package com.julesmeister.tipid.feature.pantry

import com.julesmeister.tipid.domain.model.PantryItem
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class PantryGroup(
    val title: String,
    val items: List<PantryItem>
)

enum class ExpiryOption(
    val days: Long?,
    val label: String
) {
    NONE(null, "No expiry"),
    THREE_DAYS(3L, "3 days"),
    ONE_WEEK(7L, "1 week"),
    TWO_WEEKS(14L, "2 weeks"),
    ONE_MONTH(30L, "1 month")
}

/*
 * Pure, testable presentation logic for the Pantry screen.
 */
object PantryLogic {

    const val EXPIRY_WINDOW_DAYS = 7L

    private val DATE_FORMAT = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)

    fun sortItems(items: List<PantryItem>): List<PantryItem> =
        items.sortedWith(
            compareBy<PantryItem, LocalDate?>(nullsLast()) { it.expiryDate }
                .thenBy { it.name.lowercase(Locale.US) }
        )

    /* Groups by category in the category's declared order; soonest expiry first within each group. */
    fun groupByCategory(items: List<PantryItem>): List<PantryGroup> =
        items
            .groupBy { it.category }
            .entries
            .sortedBy { it.key.ordinal }
            .map { entry -> PantryGroup(entry.key.displayName, sortItems(entry.value)) }

    /* Same window the ViewModel's Expiring filter uses: today through the next 7 days. */
    fun expiringCount(items: List<PantryItem>, today: LocalDate): Int =
        items.count { item ->
            val date = item.expiryDate
            date != null &&
                !date.isBefore(today) &&
                !date.isAfter(today.plusDays(EXPIRY_WINDOW_DAYS))
        }

    fun parseQuantity(text: String): Double? =
        text.trim()
            .replace(',', '.')
            .toDoubleOrNull()
            ?.takeIf { it > 0.0 && !it.isNaN() && !it.isInfinite() }

    fun expiryDate(today: LocalDate, option: ExpiryOption): LocalDate? =
        option.days?.let { today.plusDays(it) }

    fun enumLabel(name: String): String =
        name.lowercase(Locale.US)
            .replace('_', ' ')
            .replaceFirstChar { it.titlecase(Locale.US) }

    fun formatDate(date: LocalDate): String = date.format(DATE_FORMAT)
}
