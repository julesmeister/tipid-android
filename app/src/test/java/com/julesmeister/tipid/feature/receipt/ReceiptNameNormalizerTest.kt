package com.julesmeister.tipid.feature.receipt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptNameNormalizerTest {
    @Test
    fun expandsAllCapsAbbreviations() {
        assertEquals("Chicken Breast", ReceiptNameNormalizer.expand("CHCKN BRST"))
    }

    @Test
    fun expandsInsideMixedCaseNames() {
        assertEquals("Chicken thigh", ReceiptNameNormalizer.expand("Chckn thigh"))
    }

    @Test
    fun leavesFullNamesUnchanged() {
        assertEquals("Fresh Eggs", ReceiptNameNormalizer.expand("Fresh Eggs"))
    }

    @Test
    fun leavesUnknownAbbreviationsUnchanged() {
        assertEquals("XYZ", ReceiptNameNormalizer.expand("XYZ"))
    }

    @Test
    fun handlesBlankNames() {
        assertEquals("", ReceiptNameNormalizer.expand("   "))
    }

    @Test
    fun reportsWhenAnExpansionHappened() {
        assertTrue(ReceiptNameNormalizer.wasExpanded("CHCKN", "Chicken"))
        assertFalse(ReceiptNameNormalizer.wasExpanded("Eggs", "eggs"))
    }
}
