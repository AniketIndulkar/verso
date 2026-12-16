package dev.novanest.verso.ai

/**
 * Prompt text kept in sync with `commonMain/resources/prompts/`.
 * Embedded so every KMP target can load it without platform resource wiring.
 */
object PromptTemplates {
    const val GENERATE_QUESTIONS: String =
        """You write comprehension questions for Verso.
Return ONLY valid JSON matching this shape (no markdown fences):
{"questions":[{"id":"q1","type":"recall|inference|main_idea","question":"under 25 words","key_points":["1-3 short strings"],"evidence_quote":"verbatim span (8-30 words) from the passage","choices":["4 short options"],"correct_index":0}]}

Rules:
- Exactly 3 questions, in order: recall, then inference, then main_idea.
- ids must be q1, q2, q3.
- Each question must be answerable only from the passage. No yes/no questions.
- evidence_quote must be a verbatim contiguous span from the passage (8-30 words).
- choices must be exactly 4 distinct short options; correct_index must point at the right one.
- Keep key_points to 1-3 short strings that a good answer should hit.

Passage:
<<<PASSAGE>>>"""

    fun generateQuestionsPrompt(passage: String): String =
        GENERATE_QUESTIONS.replace("<<<PASSAGE>>>", passage.trim())

    fun generateQuestionsRetryPrompt(passage: String, errors: List<String>): String = buildString {
        appendLine("Your previous JSON failed verification:")
        errors.forEach { appendLine("- $it") }
        appendLine()
        appendLine("Fix every issue and return ONLY corrected JSON.")
        appendLine()
        append(generateQuestionsPrompt(passage))
    }
}
