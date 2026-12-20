package dev.novanest.verso.data

import dev.novanest.verso.domain.Capture
import dev.novanest.verso.domain.CaptureState
import dev.novanest.verso.domain.Passage
import dev.novanest.verso.domain.SourceType
import dev.novanest.verso.domain.SyncState
import dev.novanest.verso.domain.TextMetrics
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CaptureRepository(
    private val database: VersoDatabase,
    private val clock: () -> Long = { defaultClock() },
) {
    private val dao = database.captureDao()

    fun observeCaptures(): Flow<List<Capture>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    suspend fun getCapture(id: String): Capture? = dao.getById(id)?.toDomain()

    suspend fun listAll(): List<Capture> = dao.getAll().map { it.toDomain() }

    suspend fun passagesFor(captureId: String): List<Passage> =
        dao.passagesForCapture(captureId).map { it.toDomain() }

    suspend fun markSyncState(id: String, syncState: SyncState) {
        val current = dao.getById(id) ?: return
        dao.upsert(current.copy(syncState = syncState.name))
    }

    suspend fun applyRemoteCapture(remote: Capture) {
        val synced = remote.copy(syncState = SyncState.SYNCED)
        val existingPassages = dao.passagesForCapture(remote.id)
        if (existingPassages.isEmpty()) {
            val excerpt = remote.text
            val passage = Passage(
                id = newId(),
                captureId = remote.id,
                text = excerpt,
                sectionIdx = null,
                wordCount = TextMetrics.wordCount(excerpt),
            )
            dao.upsertCaptureWithPassage(synced.toEntity(), passage.toEntity())
        } else {
            dao.upsert(synced.toEntity())
        }
    }

    suspend fun saveCapture(
        text: String,
        sourceType: SourceType,
        title: String? = null,
        url: String? = null,
        passageText: String = text,
        sectionIdx: Int? = null,
        state: CaptureState = CaptureState.NEW,
    ): Capture {
        val now = clock()
        val capture = Capture(
            id = newId(),
            text = text,
            title = title,
            url = url,
            sourceType = sourceType,
            state = state,
            createdAt = now,
            updatedAt = now,
            syncState = SyncState.LOCAL_ONLY,
        )
        val excerpt = passageText.ifBlank { text }
        val passage = Passage(
            id = newId(),
            captureId = capture.id,
            text = excerpt,
            sectionIdx = sectionIdx,
            wordCount = TextMetrics.wordCount(excerpt),
        )
        dao.upsertCaptureWithPassage(capture.toEntity(), passage.toEntity())
        return capture
    }
}

internal expect fun defaultClock(): Long
