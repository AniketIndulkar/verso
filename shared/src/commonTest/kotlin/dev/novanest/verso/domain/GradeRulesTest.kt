package dev.novanest.verso.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GradeRulesTest {
    private val passage = readPassage()
    private val questions = parseQuestionSet("fixtures/questions.valid.json").questions
    private val keyPoints = questions[0].keyPoints

    @Test
    fun validGradeFixtureIsUnchanged() {
        val grade = parseGrade("fixtures/grade.valid.json")
        val enforced = GradeRules.enforce(
            grade = grade,
            keyPoints = keyPoints,
            passage = passage,
            fallbackQuote = questions[0].evidenceQuote,
        )
        assertEquals(grade, enforced)
        assertTrue(QuoteVerifier.isVerbatim(passage, enforced.evidenceQuote))
    }

    @Test
    fun contradictionCapsScoreAtOne() {
        val input = parseGrade("fixtures/grade.contradiction.json")
        val expected = parseGrade("fixtures/grade.contradiction.enforced.json")
        val enforced = GradeRules.enforce(
            grade = input,
            keyPoints = keyPoints,
            passage = passage,
            fallbackQuote = questions[0].evidenceQuote,
        )
        assertEquals(expected, enforced)
        assertEquals(1, enforced.score)
    }

    @Test
    fun dropsKeyPointsOutsideTheAllowedSet() {
        val input = parseGrade("fixtures/grade.extra-points.json")
        val expected = parseGrade("fixtures/grade.extra-points.enforced.json")
        val enforced = GradeRules.enforce(
            grade = input,
            keyPoints = keyPoints,
            passage = passage,
            fallbackQuote = questions[0].evidenceQuote,
        )
        assertEquals(expected, enforced)
    }

    @Test
    fun replacesUnverifiableQuoteWithTheQuestionQuote() {
        val input = parseGrade("fixtures/grade.unverified-quote.json")
        val expected = parseGrade("fixtures/grade.unverified-quote.enforced.json")
        val enforced = GradeRules.enforce(
            grade = input,
            keyPoints = keyPoints,
            passage = passage,
            fallbackQuote = questions[0].evidenceQuote,
        )
        assertEquals(expected, enforced)
        assertEquals(questions[0].evidenceQuote, enforced.evidenceQuote)
    }

    @Test
    fun choiceAndEmptyAnswersUseFixedScores() {
        assertEquals(2, GradeRules.scoreForChoice(isCorrect = true))
        assertEquals(0, GradeRules.scoreForChoice(isCorrect = false))
        assertEquals(0, GradeRules.scoreForUnknown())
        assertEquals(0, GradeRules.scoreForEmpty())
        assertTrue(
            GradeRules.shouldSkipAiGrading(
                Answer(questionId = "q1", text = null, dontKnow = true),
            ),
        )
        assertTrue(
            GradeRules.shouldSkipAiGrading(
                Answer(questionId = "q1", text = "  "),
            ),
        )
        assertTrue(
            GradeRules.shouldSkipAiGrading(
                Answer(questionId = "q1", text = null, choiceIndex = 0),
            ),
        )
    }

    @Test
    fun extractedAnswersMustBeGroundedInTheTranscript() {
        val extracted = parseExtractedAnswers("fixtures/extracted-answers.valid.json")
        val transcript = readContractsFile("fixtures/voice-transcript.txt")
        val enforced = GradeRules.enforceExtractedAnswers(extracted.answers, transcript)
        assertEquals(extracted.answers, enforced)

        val ungrounded = parseExtractedAnswers("fixtures/extracted-answers.ungrounded.json")
        val missing = GradeRules.enforceExtractedAnswers(ungrounded.answers, transcript)
        assertNull(missing.single().answerText)
    }
}
