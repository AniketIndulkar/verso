package dev.novanest.verso.tutor

import dev.novanest.verso.ai.TutorCallLimits
import org.junit.Assert.assertEquals
import org.junit.Test

class LiveModelChoiceTest {
    @Test
    fun prefersVerifiedGeminiDeveloperApiLiveModel() {
        assertEquals("gemini-4-live", TutorCallLimits.LIVE_MODEL_PRIMARY)
        assertEquals("gemini-3.8-live", TutorCallLimits.LIVE_MODEL_FALLBACK)
        assertEquals(300, TutorCallLimits.DEFAULT_CAP_SECONDS)
        assertEquals("Charon", TutorCallLimits.VOICE_NAME)
    }
}
