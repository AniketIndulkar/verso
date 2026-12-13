package dev.novanest.verso.domain

object GradeRules {
    const val MIN_SCORE = 0
    const val MAX_SCORE = 3
    const val CONTRADICTION_CAP = 1
    const val CHOICE_CORRECT_SCORE = 2
    const val CHOICE_WRONG_SCORE = 0
    const val UNKNOWN_OR_EMPTY_SCORE = 0
    const val EXTRACTED_WORD_HIT_NUMERATOR = 4
    const val EXTRACTED_WORD_HIT_DENOMINATOR = 5

    fun enforce(
        grade: Grade,
        keyPoints: List<String>,
        passage: String? = null,
        fallbackQuote: String? = null,
    ): Grade {
        val allowed = keyPoints.toSet()
        val hit = grade.hit.filter { it in allowed }.distinct()
        val missed = grade.missed.filter { it in allowed }.distinct()
        var score = grade.score.coerceIn(MIN_SCORE, MAX_SCORE)
        if (grade.contradiction) {
            score = minOf(score, CONTRADICTION_CAP)
        }
        val evidenceQuote = resolveQuote(
            candidate = grade.evidenceQuote,
            passage = passage,
            fallbackQuote = fallbackQuote,
        )
        return grade.copy(
            score = score,
            hit = hit,
            missed = missed,
            evidenceQuote = evidenceQuote,
        )
    }

    fun scoreForChoice(isCorrect: Boolean): Int =
        if (isCorrect) CHOICE_CORRECT_SCORE else CHOICE_WRONG_SCORE

    fun scoreForUnknown(): Int = UNKNOWN_OR_EMPTY_SCORE

    fun scoreForEmpty(): Int = UNKNOWN_OR_EMPTY_SCORE

    fun shouldSkipAiGrading(answer: Answer): Boolean =
        answer.dontKnow ||
            answer.choiceIndex != null ||
            answer.text.isNullOrBlank()

    fun enforceExtractedAnswer(answerText: String?, transcript: String): String? {
        if (answerText.isNullOrBlank()) return null
        val answerWords = words(answerText)
        if (answerWords.isEmpty()) return null
        val transcriptWords = words(transcript).toSet()
        val hits = answerWords.count { it in transcriptWords }
        val grounded = hits * EXTRACTED_WORD_HIT_DENOMINATOR >=
            answerWords.size * EXTRACTED_WORD_HIT_NUMERATOR
        return if (grounded) answerText else null
    }

    fun enforceExtractedAnswers(
        answers: List<ExtractedAnswer>,
        transcript: String,
    ): List<ExtractedAnswer> =
        answers.map { extracted ->
            extracted.copy(
                answerText = enforceExtractedAnswer(extracted.answerText, transcript),
            )
        }

    private fun resolveQuote(
        candidate: String,
        passage: String?,
        fallbackQuote: String?,
    ): String {
        if (passage == null) return candidate
        if (QuoteVerifier.isVerbatim(passage, candidate)) return candidate
        return fallbackQuote ?: candidate
    }

    private fun words(text: String): List<String> {
        val normalized = QuoteVerifier.normalize(text)
        if (normalized.isEmpty()) return emptyList()
        return normalized.split(' ').filter { it.isNotEmpty() }
    }
}
