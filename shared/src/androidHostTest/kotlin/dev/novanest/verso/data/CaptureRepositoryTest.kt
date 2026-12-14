package dev.novanest.verso.data

import dev.novanest.verso.domain.Capture
import dev.novanest.verso.domain.CaptureState
import dev.novanest.verso.domain.Passage
import dev.novanest.verso.domain.SourceType
import dev.novanest.verso.domain.SyncState
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Room host tests need the bundled SQLite JNI, which is not loaded in androidHostTest
 * on this CI image. Mapper round-trips cover the Capture/Passage persistence shape.
 */
class CaptureEntityMapperTest {
    @Test
    fun captureRoundTripPreservesFields() {
        val capture = Capture(
            id = "c-1",
            text = "Mangroves store carbon in peat soils.",
            title = "Mangroves",
            url = null,
            sourceType = SourceType.PROCESS_TEXT,
            state = CaptureState.NEW,
            createdAt = 100L,
            updatedAt = 200L,
            syncState = SyncState.LOCAL_ONLY,
        )
        assertEquals(capture, capture.toEntity().toDomain())
    }

    @Test
    fun passageRoundTripPreservesFields() {
        val passage = Passage(
            id = "p-1",
            captureId = "c-1",
            text = "Mangroves store carbon in peat soils.",
            sectionIdx = 0,
            wordCount = 6,
        )
        assertEquals(passage, passage.toEntity().toDomain())
    }
}
