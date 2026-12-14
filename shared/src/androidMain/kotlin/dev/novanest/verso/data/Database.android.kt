package dev.novanest.verso.data

import android.content.Context
import androidx.room3.Room

fun versoDatabaseBuilder(context: Context): androidx.room3.RoomDatabase.Builder<VersoDatabase> {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath("verso.db")
    return Room.databaseBuilder<VersoDatabase>(
        context = appContext,
        name = dbFile.absolutePath,
    )
}

fun createVersoDatabase(context: Context): VersoDatabase {
    return buildVersoDatabase(versoDatabaseBuilder(context))
}
