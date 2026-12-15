package dev.novanest.verso.data

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

@Database(
    entities = [CaptureEntity::class, PassageEntity::class],
    version = 1,
)
@ConstructedBy(VersoDatabaseConstructor::class)
abstract class VersoDatabase : RoomDatabase() {
    abstract fun captureDao(): CaptureDao
}

@Suppress("KotlinNoActualForExpect")
expect object VersoDatabaseConstructor : RoomDatabaseConstructor<VersoDatabase> {
    override fun initialize(): VersoDatabase
}

fun buildVersoDatabase(builder: RoomDatabase.Builder<VersoDatabase>): VersoDatabase {
    return builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}
