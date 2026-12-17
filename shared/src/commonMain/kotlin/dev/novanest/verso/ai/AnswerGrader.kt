package dev.novanest.verso.ai

import dev.novanest.verso.domain.AiSource
import dev.novanest.verso.domain.Answer
import dev.novanest.verso.domain.Grade
import dev.novanest.verso.domain.GradeRules
import dev.novanest.verso.domain.Question

/**
 * Routes answers through local [GradeRules] shortcuts or on-device AI grading.
 * Choice / don't-know / empty never call the model.
 */
object AnswerGrader {
    suspend fun grade(
        passage: String,
        question: Question,
        answer: Answer,
        source: AiSource,
        aiGrade: suspend (passage: String, question: Question, text: String) -> AiResult<Grade>,
    ): AiResult<Grade> {
        if (answer.dontKnow) {
            return AiResult.Ok(VerifiedGradeGenerator.localDontKnowGrade(question), source)
        }
        val choice = answer.choiceIndex
        if (choice != null) {
            return AiResult.Ok(VerifiedGradeGenerator.localChoiceGrade(question, choice), source)
        }
        val text = answer.text?.trim().orEmpty()
        if (text.isEmpty() || GradeRules.shouldSkipAiGrading(answer)) {
            return AiResult.Ok(VerifiedGradeGenerator.localEmptyGrade(question), source)
        }
        return aiGrade(passage, question, text)
    }
}
