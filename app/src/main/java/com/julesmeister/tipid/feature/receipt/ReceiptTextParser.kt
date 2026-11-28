package com.julesmeister.tipid.feature.receipt

import com.julesmeister.tipid.domain.model.PantryCategory
import com.julesmeister.tipid.domain.model.PantryUnit
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale

data class ReceiptDraftItem(
    val key: Int,
    val name: String,
    val quantity: Double,
    val unit: PantryUnit,
    val price: BigDecimal?,
    val category: PantryCategory,
    val expiresInDays: Long?
)

data class ReceiptDraft(
    val store: String?,
    val date: LocalDate?,
    val currency: String,
    val items: List<ReceiptDraftItem>,
    val declaredTotal: BigDecimal?
)

data class ReceiptParseIssue(val line: Int, val message: String)

data class ReceiptParseResult(
    val draft: ReceiptDraft?,
    val issues: List<ReceiptParseIssue>,
    val warnings: List<String>
)

data class ReceiptReviewItem(
    val key: Int,
    val name: String,
    val quantityText: String,
    val unit: PantryUnit,
    val category: PantryCategory,
    val price: BigDecimal?,
    val expiresInDays: Long?,
    val includeInPantry: Boolean = true
)

object ReceiptTextFormat {
    const val HEADER = "TIPID RECEIPT v1"
    const val MAX_TEXT_LENGTH = 32000
    const val MAX_ITEMS = 100

    fun unitNames() = PantryUnit.entries.joinToString(", ") { it.name }
    fun categoryNames() = PantryCategory.entries.joinToString(", ") { it.name }

    fun example(): String = """
        TIPID RECEIPT v1
        STORE: Example Supermarket
        DATE: 2026-11-27
        CURRENCY: PHP
        ITEMS:
        Eggs | 12 | PIECE | 126.00 | PROTEIN | 21
        Chicken Breast | 1 | KILOGRAM | 285.00 | PROTEIN | 2
        Rice | 5 | KILOGRAM | 310.00 | GRAIN | 365
        TOTAL: 721.00
        END
    """.trimIndent()

    fun prompt(): String = """
        Transcribe the grocery items in the attached receipt image into the Tipid format below.
        Output plain text only. Do not add markdown, explanations, payment details, or personal information.

        TIPID RECEIPT v1
        STORE: <store name>
        DATE: <YYYY-MM-DD>
        CURRENCY: <three-letter currency code>
        ITEMS:
        <name> | <quantity> | <unit> | <line price> | <category> | <estimated shelf life in days>
        TOTAL: <receipt total>
        END

        Print one line per purchased grocery item, without merging separate receipt lines.
        Quantity and price must use a decimal point and no grouping separator or currency symbol.
        Line price is the total for that line, not the price per unit.
        When an explicit package size and package count are both shown, multiply them to get the total quantity.
        Use one of these units: ${unitNames()}.
        Use one of these categories: ${categoryNames()}.
        Leave unknown prices, categories and receipt metadata blank. Do not invent quantities or unreadable items.
        Estimate a conservative household shelf life in days for every item you can identify reliably.
        Base the estimate on the food and whether the receipt clearly indicates fresh, refrigerated, frozen, packaged, canned, or shelf-stable storage.
        Treat the number as shelf life from the receipt purchase date, not days remaining from today.
        Use normal household storage appropriate to the identified item.
        Prefer a shorter, safer estimate when several values are plausible.
        Examples: fresh fish 1, fresh chicken 2, milk 7, bread 5, leafy vegetables 5, eggs 21, dry rice 365, canned food 730.
        Leave estimated shelf life blank only when the item cannot be identified well enough to make a reasonable estimate.
        Do not use 0 to represent unknown. Use 0 only when same-day use is genuinely appropriate.
        These values are AI estimates, not manufacturer or package expiry dates, and the user will review them before saving.
        Do not output discount, VAT, bag fee, tender or change rows. Copy the actual printed total if legible.
        Keep the pipe separators even when an optional field is blank. Do not put pipes inside item names.
        Write item names in full words. Expand receipt abbreviations, for example CHCKN BRST becomes Chicken Breast.
        Keep store codes, SKU numbers and weights out of the item name. If you cannot tell what an abbreviation means, copy it exactly as printed.
    """.trimIndent() + "\n\nExample:\n" + example()

