package dev.novanest.verso.data

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import dev.novanest.verso.domain.Capture
import dev.novanest.verso.domain.CaptureState
import dev.novanest.verso.domain.Passage
import dev.novanest.verso.domain.SourceType
import dev.novanest.verso.domain.SyncState

@Entity(tableName = "captures")
data class CaptureEntity(
    @PrimaryKey val id: String,
    val text: String,
    val title: String?,
    val url: String?,
    val sourceType: String,
    val state: String,
    val createdAt: Long,
    val updatedAt: Long,
    val syncState: String,
)

@Entity(
    tableName = "passages",
    foreignKeys = [
        ForeignKey(
            entity = CaptureEntity::class,
            parentColumns = ["id"],
            childColumns = ["captureId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("captureId")],
)
data class PassageEntity(
    @PrimaryKey val id: String,
    val captureId: String,
    val text: String,
    val sectionIdx: Int?,
    val wordCount: Int,
)

fun CaptureEntity.toDomain(): Capture = Capture(
    id = id,
    text = text,
    title = title,
    url = url,
    sourceType = SourceType.valueOf(sourceType),
    state = CaptureState.valueOf(state),
    createdAt = createdAt,
    updatedAt = updatedAt,
    syncState = SyncState.valueOf(syncState),
)

fun Capture.toEntity(): CaptureEntity = CaptureEntity(
    id = id,
    text = text,
    title = title,
    url = url,
    sourceType = sourceType.name,
    state = state.name,
    createdAt = createdAt,
    updatedAt = updatedAt,
    syncState = syncState.name,
)

fun PassageEntity.toDomain(): Passage = Passage(
    id = id,
    captureId = captureId,
    text = text,
    sectionIdx = sectionIdx,
    wordCount = wordCount,
)

fun Passage.toEntity(): PassageEntity = PassageEntity(
    id = id,
    captureId = captureId,
    text = text,
    sectionIdx = sectionIdx,
    wordCount = wordCount,
)
