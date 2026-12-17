package dev.novanest.verso.ai

import dev.novanest.verso.domain.AiSource
import dev.novanest.verso.domain.Grade
import dev.novanest.verso.domain.GradeRules
import dev.novanest.verso.domain.Question
import dev.novanest.verso.domain.QuoteVerifier

/**
 * Shared grade → parse → [GradeRules.enforce] flow with one retry on invalid output.
 */
object VerifiedGradeGenerator {
    const val MAX_ATTEMPTS = 2

    suspend fun grade(
        passage: String,
        question: Question,
        answer: String,
        source: AiSource,
        generateRaw: suspend (prompt: String) -> String,
    ): AiResult<Grade> {
        if (passage.isBlank()) {
            return AiResult.Err("Passage is empty")
        }
        if (answer.isBlank()) {
            return AiResult.Ok(
                localEmptyGrade(question),
                source,
            )
        }
        var lastErrors: List<String> = emptyList()
        repeat(MAX_ATTEMPTS) { attempt ->
            val prompt = if (attempt == 0) {
                PromptTemplates.gradeAnswerPrompt(passage, question, answer)
            } else {
                PromptTemplates.gradeAnswerRetryPrompt(passage, question, answer, lastErrors)
            }
            val raw = try {
                generateRaw(prompt)
            } catch (error: Exception) {
                return AiResult.Err(error.message ?: "Grading failed")
            }
            val parsed = try {
                GradeParser.parse(raw)
            } catch (error: Exception) {
                lastErrors = listOf(error.message ?: "invalid JSON")
                return@repeat
            }
            val errors = validateBeforeEnforce(parsed, question, passage)
            if (errors.isNotEmpty()) {
                lastErrors = errors
                return@repeat
            }
            val enforced = GradeRules.enforce(
                grade = parsed,
                keyPoints = question.keyPoints,
                passage = passage,
                fallbackQuote = question.evidenceQuote,
            )
            return AiResult.Ok(enforced, source)
        }
        return AiResult.Err(
            buildString {
                append("Could not verify grade after retry")
                if (lastErrors.isNotEmpty()) {
                    append(": ")
                    append(lastErrors.joinToString("; "))
                }
            },
        )
    }

    fun localEmptyGrade(question: Question): Grade =
        Grade(
            score = GradeRules.scoreForEmpty(),
            hit = emptyList(),
            missed = question.keyPoints,
            contradiction = false,
            evidenceQuote = question.evidenceQuote,
            feedback = "No answer was given.",
        )

    fun localDontKnowGrade(question: Question): Grade =
        Grade(
            score = GradeRules.scoreForUnknown(),
            hit = emptyList(),
            missed = question.keyPoints,
            contradiction = false,
            evidenceQuote = question.evidenceQuote,
            feedback = "Skipped — here is the line from the passage that answers it.",
        )

    fun localChoiceGrade(question: Question, choiceIndex: Int): Grade {
        val correct = choiceIndex == question.correctIndex
        return Grade(
            score = GradeRules.scoreForChoice(correct),
            hit = if (correct) question.keyPoints else emptyList(),
            missed = if (correct) emptyList() else question.keyPoints,
            contradiction = false,
            evidenceQuote = question.evidenceQuote,
            feedback = if (correct) {
                "That choice matches the passage."
            } else {
                "That choice does not match the passage."
            },
        )
    }

    private fun validateBeforeEnforce(
        grade: Grade,
        question: Question,
        passage: String,
    ): List<String> {
        val errors = mutableListOf<String>()
        if (grade.score !in GradeRules.MIN_SCORE..GradeRules.MAX_SCORE) {
            errors += "score must be ${GradeRules.MIN_SCORE}–${GradeRules.MAX_SCORE}"
        }
        if (grade.feedback.isBlank()) {
            errors += "feedback is blank"
        }
        if (grade.evidenceQuote.isBlank()) {
            errors += "evidence_quote is blank"
        } else if (!QuoteVerifier.isVerbatim(passage, grade.evidenceQuote) &&
            !QuoteVerifier.isVerbatim(passage, question.evidenceQuote)
        ) {
            // Enforce will try fallback; fail only if neither quote is in the passage.
            errors += "evidence_quote is not verbatim in the passage"
        }
        return errors
    }
}
