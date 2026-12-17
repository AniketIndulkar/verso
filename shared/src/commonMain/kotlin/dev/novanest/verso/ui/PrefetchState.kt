package dev.novanest.verso.ui

import dev.novanest.verso.ai.AiStatus
import dev.novanest.verso.domain.AiSource
import dev.novanest.verso.domain.QuestionSet

sealed class PrefetchState {
    data object Idle : PrefetchState()
    data object TooShort : PrefetchState()
    data object Loading : PrefetchState()
    data class Ready(
        val questions: QuestionSet,
        val source: AiSource,
    ) : PrefetchState()
    data class Failed(
        val message: String,
        val status: AiStatus? = null,
    ) : PrefetchState()
}
