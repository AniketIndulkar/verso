package dev.novanest.verso.ai

import dev.novanest.verso.domain.TutorMode
import kotlinx.coroutines.flow.Flow

enum class TutorAvailability {
    Ready,
    NeedsConsent,
    NeedsMic,
    Offline,
    DailyCapReached,
    Unsupported,
}

data class TutorQuizItem(
    val id: String,
    val type: String,
    val question: String,
    val keyPoints: List<String>,
    val answer: String,
    val score: Int,
    val missed: List<String>,
    val hit: List<String>,
)

data class TutorContext(
    val title: String,
    val passage: String,
    val quiz: List<TutorQuizItem> = emptyList(),
    val missedPoints: List<String> = emptyList(),
)

data class TutorTranscriptTurn(
    val role: String,
    val text: String,
    val live: Boolean = false,
)

sealed class TutorEvent {
    data object Connecting : TutorEvent()
    data object Connected : TutorEvent()
    data class Transcript(val turns: List<TutorTranscriptTurn>) : TutorEvent()
    data object Interrupted : TutorEvent()
    data class RemainingSeconds(val seconds: Int) : TutorEvent()
    data object WrapUp : TutorEvent()
    data class Ended(
        val reason: String,
        val transcript: List<TutorTranscriptTurn>,
    ) : TutorEvent()
    data class Failed(val message: String) : TutorEvent()
}

interface TutorSession {
    val events: Flow<TutorEvent>
    fun setMuted(muted: Boolean)
    fun setSpeaker(enabled: Boolean)
    suspend fun end()
}

interface TutorVoice {
    val availability: Flow<TutorAvailability>
    suspend fun start(
        ctx: TutorContext,
        mode: TutorMode,
        capSeconds: Int,
    ): TutorSession
}

object TutorCallLimits {
    const val DEFAULT_CAP_SECONDS = 300
    const val HARD_MAX_CAP_SECONDS = 480
    const val WRAP_UP_REMAINING_SECONDS = 60
    const val LIVE_MODEL_PRIMARY = "gemini-4-live"
    const val LIVE_MODEL_FALLBACK = "gemini-3.8-live"
    const val VOICE_NAME = "Charon"
    const val DAILY_CAP_SECONDS = 900
    const val DAILY_CAP_MAX_SECONDS = 1800
    const val SILENCE_AUTO_END_SECONDS = 30
}
