package com.julesmeister.tipid.feature.pantry

import org.junit.Assert.assertEquals
import org.junit.Test

class PantryMasonryTest {
    @Test
    fun oneColumnKeepsEveryCardInOrder() {
        val placed = PantryLogic.masonryIndices(listOf(300, 100, 200), 1)
        assertEquals(listOf(listOf(0, 1, 2)), placed)
    }

    @Test
    fun cardsFillTheShortestColumn() {
        val placed = PantryLogic.masonryIndices(listOf(300, 100, 100, 100), 2)
        assertEquals(listOf(listOf(0), listOf(1, 2, 3)), placed)
    }

    @Test
    fun equalCardsDealAcrossThreeColumns() {
        val placed = PantryLogic.masonryIndices(listOf(200, 200, 200, 200), 3)
        assertEquals(listOf(listOf(0, 3), listOf(1), listOf(2)), placed)
    }

    @Test
    fun invalidColumnCountFallsBackToOne() {
        assertEquals(listOf(listOf(0, 1)), PantryLogic.masonryIndices(listOf(10, 20), 0))
        assertEquals(listOf(listOf(0, 1)), PantryLogic.masonryIndices(listOf(10, 20), -2))
    }

    @Test
    fun noCardsLeavesEmptyColumns() {
        val placed = PantryLogic.masonryIndices(emptyList(), 2)
        assertEquals(listOf(emptyList<Int>(), emptyList<Int>()), placed)
    }

    @Test
    fun everyCardIsPlacedExactlyOnce() {
        val heights = listOf(5, 90, 40, 70, 10, 60, 30)
        val placed = PantryLogic.masonryIndices(heights, 3)
        assertEquals(heights.indices.toList(), placed.flatten().sorted())
    }

    @Test
    fun estimatedHeightGrowsWithItems() {
        assertEquals(56, PantryLogic.estimatedCardHeight(0))
        assertEquals(110, PantryLogic.estimatedCardHeight(1))
        assertEquals(272, PantryLogic.estimatedCardHeight(4))
    }
}
