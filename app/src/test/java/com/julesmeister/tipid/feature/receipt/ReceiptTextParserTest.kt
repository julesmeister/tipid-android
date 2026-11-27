package com.julesmeister.tipid.feature.receipt

import com.julesmeister.tipid.domain.model.PantryUnit
import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptTextParserTest {
    @Test
    fun exampleParsesCleanly() {
        val result = ReceiptTextParser.parse(ReceiptTextFormat.example())
        assertTrue(result.issues.isEmpty())
        assertTrue(result.warnings.isEmpty())
        val draft = requireNotNull(result.draft)
        assertEquals("Example Supermarket", draft.store)
        assertEquals(LocalDate.of(2026, 11, 27), draft.date)
        assertEquals(3, draft.items.size)
        assertEquals(BigDecimal("721.00"), draft.declaredTotal)
    }

    @Test
    fun aliasesAndCodeFencesAreAccepted() {
        val fence = "\u0060\u0060\u0060"
        val text = "$fence\nTIPID RECEIPT v1\nITEMS:\nRice | 5 | kg | 310.00 | grain\nEggs | 12 | pcs\nEND\n$fence"
        val draft = requireNotNull(ReceiptTextParser.parse(text).draft)
        assertEquals(PantryUnit.KILOGRAM, draft.items[0].unit)
        assertEquals("GRAIN", draft.items[0].category.name)
        assertEquals(PantryUnit.PIECE, draft.items[1].unit)
    }

    @Test
    fun invalidItemFieldsReportLineNumbers() {
        listOf(
            "Milk | 1 | gallon | 99",
            "Eggs | 12 | PIECE | -126.00",
            "Eggs | 0 | PIECE | 126.00",
            "Eggs | 12 | PIECE | abc126",
            "Eggs | 12 | PIECE | 126 | PROTEIN | 99999999999"
        ).forEach { row ->
            val result = ReceiptTextParser.parse("TIPID RECEIPT v1\nITEMS:\n$row\nEND")
            assertNull(result.draft)
            assertEquals(3, result.issues.first().line)
        }
    }

    @Test
    fun missingPriceIsNotTreatedAsZero() {
        val result = ReceiptTextParser.parse("TIPID RECEIPT v1\nEggs | 12 | PIECE\nTOTAL: 126.00\nEND")
        assertNull(requireNotNull(result.draft).items.single().price)
        assertTrue(result.warnings.isEmpty())
    }

    @Test
    fun mismatchedTotalWarnsWithoutBlockingReview() {
        val result = ReceiptTextParser.parse("TIPID RECEIPT v1\nEggs | 12 | PIECE | 126.00\nTOTAL: 130.00\nEND")
        assertNotNull(result.draft)
        assertTrue(result.warnings.any { it.contains("add up") })
    }

    @Test
    fun quantityPrecisionSurvivesReview() {
        val formatted = ReceiptTextParser.formatNumber(0.003)
        assertEquals("0.003", formatted)
        val item = ReceiptReviewItem(0, "Rice", formatted, PantryUnit.KILOGRAM, ReceiptTextParser.fallbackCategory(), null, null)
        assertNull(ReceiptReviewRules.firstProblem(listOf(item)))
        assertNotNull(ReceiptReviewRules.firstProblem(listOf(item.copy(quantityText = "0"))))
    }

    @Test
    fun emptyReceiptCannotBeImported() {
        assertNull(ReceiptTextParser.parse("TIPID RECEIPT v1\nITEMS:\nEND").draft)
    }
}
