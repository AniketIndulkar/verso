package dev.novanest.verso.domain

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QuoteVerifierTest {
    private val passage = readPassage()

    @Test
    fun validQuestionQuotesAreVerbatimSpans() {
        val questions = parseQuestionSet("fixtures/questions.valid.json").questions
        questions.forEach { question ->
            assertTrue(
                QuoteVerifier.isVerbatim(passage, question.evidenceQuote),
                "quote for ${question.id} should appear in the passage",
            )
        }
    }

    @Test
    fun matchesIgnoreCaseWhitespaceAndCurlyQuotes() {
        val quote = "Aerial roots slow the tide, so silt settles and the shoreline grows seaward."
        assertTrue(QuoteVerifier.isVerbatim(passage, quote))
        assertTrue(
            QuoteVerifier.isVerbatim(
                passage,
                "  AERIAL   roots\nslow the tide, so silt settles  ",
            ),
        )
        assertTrue(
            QuoteVerifier.isVerbatim(
                passage,
                "Buried carbon doesn\u2019t stay buried once the trees are gone",
            ),
        )
    }

    @Test
    fun rejectsQuotesThatAreNotSubstrings() {
        assertFalse(
            QuoteVerifier.isVerbatim(
                passage,
                "Mangroves convert sunlight into sugar in the canopy",
            ),
        )
        assertFalse(QuoteVerifier.isVerbatim(passage, ""))
        assertFalse(QuoteVerifier.isVerbatim(passage, "   "))
    }
}
