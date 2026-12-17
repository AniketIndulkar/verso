package dev.novanest.verso.ai

import dev.novanest.verso.domain.AiSource
import dev.novanest.verso.domain.QuestionRules
import dev.novanest.verso.domain.QuestionSet

/**
 * Shared generate → parse → [QuestionRules.verify] flow with one retry on invalid output.
 */
object VerifiedQuestionGenerator {
    const val MAX_ATTEMPTS = 2

    suspend fun generate(
        passage: String,
        source: AiSource,
        generateRaw: suspend (prompt: String) -> String,
    ): AiResult<QuestionSet> {
        if (passage.isBlank()) {
            return AiResult.Err("Passage is empty")
        }
        var lastErrors: List<String> = emptyList()
        repeat(MAX_ATTEMPTS) { attempt ->
            val prompt = if (attempt == 0) {
                PromptTemplates.generateQuestionsPrompt(passage)
            } else {
                PromptTemplates.generateQuestionsRetryPrompt(passage, lastErrors)
            }
            val raw = try {
                generateRaw(prompt)
            } catch (error: Exception) {
                return AiResult.Err(error.message ?: "Question generation failed")
            }
            val parsed = try {
                QuestionSetParser.parse(raw)
            } catch (error: Exception) {
                lastErrors = listOf(error.message ?: "invalid JSON")
                return@repeat
            }
            val errors = QuestionRules.verify(parsed.questions, passage)
            if (errors.isEmpty()) {
                return AiResult.Ok(parsed, source)
            }
            lastErrors = errors
        }
        return AiResult.Err(
            buildString {
                append("Could not verify questions after retry")
                if (lastErrors.isNotEmpty()) {
                    append(": ")
                    append(lastErrors.joinToString("; "))
                }
            },
        )
    }
}
