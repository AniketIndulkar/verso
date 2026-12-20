package dev.novanest.verso.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CaptureDao {
    @Query("SELECT * FROM captures ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CaptureEntity>>

    @Query("SELECT * FROM captures WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CaptureEntity?

    @Query("SELECT * FROM captures ORDER BY createdAt DESC")
    suspend fun getAll(): List<CaptureEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(capture: CaptureEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPassage(passage: PassageEntity)

    @Query("SELECT * FROM passages WHERE captureId = :captureId ORDER BY sectionIdx ASC")
    suspend fun passagesForCapture(captureId: String): List<PassageEntity>

    @Transaction
    suspend fun upsertCaptureWithPassage(capture: CaptureEntity, passage: PassageEntity) {
        upsert(capture)
        upsertPassage(passage)
    }
}
