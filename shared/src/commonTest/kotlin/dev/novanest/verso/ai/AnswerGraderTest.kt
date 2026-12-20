package dev.novanest.verso.ai

import dev.novanest.verso.domain.AiSource
import dev.novanest.verso.domain.Answer
import dev.novanest.verso.domain.Grade
import dev.novanest.verso.domain.Question
import dev.novanest.verso.domain.QuestionType
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class AnswerGraderTest {
    private val question = Question(
        id = "q1",
        type = QuestionType.RECALL,
        question = "Where do neurons sit?",
        keyPoints = listOf("In the arms"),
        evidenceQuote = "Most of an octopus neurons sit in its arms.",
        choices = listOf("arms", "brain", "eyes", "skin"),
        correctIndex = 0,
    )

    @Test
    fun choiceSkipsAi() = runBlocking {
        var aiCalls = 0
        val result = AnswerGrader.grade(
            passage = "Most of an octopus neurons sit in its arms.",
            question = question,
            answer = Answer(questionId = "q1", text = null, choiceIndex = 0),
            source = AiSource.ON_DEVICE,
        ) { _, _, _ ->
            aiCalls += 1
            AiResult.Err("should not call")
        }
        assertIs<AiResult.Ok<*>>(result)
        assertEquals(0, aiCalls)
        assertEquals(2, (result as AiResult.Ok<*>).value.let { (it as Grade).score })
    }

    @Test
    fun dontKnowSkipsAi() = runBlocking {
        var aiCalls = 0
        val result = AnswerGrader.grade(
            passage = "passage",
            question = question,
            answer = Answer(questionId = "q1", text = null, dontKnow = true),
            source = AiSource.ON_DEVICE,
        ) { _, _, _ ->
            aiCalls += 1
            AiResult.Err("should not call")
        }
        assertIs<AiResult.Ok<*>>(result)
        assertEquals(0, aiCalls)
        assertEquals(0, (result as AiResult.Ok<*>).value.let { (it as Grade).score })
    }

    @Test
    fun voiceCallsAi() = runBlocking {
        var aiCalls = 0
        val result = AnswerGrader.grade(
            passage = "Most of an octopus neurons sit in its arms.",
            question = question,
            answer = Answer(questionId = "q1", text = "in the arms"),
            source = AiSource.ON_DEVICE,
        ) { _, _, text ->
            aiCalls += 1
            assertTrue(text.contains("arms"))
            AiResult.Ok(
                Grade(
                    score = 3,
                    hit = listOf("In the arms"),
                    missed = emptyList(),
                    contradiction = false,
                    evidenceQuote = question.evidenceQuote,
                    feedback = "Yes.",
                ),
                AiSource.ON_DEVICE,
            )
        }
        assertIs<AiResult.Ok<*>>(result)
        assertEquals(1, aiCalls)
    }
}
