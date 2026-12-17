package dev.novanest.verso.ai

import dev.novanest.verso.domain.QuestionRules
import dev.novanest.verso.domain.QuestionType
import dev.novanest.verso.domain.readPassage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class QuestionSetParserTest {
    @Test
    fun parsesValidFixtureJson() {
        val raw = readContractsSibling("fixtures/questions.valid.json")
        val set = QuestionSetParser.parse(raw)
        assertEquals(3, set.questions.size)
        assertEquals(QuestionType.RECALL, set.questions[0].type)
        assertEquals(QuestionType.INFERENCE, set.questions[1].type)
        assertEquals(QuestionType.MAIN_IDEA, set.questions[2].type)
        assertTrue(QuestionRules.verify(set.questions, readPassage()).isEmpty())
    }

    @Test
    fun stripsMarkdownFence() {
        val body = readContractsSibling("fixtures/questions.valid.json")
        val fenced = "```json\n$body\n```"
        val set = QuestionSetParser.parse(fenced)
        assertEquals(3, set.questions.size)
    }
}

private fun readContractsSibling(relativePath: String): String =
    dev.novanest.verso.domain.readContractsFile(relativePath)
