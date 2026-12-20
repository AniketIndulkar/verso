package dev.novanest.verso.sync

import dev.novanest.verso.data.CaptureRepository
import dev.novanest.verso.domain.Capture
import dev.novanest.verso.domain.SyncState

/**
 * Offline-first capture sync. Last write wins on [Capture.updatedAt].
 * Client ids are the capture UUIDs already stored locally.
 */
class CaptureSyncEngine(
    private val repository: CaptureRepository,
    private val backend: SyncBackend,
) {
    val available: Boolean get() = backend.available

    suspend fun isPaired(): Boolean = backend.available && backend.currentUid() != null

    suspend fun startPairing(): PairingCode {
        backend.ensureAnonymousAccount()
        return backend.createPairingCode()
    }

    suspend fun syncOnce() {
        if (!isPaired()) return
        val remote = backend.pullCaptures().associateBy { it.id }
        val local = repository.listAll()
        val localById = local.associateBy { it.id }

        for (capture in local) {
            val other = remote[capture.id]
            if (other == null || capture.updatedAt >= other.updatedAt) {
                backend.pushCapture(capture.copy(syncState = SyncState.SYNCED))
                repository.markSyncState(capture.id, SyncState.SYNCED)
            } else {
                repository.applyRemoteCapture(other)
            }
        }
        for (incoming in remote.values) {
            if (incoming.id !in localById) {
                repository.applyRemoteCapture(incoming)
            }
        }
    }

    suspend fun applyRemoteSnapshot(captures: List<Capture>) {
        if (!isPaired()) return
        for (incoming in captures) {
            val local = repository.getCapture(incoming.id)
            if (local == null || incoming.updatedAt > local.updatedAt) {
                repository.applyRemoteCapture(incoming)
            }
        }
    }
}
