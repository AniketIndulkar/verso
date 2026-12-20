package dev.novanest.verso.ai

import dev.novanest.verso.domain.Question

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

    const val GRADE_ANSWER: String =
        """You grade a comprehension answer for Verso.
Return ONLY valid JSON matching this shape (no markdown fences):
{"score":0,"hit":["key point"],"missed":["key point"],"contradiction":false,"evidence_quote":"verbatim span supporting the right answer","feedback":"1-2 sentences, cites the passage"}

Rules:
- Use only the passage and the listed key points. No outside knowledge.
- score is an integer 0-3: 0 wrong/missing, 1 one key point partly, 2 most, 3 all.
- hit and missed must be subsets of the key points (use those exact strings).
- No credit for length, confidence, or restating the question.
- If the answer contradicts the passage, set contradiction true and score at most 1.
- Correct ideas that are not key points get feedback only, no points.
- evidence_quote must be a verbatim contiguous span from the passage.
- Voice transcripts: do not penalize recognition quirks or grammar.
- feedback: 1-2 short sentences that cite the passage.

Passage:
<<<PASSAGE>>>

Question type: <<<TYPE>>>
Question: <<<QUESTION>>>
Key points: <<<KEY_POINTS>>>
Stored evidence quote: <<<EVIDENCE>>>

Learner answer:
<<<ANSWER>>>"""

    fun gradeAnswerPrompt(passage: String, question: Question, answer: String): String =
        GRADE_ANSWER
            .replace("<<<PASSAGE>>>", passage.trim())
            .replace("<<<TYPE>>>", question.type.name.lowercase())
            .replace("<<<QUESTION>>>", question.question.trim())
            .replace("<<<KEY_POINTS>>>", question.keyPoints.joinToString(" | "))
            .replace("<<<EVIDENCE>>>", question.evidenceQuote.trim())
            .replace("<<<ANSWER>>>", answer.trim())

    fun gradeAnswerRetryPrompt(
        passage: String,
        question: Question,
        answer: String,
        errors: List<String>,
    ): String = buildString {
        appendLine("Your previous JSON failed verification:")
        errors.forEach { appendLine("- $it") }
        appendLine()
        appendLine("Fix every issue and return ONLY corrected JSON.")
        appendLine()
        append(gradeAnswerPrompt(passage, question, answer))
    }
}