    fun formatMoney(currency: String, amount: BigDecimal): String {
        val number = String.format(Locale.US, "%,.2f", amount)
        return if (currency == "PHP") "\u20B1$number" else "$currency $number"
    }
}

object ReceiptTextParser {
    private val quantityPattern = Regex("""[0-9]{1,9}(?:[.,][0-9]{1,6})?""")
    private val moneyPattern = Regex("""[0-9]{1,12}(?:\.[0-9]{1,2})?""")
    private val datePattern = Regex("""[0-9]{4}-[0-9]{2}-[0-9]{2}""")
    private val currencyPattern = Regex("[A-Z]{3}")
    private val fence = "\u0060\u0060\u0060"

    private val aliases = mapOf(
        "KG" to "KILOGRAM", "KGS" to "KILOGRAM",
        "G" to "GRAM", "GRAMS" to "GRAM",
        "PC" to "PIECE", "PCS" to "PIECE", "EA" to "PIECE", "EACH" to "PIECE",
        "L" to "LITER", "LITRE" to "LITER",
        "ML" to "MILLILITER", "MILLILITRE" to "MILLILITER"
    )

    fun quantity(text: String): Double? {
        val value = text.trim()
        if (!quantityPattern.matches(value)) return null
        return value.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 && it.isFinite() }
    }

    fun formatNumber(value: Double): String =
        BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

    fun fallbackCategory(): PantryCategory =
        PantryCategory.entries.firstOrNull { it.name == "OTHER" } ?: PantryCategory.entries.first()

    private fun resolveUnit(text: String): PantryUnit? {
        val token = text.trim().uppercase(Locale.ROOT).replace(' ', '_').trimEnd('.')
        val name = aliases[token] ?: token
        return PantryUnit.entries.firstOrNull { it.name == name || it.name == name.removeSuffix("S") }
    }

    private fun resolveCategory(text: String): PantryCategory? {
        val name = text.trim().uppercase(Locale.ROOT).replace(' ', '_')
        return PantryCategory.entries.firstOrNull {
            it.name == name || it.name == name.removeSuffix("S") ||
                it.displayName.equals(text.trim(), ignoreCase = true)
        }
    }

    private fun money(text: String): BigDecimal? =
        text.takeIf(moneyPattern::matches)?.toBigDecimalOrNull()

    fun parse(text: String): ReceiptParseResult {
        if (text.length > ReceiptTextFormat.MAX_TEXT_LENGTH) {
            return ReceiptParseResult(null, listOf(ReceiptParseIssue(0, "Receipt text is too long.")), emptyList())
        }

        val issues = mutableListOf<ReceiptParseIssue>()
        val warnings = mutableListOf<String>()
        val items = mutableListOf<ReceiptDraftItem>()
        var store: String? = null
        var date: LocalDate? = null
        var currency = "PHP"
        var total: BigDecimal? = null
        var sawHeader = false

        for ((index, source) in text.removePrefix("\uFEFF").lineSequence().withIndex()) {
            val line = source.trim()
            if (line.isEmpty() || line.startsWith(fence)) continue
            val number = index + 1
            val value = line.substringAfter(':', "").trim()
            val upper = line.uppercase(Locale.ROOT)

            when {
                upper == "END" -> break
                upper == ReceiptTextFormat.HEADER.uppercase(Locale.ROOT) -> sawHeader = true
                upper.startsWith("TIPID RECEIPT") ->
                    issues.add(ReceiptParseIssue(number, "Use TIPID RECEIPT v1."))
                upper == "ITEMS:" || upper == "ITEMS" -> Unit
                upper.startsWith("STORE:") -> store = value.takeIf { it.isNotEmpty() }
                upper.startsWith("DATE:") -> {
                    date = if (datePattern.matches(value)) {
                        runCatching { LocalDate.parse(value) }.getOrNull()
                    } else {
                        null
                    }
                    if (date == null && value.isNotEmpty()) {
                        warnings.add("Line $number: unrecognized date. Use YYYY-MM-DD.")
                    }
                }
                upper.startsWith("CURRENCY:") -> {
                    val code = value.uppercase(Locale.ROOT)
                    if (code.isNotEmpty() && !currencyPattern.matches(code)) {
                        issues.add(ReceiptParseIssue(number, "Currency must be a three-letter code."))
                    } else {
                        currency = code.ifEmpty { "PHP" }
                    }
                }
                upper.startsWith("TOTAL:") -> {
                    total = money(value)
                    if (value.isNotEmpty() && total == null) {
                        issues.add(ReceiptParseIssue(number, "Use a nonnegative total such as 721.00."))
                    }
                }
                line.contains('|') -> {
                    if (items.size >= ReceiptTextFormat.MAX_ITEMS) {
                        issues.add(ReceiptParseIssue(number, "Import at most ${ReceiptTextFormat.MAX_ITEMS} items at once."))
                        break
                    }
                    parseItem(line, number, items.size, issues, warnings)?.let { items.add(it) }
                }
                else -> issues.add(ReceiptParseIssue(number, "This line is not part of the Tipid receipt format."))
            }
        }

        if (items.isEmpty() && issues.isEmpty()) {
            issues.add(ReceiptParseIssue(0, "No items found. Use name | quantity | unit on each item line."))
        }
        if (issues.isNotEmpty()) return ReceiptParseResult(null, issues, warnings)

        if (!sawHeader) warnings.add("The TIPID RECEIPT v1 header was missing.")
        val declared = total
        if (declared != null && items.all { it.price != null }) {
            val itemTotal = items.fold(BigDecimal.ZERO) { sum, item -> sum + requireNotNull(item.price) }
            if ((itemTotal - declared).abs() > BigDecimal("0.01")) {
                warnings.add(
                    "Item prices add up to ${ReceiptTextFormat.formatMoney(currency, itemTotal)}. " +
                        "The printed total is ${ReceiptTextFormat.formatMoney(currency, declared)}. Check for discounts or missing items."
                )
            }
        }
        return ReceiptParseResult(ReceiptDraft(store, date, currency, items, declared), emptyList(), warnings)
    }

    private fun parseItem(
        line: String,
        number: Int,
        key: Int,
        issues: MutableList<ReceiptParseIssue>,
        warnings: MutableList<String>
    ): ReceiptDraftItem? {
        fun reject(message: String): ReceiptDraftItem? {
            issues.add(ReceiptParseIssue(number, message))
            return null
        }

        val parts = line.split('|').map { it.trim() }
        if (parts.size !in 3..6) return reject("Use 3 to 6 item columns separated by pipes.")
        val rawName = parts[0]
        val name = ReceiptNameNormalizer.expand(rawName)
        if (ReceiptNameNormalizer.wasExpanded(rawName, name)) {
            warnings.add("$rawName was read as $name.")
        }
        if (name.isBlank() || name.length > 120) return reject("Enter an item name of 1 to 120 characters.")
        val quantity = quantity(parts[1]) ?: return reject("$name: enter a valid quantity above zero.")
        val unit = resolveUnit(parts[2]) ?: return reject("$name: unknown unit '${parts[2]}'.")
        val priceText = parts.getOrNull(3).orEmpty()
        val price = if (priceText.isEmpty()) null else money(priceText)
            ?: return reject("$name: use a price such as 126.00 or leave it blank.")
        val categoryText = parts.getOrNull(4).orEmpty()
        val category = resolveCategory(categoryText) ?: fallbackCategory()
        if (categoryText.isNotEmpty() && resolveCategory(categoryText) == null) {
            warnings.add("$name: category '$categoryText' was set to ${category.displayName}.")
        }
        val expiry = parts.getOrNull(5).orEmpty()
        val days = if (expiry.isEmpty()) null else expiry.toLongOrNull()?.takeIf { it in 0L..3650L }
            ?: return reject("$name: expiry must be a whole number from 0 to 3650 days, or blank.")
        return ReceiptDraftItem(key, name, quantity, unit, price, category, days)
    }
}

object ReceiptReviewRules {
    fun firstProblem(items: List<ReceiptReviewItem>): String? {
        if (items.isEmpty()) return "Keep at least one item."
        items.forEachIndexed { index, item ->
            if (item.name.trim().length !in 1..120) return "Item ${index + 1} needs a name of 1 to 120 characters."
            if (ReceiptTextParser.quantity(item.quantityText) == null) return "${item.name}: enter a valid quantity."
        }
        return null
    }
}
