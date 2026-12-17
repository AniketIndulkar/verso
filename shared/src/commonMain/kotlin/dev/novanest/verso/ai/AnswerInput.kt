package dev.novanest.verso.ai

import kotlinx.coroutines.flow.Flow

/**
 * Platform speech recognition behind a shared interface.
 * Android: ML Kit GenAI Speech Recognition (on-device).
 * iOS (later): SFSpeechRecognizer with requiresOnDeviceRecognition.
 */
interface AnswerInput {
    fun listen(locale: String): Flow<SpeechEvent>
}

sealed class SpeechEvent {
    data class Partial(val text: String) : SpeechEvent()
    data class Final(val text: String) : SpeechEvent()
    data class Error(val message: String, val permissionDenied: Boolean = false) : SpeechEvent()
}
