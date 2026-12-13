package dev.novanest.verso.domain

object QuestionRules {
    val REQUIRED_ORDER = listOf(
        QuestionType.RECALL,
        QuestionType.INFERENCE,
        QuestionType.MAIN_IDEA,
    )
    const val REQUIRED_COUNT = 3
    const val REQUIRED_CHOICE_COUNT = 4
    const val MIN_KEY_POINTS = 1
    const val MAX_KEY_POINTS = 3
    const val MIN_QUOTE_WORDS = 8
    const val MAX_QUOTE_WORDS = 30

    fun verify(questions: List<Question>, passage: String): List<String> {
        val errors = mutableListOf<String>()
        if (questions.size != REQUIRED_COUNT) {
            errors += "expected $REQUIRED_COUNT questions, got ${questions.size}"
        }
        val types = questions.map { it.type }
        if (types != REQUIRED_ORDER.take(types.size) || types.size != REQUIRED_ORDER.size) {
            errors += "questions must be ${REQUIRED_ORDER.joinToString()} in that order"
        }
        questions.forEach { question ->
            errors += verifyQuestion(question, passage).map { "${question.id}: $it" }
        }
        return errors
    }

    fun verifyQuestion(question: Question, passage: String): List<String> {
        val errors = mutableListOf<String>()
        if (question.choices.size != REQUIRED_CHOICE_COUNT) {
            errors += "choices must be $REQUIRED_CHOICE_COUNT"
        }
        if (question.choices.distinct().size != question.choices.size) {
            errors += "choices must be distinct"
        }
        if (question.correctIndex !in question.choices.indices) {
            errors += "correct_index must point at a choice"
        }
        if (question.keyPoints.size !in MIN_KEY_POINTS..MAX_KEY_POINTS) {
            errors += "key_points must be $MIN_KEY_POINTS to $MAX_KEY_POINTS"
        }
        if (!QuoteVerifier.isVerbatim(passage, question.evidenceQuote)) {
            errors += "evidence_quote is not a verbatim span of the passage"
        }
        val quoteWords = QuoteVerifier.wordCount(question.evidenceQuote)
        if (quoteWords !in MIN_QUOTE_WORDS..MAX_QUOTE_WORDS) {
            errors += "evidence_quote must be $MIN_QUOTE_WORDS to $MAX_QUOTE_WORDS words"
        }
        return errors
    }
}
