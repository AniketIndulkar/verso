package dev.novanest.verso.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class QuestionRulesTest {
    private val passage = readPassage()

    @Test
    fun validQuestionFixturePassesSharedChecks() {
        val questions = parseQuestionSet("fixtures/questions.valid.json").questions
        assertEquals(emptyList(), QuestionRules.verify(questions, passage))
    }

    @Test
    fun invalidQuestionFixtureFailsSharedChecks() {
        val questions = parseQuestionSet("fixtures/questions.invalid.json").questions
        val errors = QuestionRules.verify(questions, passage)
        assertTrue(errors.isNotEmpty(), "invalid fixture should fail question checks")
    }
}
