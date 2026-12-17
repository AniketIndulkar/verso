package dev.novanest.verso.ui

import dev.novanest.verso.domain.AiSource
import dev.novanest.verso.domain.Answer
import dev.novanest.verso.domain.Grade
import dev.novanest.verso.domain.Question
import dev.novanest.verso.domain.QuestionSet

data class GradedAnswer(
    val question: Question,
    val answer: Answer,
    val grade: Grade,
    val source: AiSource,
)

enum class ListenPhase {
    Idle,
    Listening,
    Denied,
    Unavailable,
}

data class QuizUiState(
    val questions: QuestionSet,
    val passage: String,
    val source: AiSource,
    val index: Int = 0,
    val transcript: String = "",
    val selectedChoice: Int? = null,
    val listenPhase: ListenPhase = ListenPhase.Idle,
    val statusMessage: String = "Tap anywhere here to speak",
    val grading: Boolean = false,
    val errorMessage: String? = null,
    val graded: List<GradedAnswer> = emptyList(),
    val finished: Boolean = false,
) {
    val current: Question? = questions.questions.getOrNull(index)
    val progressFraction: Float =
        if (questions.questions.isEmpty()) {
            0f
        } else {
            (index.toFloat() / questions.questions.size).coerceIn(0f, 1f)
        }
}
