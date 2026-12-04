package com.julesmeister.tipid.feature.cooking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CookingTimerControlsTest {
    @Test
    fun parsesAiStepTimes() {
        val reply = "Sure!\nSTEP 1 | 5\nSTEP 2 | 12 min\nstep 3: 90 seconds\nSTEP 9 | 4\nSTEP 4 | 1 hour"
        val times = CookingSessionLogic.parseStepTimes(reply, 4)
        assertEquals(mapOf(0 to 300, 1 to 720, 2 to 90, 3 to 3600), times)
    }

    @Test
    fun rejectsThePromptItself() {
        val prompt = CookingSessionLogic.stepTimesPrompt("Adobo", listOf("Marinate.", "Simmer."))
        assertTrue(CookingSessionLogic.parseStepTimes(prompt, 2).isEmpty())
    }

    @Test
    fun dragSetsTimeLeftWithoutShrinkingPlan() {
        val running = CookingSessionLogic.start(CookingSessionLogic.newTimer(600), 0L)
        val moved = CookingSessionLogic.setRemaining(running, 120, 10_000L)
        assertEquals(120, moved.remaining(10_000L))
        assertEquals(600, moved.durationSeconds)
        assertTrue(moved.running)
    }

    @Test
    fun dialSetsNewLengthAndKeepsRunningState() {
        val fresh = CookingSessionLogic.dial(null, 900, 0L)
        assertFalse(fresh.running)
        assertEquals(900, fresh.remaining(0L))
        val running = CookingSessionLogic.start(fresh, 0L)
        val changed = CookingSessionLogic.dial(running, 300, 5_000L)
        assertTrue(changed.running)
        assertEquals(300, changed.remaining(5_000L))
    }

    @Test
    fun estimatesSurviveEncoding() {
        val estimates = mapOf(0 to 300, 4 to 1200)
        assertEquals(estimates, CookingSessionLogic.decodeEstimates(CookingSessionLogic.encodeEstimates(estimates)))
    }
}
