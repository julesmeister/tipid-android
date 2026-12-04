package com.julesmeister.tipid.feature.cooking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CookingSessionLogicTest {
    @Test
    fun readsTimesFromStepText() {
        assertEquals(1500, CookingSessionLogic.suggestedSeconds("Simmer 20 to 25 minutes until tender."))
        assertEquals(600, CookingSessionLogic.suggestedSeconds("Rest for 10 mins"))
        assertEquals(3600, CookingSessionLogic.suggestedSeconds("Bake 1 hour"))
        assertNull(CookingSessionLogic.suggestedSeconds("Add 2 cups of water"))
    }

    @Test
    fun startPauseAndResumeKeepRemainingTime() {
        val start = CookingSessionLogic.start(CookingSessionLogic.newTimer(60), 0L)
        assertTrue(start.running)
        assertEquals(45, start.remaining(15_000L))
        val paused = CookingSessionLogic.pause(start, 15_000L)
        assertFalse(paused.running)
        assertEquals(45, paused.remaining(99_000L))
        val resumed = CookingSessionLogic.start(paused, 100_000L)
        assertEquals(100_000L + 45_000L, resumed.endsAtMillis)
    }

    @Test
    fun adjustAndDoneAndReset() {
        val running = CookingSessionLogic.start(CookingSessionLogic.newTimer(60), 0L)
        val longer = CookingSessionLogic.adjust(running, 60, 30_000L)
        assertEquals(90, longer.remaining(30_000L))
        assertTrue(running.done(60_000L))
        val reset = CookingSessionLogic.reset(running)
        assertEquals(60, reset.remaining(0L))
        assertFalse(reset.running)
    }

    @Test
    fun timersSurviveEncoding() {
        val timers = mapOf(
            0 to CookingStepTimer(300, 1_000L, 300, false),
            3 to CookingStepTimer(120, null, 45, true)
        )
        assertEquals(timers, CookingSessionLogic.decodeTimers(CookingSessionLogic.encodeTimers(timers)))
        assertEquals("01:05", CookingSessionLogic.clock(65))
        assertEquals("1:00:05", CookingSessionLogic.clock(3605))
    }

    @Test
    fun recipeStepTimesLineUpWithNonBlankSteps() {
        val result = CookingSessionLogic.stepSecondsForSteps(listOf("Boil", " ", "Simmer"), mapOf(0 to 60, 1 to 30, 2 to 120))
        org.junit.Assert.assertEquals(mapOf(0 to 60, 1 to 120), result)
    }
}
