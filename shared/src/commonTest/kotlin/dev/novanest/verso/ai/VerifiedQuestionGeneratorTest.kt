package dev.novanest.verso.ai

import dev.novanest.verso.domain.AiSource
import dev.novanest.verso.domain.QuestionRules
import dev.novanest.verso.domain.readContractsFile
import dev.novanest.verso.domain.readPassage
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class VerifiedQuestionGeneratorTest {
    private val validJson = readContractsFile("fixtures/questions.valid.json")
    private val invalidJson = readContractsFile("fixtures/questions.invalid.json")
    private val passage = readPassage()

    @Test
    fun acceptsValidJsonOnFirstAttempt() = runBlocking {
        var calls = 0
        val result = VerifiedQuestionGenerator.generate(
            passage = passage,
            source = AiSource.ON_DEVICE,
        ) {
            calls += 1
            validJson
        }
        val ok = assertIs<AiResult.Ok<*>>(result)
        assertEquals(1, calls)
        assertEquals(AiSource.ON_DEVICE, ok.source)
        val set = ok.value as dev.novanest.verso.domain.QuestionSet
        assertTrue(QuestionRules.verify(set.questions, passage).isEmpty())
    }

    @Test
    fun retriesOnceAfterInvalidJson() = runBlocking {
        var calls = 0
        val result = VerifiedQuestionGenerator.generate(
            passage = passage,
            source = AiSource.ON_DEVICE,
        ) {
            calls += 1
            if (calls == 1) invalidJson else validJson
        }
        assertIs<AiResult.Ok<*>>(result)
        assertEquals(2, calls)
    }

    @Test
    fun failsAfterRetryStillInvalid() = runBlocking {
        var calls = 0
        val result = VerifiedQuestionGenerator.generate(
            passage = passage,
            source = AiSource.ON_DEVICE,
        ) {
            calls += 1
            invalidJson
        }
        val err = assertIs<AiResult.Err>(result)
        assertEquals(2, calls)
        assertTrue(err.message.contains("verify", ignoreCase = true))
    }
}
