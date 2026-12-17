package dev.novanest.verso.quiz

import dev.novanest.verso.ai.QuestionSetJson
import dev.novanest.verso.domain.Question
import dev.novanest.verso.domain.QuestionSet
import dev.novanest.verso.domain.QuestionType
import org.junit.Assert.assertEquals
import org.junit.Test

class QuestionsPreviewEncodeTest {
    @Test
    fun roundTripsQuestionSet() {
        val original = QuestionSet(
            listOf(
                Question(
                    id = "q1",
                    type = QuestionType.RECALL,
                    question = "What settles when roots slow the tide?",
                    keyPoints = listOf("Silt settles"),
                    evidenceQuote = "Aerial roots slow the tide, so silt settles and the shoreline grows seaward.",
                    choices = listOf("Silt", "Sugar", "Crabs", "Peat"),
                    correctIndex = 0,
                ),
            ),
        )
        val encoded = QuestionsPreviewActivity.encode(original)
        val decoded = QuestionSetJson.decode(encoded)
        assertEquals(original, decoded)
    }
}
