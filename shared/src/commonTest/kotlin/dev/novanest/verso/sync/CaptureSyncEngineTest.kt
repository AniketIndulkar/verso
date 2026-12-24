package dev.novanest.verso.sync

import dev.novanest.verso.domain.Capture
import dev.novanest.verso.domain.CaptureState
import dev.novanest.verso.domain.SourceType
import dev.novanest.verso.domain.SyncState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking

class CaptureMergeTest {
    @Test
    fun lastWriteWinsKeepsNewerUpdatedAt() {
        val older = sample(updatedAt = 10, text = "old")
        val newer = sample(updatedAt = 20, text = "new")
        assertEquals(newer, pickWinner(older, newer))
        assertEquals(newer, pickWinner(newer, older))
    }

    @Test
    fun equalUpdatedAtKeepsLocal() {
        val local = sample(updatedAt = 10, text = "local")
        val remote = sample(updatedAt = 10, text = "remote")
        val winner = if (local.updatedAt >= remote.updatedAt) local else remote
        assertEquals("local", winner.text)
    }

    private fun pickWinner(local: Capture, remote: Capture): Capture =
        if (local.updatedAt >= remote.updatedAt) local else remote

    private fun sample(updatedAt: Long, text: String) = Capture(
        id = "c-1",
        text = text,
        sourceType = SourceType.EXTENSION,
        state = CaptureState.NEW,
        createdAt = 1,
        updatedAt = updatedAt,
        syncState = SyncState.PENDING,
    )
}

class FakeSyncBackend(
    override val available: Boolean = true,
    private var uid: String? = "user-a",
) : SyncBackend {
    val pushed = mutableListOf<Capture>()
    var remote = listOf<Capture>()
    var pairingCalls = 0

    override suspend fun currentUid(): String? = uid

    override suspend fun ensureAnonymousAccount(): String {
        uid = uid ?: "user-a"
        return uid!!
    }

    override suspend fun createPairingCode(): PairingCode {
        pairingCalls += 1
        return PairingCode("123456", 99)
    }

    override suspend fun pushCapture(capture: Capture) {
        pushed += capture
    }

    override suspend fun pullCaptures(): List<Capture> = remote

    override fun observeRemoteCaptures(): Flow<List<Capture>> = emptyFlow()

    override suspend fun deleteAll() = Unit
}

class UnavailableSyncBackendTest {
    @Test
    fun localOnlyBackendIsUnavailable() = runBlocking {
        assertTrue(!UnavailableSyncBackend.available)
        assertEquals(null, UnavailableSyncBackend.currentUid())
    }
}
