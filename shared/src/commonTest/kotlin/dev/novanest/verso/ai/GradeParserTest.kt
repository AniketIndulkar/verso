package dev.novanest.verso.ai

import dev.novanest.verso.domain.readContractsFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class GradeParserTest {
    @Test
    fun parsesValidGradeFixture() {
        val raw = readContractsFile("fixtures/grade.valid.json")
        val grade = GradeParser.parse(raw)
        assertEquals(2, grade.score)
        assertEquals(2, grade.hit.size)
        assertEquals(1, grade.missed.size)
        assertFalse(grade.contradiction)
        assertEquals(
            "Aerial roots slow the tide, so silt settles and the shoreline grows seaward.",
            grade.evidenceQuote,
        )
    }

    @Test
    fun stripsMarkdownFence() {
        val raw = """
            ```json
            {"score":1,"hit":["A"],"missed":["B"],"contradiction":false,"evidence_quote":"quote","feedback":"ok"}
            ```
        """.trimIndent()
        val grade = GradeParser.parse(raw)
        assertEquals(1, grade.score)
        assertEquals(listOf("A"), grade.hit)
    }
}
