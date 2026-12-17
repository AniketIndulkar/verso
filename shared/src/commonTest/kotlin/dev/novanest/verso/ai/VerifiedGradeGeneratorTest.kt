package dev.novanest.verso.ai

import dev.novanest.verso.domain.AiSource
import dev.novanest.verso.domain.Question
import dev.novanest.verso.domain.QuestionType
import dev.novanest.verso.domain.readContractsFile
import dev.novanest.verso.domain.readPassage
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class VerifiedGradeGeneratorTest {
    private val passage = readPassage()
    private val validGrade = readContractsFile("fixtures/grade.valid.json")
    private val question = Question(
        id = "q1",
        type = QuestionType.RECALL,
        question = "What do aerial roots do to the tide?",
        keyPoints = listOf(
            "Aerial roots slow the tide",
            "Silt settles",
            "The shoreline grows seaward",
        ),
        evidenceQuote = "Aerial roots slow the tide, so silt settles and the shoreline grows seaward.",
        choices = listOf("Slow it", "Raise it", "Ignore it", "Freeze it"),
        correctIndex = 0,
    )

    @Test
    fun acceptsValidGradeOnFirstAttempt() = runBlocking {
        var calls = 0
        val result = VerifiedGradeGenerator.grade(
            passage = passage,
            question = question,
            answer = "Aerial roots slow the tide so silt settles",
            source = AiSource.ON_DEVICE,
        ) {
            calls += 1
            validGrade
        }
        val ok = assertIs<AiResult.Ok<*>>(result)
        assertEquals(1, calls)
        assertEquals(AiSource.ON_DEVICE, ok.source)
    }

    @Test
    fun retriesOnceAfterInvalidJson() = runBlocking {
        var calls = 0
        val result = VerifiedGradeGenerator.grade(
            passage = passage,
            question = question,
            answer = "roots slow the tide",
            source = AiSource.ON_DEVICE,
        ) {
            calls += 1
            if (calls == 1) "{not-json" else validGrade
        }
        assertIs<AiResult.Ok<*>>(result)
        assertEquals(2, calls)
    }

    @Test
    fun failsAfterRetryStillInvalid() = runBlocking {
        var calls = 0
        val result = VerifiedGradeGenerator.grade(
            passage = passage,
            question = question,
            answer = "roots",
            source = AiSource.ON_DEVICE,
        ) {
            calls += 1
            "{bad"
        }
        val err = assertIs<AiResult.Err>(result)
        assertEquals(2, calls)
        assertTrue(err.message.contains("verify", ignoreCase = true))
    }

    @Test
    fun choiceAndDontKnowStayLocal() {
        val correct = VerifiedGradeGenerator.localChoiceGrade(question, 0)
        assertEquals(2, correct.score)
        val wrong = VerifiedGradeGenerator.localChoiceGrade(question, 1)
        assertEquals(0, wrong.score)
        val skip = VerifiedGradeGenerator.localDontKnowGrade(question)
        assertEquals(0, skip.score)
        assertEquals(question.keyPoints, skip.missed)
    }
}
