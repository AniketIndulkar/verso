package dev.novanest.verso.sync

import dev.novanest.verso.domain.Capture
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

data class PairingCode(
    val code: String,
    val expiresAt: Long,
)

interface SyncBackend {
    val available: Boolean

    suspend fun currentUid(): String?

    suspend fun ensureAnonymousAccount(): String

    suspend fun createPairingCode(): PairingCode

    suspend fun pushCapture(capture: Capture)

    suspend fun pullCaptures(): List<Capture>

    fun observeRemoteCaptures(): Flow<List<Capture>>

    suspend fun deleteAll()
}

object UnavailableSyncBackend : SyncBackend {
    override val available: Boolean = false

    override suspend fun currentUid(): String? = null

    override suspend fun ensureAnonymousAccount(): String {
        error("Pairing needs your own Firebase project.")
    }

    override suspend fun createPairingCode(): PairingCode {
        error("Pairing needs your own Firebase project.")
    }

    override suspend fun pushCapture(capture: Capture) = Unit

    override suspend fun pullCaptures(): List<Capture> = emptyList()

    override fun observeRemoteCaptures(): Flow<List<Capture>> = emptyFlow()

    override suspend fun deleteAll() = Unit
}
