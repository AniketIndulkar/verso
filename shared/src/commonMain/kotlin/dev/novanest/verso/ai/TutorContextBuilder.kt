package dev.novanest.verso.ai

import dev.novanest.verso.domain.Grade
import dev.novanest.verso.domain.Question
import dev.novanest.verso.domain.TextMetrics

/**
 * Builds the only facts a tutor call may see: mode context, a clipped passage,
 * quiz answers, and missed points.
 */
object TutorContextBuilder {
    fun explainMissed(
        title: String,
        passage: String,
        quiz: List<TutorQuizItem>,
        missedPoints: List<String> = quiz.flatMap { it.missed }.distinct(),
    ): TutorContext = TutorContext(
        title = title.ifBlank { "Captured passage" },
        passage = TutorPrompt.clipPassage(passage),
        quiz = quiz,
        missedPoints = missedPoints,
    )

    fun explainParagraph(
        title: String,
        paragraph: String,
    ): TutorContext = TutorContext(
        title = title.ifBlank { "Captured passage" },
        passage = TutorPrompt.clipPassage(paragraph),
        quiz = emptyList(),
        missedPoints = emptyList(),
    )

    fun quizItem(
        question: Question,
        answer: String,
        grade: Grade,
    ): TutorQuizItem = TutorQuizItem(
        id = question.id,
        type = question.type.name.lowercase(),
        question = question.question,
        keyPoints = question.keyPoints,
        answer = answer,
        score = grade.score,
        missed = grade.missed,
        hit = grade.hit,
    )

    fun titleFrom(passage: String, explicit: String? = null): String {
        val named = explicit?.trim().orEmpty()
        if (named.isNotEmpty()) return named.take(48)
        return passage.trim().take(48).ifBlank { "Captured passage" }
    }

    fun isUsablePassage(passage: String): Boolean =
        TextMetrics.wordCount(passage) >= TextMetrics.MIN_USEFUL_WORDS
}
