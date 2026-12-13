package dev.novanest.verso.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ContractModelsTest {
    @Test
    fun captureFixtureMapsToDomainModel() {
        val capture = parseCapture("fixtures/capture.valid.json")
        assertEquals("c-1", capture.id)
        assertEquals(SourceType.PROCESS_TEXT, capture.sourceType)
        assertEquals(CaptureState.NEW, capture.state)
        assertEquals(SyncState.LOCAL_ONLY, capture.syncState)
        assertTrue(capture.text.contains("mangrove", ignoreCase = true))
    }

    @Test
    fun callCardFixtureMapsToDomainModel() {
        val card = parseLearnCard("fixtures/call-card.valid.json")
        assertEquals(3, card.gotIt.size)
        assertTrue(card.stillFuzzy.isNotEmpty())
        assertTrue(QuoteVerifier.isVerbatim(readPassage(), card.keyQuote))
    }
}
