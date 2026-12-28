package dev.novanest.verso.ai

import dev.novanest.verso.domain.Grade
import dev.novanest.verso.domain.Question
import dev.novanest.verso.domain.QuestionType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TutorContextBuilderTest {
    @Test
    fun explainMissedKeepsQuizAnswersAndMissedPoints() {
        val item = TutorContextBuilder.quizItem(
            question = Question(
                id = "q1",
                type = QuestionType.RECALL,
                question = "What settles?",
                keyPoints = listOf("Silt settles"),
                evidenceQuote = "silt settles",
                choices = listOf("Silt", "Sand"),
                correctIndex = 0,
            ),
            answer = "Sand",
            grade = Grade(
                score = 1,
                hit = emptyList(),
                missed = listOf("Silt settles"),
                contradiction = false,
                evidenceQuote = "silt settles",
                feedback = "Missed the key point.",
            ),
        )
        val ctx = TutorContextBuilder.explainMissed(
            title = "Mangroves",
            passage = "Aerial roots slow the tide, so silt settles.",
            quiz = listOf(item),
        )
        assertEquals("Mangroves", ctx.title)
        assertEquals(1, ctx.quiz.size)
        assertEquals(listOf("Silt settles"), ctx.missedPoints)
        assertEquals("Sand", ctx.quiz.single().answer)
    }

    @Test
    fun explainParagraphClipsAndDropsQuiz() {
        val paragraph = (1..720).joinToString(" ") { "word$it" }
        val ctx = TutorContextBuilder.explainParagraph("Reef", paragraph)
        assertEquals(700, ctx.passage.split(" ").size)
        assertTrue(ctx.quiz.isEmpty())
        assertTrue(ctx.missedPoints.isEmpty())
        assertFalse(ctx.passage.contains("word701"))
    }

    @Test
    fun dailyCapBlocksWhenFifteenMinutesAreUsed() {
        assertTrue(TutorDailyCap.canStart(899))
        assertFalse(TutorDailyCap.canStart(900))
        assertEquals(60, TutorDailyCap.callCapSeconds(usedSeconds = 840, requestedCapSeconds = 300))
        assertEquals(0, TutorDailyCap.callCapSeconds(usedSeconds = 900))
        assertEquals(905, TutorDailyCap.addUsed(900, 5))
    }

    @Test
    fun silenceWatchExpiresAfterThirtySeconds() {
        val watch = SilenceWatch()
        watch.markActivity(1_000)
        assertFalse(watch.expired(30_999))
        assertTrue(watch.expired(31_000))
        watch.markActivity(31_000)
        assertFalse(watch.expired(40_000))
    }
}
