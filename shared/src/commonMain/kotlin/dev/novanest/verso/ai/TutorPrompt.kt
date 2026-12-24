package dev.novanest.verso.ai

import dev.novanest.verso.domain.TextMetrics
import dev.novanest.verso.domain.TutorMode

/**
 * Fills the base tutor-call system prompt. Richer mode-specific context
 * building lands in a later change.
 */
object TutorPrompt {
    const val TUTOR_NAME = "Verso"

    fun clipPassage(passage: String, maxWords: Int = TextMetrics.MAX_PASSAGE_WORDS): String {
        val words = passage.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.size <= maxWords) return passage.trim()
        return words.take(maxWords).joinToString(" ")
    }

    fun modeRules(mode: TutorMode): String = when (mode) {
        TutorMode.EXPLAIN_MISSED ->
            "Work through the MISSED POINTS one at a time, easiest first; confirm correct ideas briefly; correct wrong ones gently with a quote."
        TutorMode.EXPLAIN_PARAGRAPH ->
            "Focus only on <paragraph>; ask what they found confusing first."
        TutorMode.VOICE_QUIZ ->
            "Ask the three quiz questions in order, saying 'Question 1 of 3'; wait; at most a short 'Got it.'; never reveal correctness or hint; after question 3 say the app will show results."
        TutorMode.RECALL_CALL ->
            "Ask two recall questions about <gaps> one at a time; no hints until they try."
    }

    fun quizBlock(quiz: List<TutorQuizItem>): String {
        if (quiz.isEmpty()) return "(no quiz answers yet)"
        return quiz.joinToString("\n") { item ->
            buildString {
                append(item.id)
                append(" ")
                append(item.type)
                append(": ")
                append(item.question)
                append("\n  key points: ")
                append(item.keyPoints.joinToString(" | ").ifBlank { "(none)" })
                append("\n  answer: ")
                append(item.answer.ifBlank { "(none)" })
                append("\n  score: ")
                append(item.score)
                append("/3")
                if (item.hit.isNotEmpty()) {
                    append("\n  hit: ")
                    append(item.hit.joinToString(" | "))
                }
                if (item.missed.isNotEmpty()) {
                    append("\n  missed: ")
                    append(item.missed.joinToString(" | "))
                }
            }
        }
    }

    fun build(
        ctx: TutorContext,
        mode: TutorMode,
        capMinutes: Int,
    ): String {
        val passage = clipPassage(ctx.passage)
        val title = ctx.title.ifBlank { "Untitled passage" }
        val missed = ctx.missedPoints.joinToString(" | ").ifBlank { "(none)" }
        return PromptTemplates.TUTOR_CALL
            .replace("{TUTOR_NAME}", TUTOR_NAME)
            .replace("{MODE}", mode.name)
            .replace("{MODE_RULES}", modeRules(mode))
            .replace("{CAP_MINUTES}", capMinutes.toString())
            .replace("{TITLE}", title)
            .replace("{PASSAGE}", passage)
            .replace("{QUESTIONS_WITH_KEY_POINTS_ANSWERS_SCORES}", quizBlock(ctx.quiz))
            .replace("{MISSED}", missed)
    }
}
