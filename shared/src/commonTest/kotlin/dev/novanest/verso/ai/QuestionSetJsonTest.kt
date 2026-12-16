package dev.novanest.verso.ai

import dev.novanest.verso.domain.Question
import dev.novanest.verso.domain.QuestionSet
import dev.novanest.verso.domain.QuestionType
import kotlin.test.Test
import kotlin.test.assertEquals

class QuestionSetJsonTest {
    @Test
    fun roundTrips() {
        val original = QuestionSet(
            listOf(
                Question(
                    id = "q1",
                    type = QuestionType.MAIN_IDEA,
                    question = "What is the main idea?",
                    keyPoints = listOf("Carbon storage"),
                    evidenceQuote = "The mangrove forest stores carbon in deep peat soils for centuries.",
                    choices = listOf("A", "B", "C", "D"),
                    correctIndex = 1,
                ),
            ),
        )
        assertEquals(original, QuestionSetJson.decode(QuestionSetJson.encode(original)))
    }
}
