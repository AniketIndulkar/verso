package dev.novanest.verso.data

import androidx.room3.Room
import androidx.room3.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

fun versoDatabaseBuilder(): RoomDatabase.Builder<VersoDatabase> {
    val dbFilePath = documentDirectory() + "/verso.db"
    return Room.databaseBuilder<VersoDatabase>(
        name = dbFilePath,
    )
}

fun createVersoDatabase(): VersoDatabase {
    return buildVersoDatabase(versoDatabaseBuilder())
}

@OptIn(ExperimentalForeignApi::class)
private fun documentDirectory(): String {
    val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    return requireNotNull(documentDirectory?.path)
}
