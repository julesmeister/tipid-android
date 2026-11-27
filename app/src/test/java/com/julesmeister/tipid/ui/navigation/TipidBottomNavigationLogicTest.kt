package com.julesmeister.tipid.ui.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TipidBottomNavigationLogicTest {

    private fun item(key: String): TipidBottomNavItem =
        TipidBottomNavItem(
            key = key,
            label = key,
            icon = ImageVector.Builder(
                name = key,
                defaultWidth = Dp(24f),
                defaultHeight = Dp(24f),
                viewportWidth = 24f,
                viewportHeight = 24f
            ).build()
        )

    @Test
    fun selectedIndexFindsMatchingRoute() {
        val items = listOf(item("discover"), item("calendar"), item("pantry"), item("profile"))
        assertEquals(2, TipidBottomNavigationLogic.selectedIndex(items, "pantry"))
        assertEquals(-1, TipidBottomNavigationLogic.selectedIndex(items, "settings"))
    }

    @Test
    fun itemsSplitAroundCenterAction() {
        assertEquals(2, TipidBottomNavigationLogic.leadingCount(4))
        assertEquals(2, TipidBottomNavigationLogic.trailingCount(4))
        assertEquals(2, TipidBottomNavigationLogic.leadingCount(5))
        assertEquals(3, TipidBottomNavigationLogic.trailingCount(5))
        assertEquals(0, TipidBottomNavigationLogic.leadingCount(-1))
        assertEquals(0, TipidBottomNavigationLogic.trailingCount(-1))
    }

    @Test
    fun wobbleStartsAndEndsAtRestAndStaysSubtle() {
        val frames = TipidBottomNavigationLogic.wobbleKeyframes(2.5f)
        assertEquals(0f, frames.first())
        assertEquals(0f, frames.last())
        assertTrue(frames.any { it > 0f })
        assertTrue(frames.any { it < 0f })
        assertTrue(frames.all { abs(it) <= 2.5f })
    }

    @Test
    fun pillStretchStartsAndEndsAtNaturalWidth() {
        val frames = TipidBottomNavigationLogic.pillStretchKeyframes()
        assertEquals(1f, frames.first())
        assertEquals(1f, frames.last())
    }

    @Test
    fun pillStretchElongatesFirstThenSettles() {
        val amount = 0.028f
        val frames = TipidBottomNavigationLogic.pillStretchKeyframes(amount)
        assertEquals(1f + amount, frames[1], 0.0001f)
        assertTrue(frames[2] < 1f)
        assertTrue(frames.all { it in (1f - amount)..(1f + amount) })
    }

    @Test
    fun pillStretchRemainsUnderThreePercent() {
        val frames = TipidBottomNavigationLogic.pillStretchKeyframes()
        assertTrue(frames.maxOf { abs(it - 1f) } < 0.03f)
    }

    @Test
    fun squashMirrorsStretchSoftly() {
        assertEquals(1f, TipidBottomNavigationLogic.pillSquash(1f), 0.0001f)
        assertEquals(1f - 0.028f * 0.6f, TipidBottomNavigationLogic.pillSquash(1.028f), 0.0001f)
        assertTrue(TipidBottomNavigationLogic.pillSquash(0.99f) > 1f)
    }
}
