package dev.novanest.verso

import android.app.Application
import dev.novanest.verso.data.CaptureRepository
import dev.novanest.verso.data.VersoDatabase
import dev.novanest.verso.data.createVersoDatabase

class VersoApp : Application() {
    lateinit var database: VersoDatabase
        private set
    lateinit var captureRepository: CaptureRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        database = createVersoDatabase(this)
        captureRepository = CaptureRepository(database)
    }

    companion object {
        lateinit var instance: VersoApp
            private set
    }
}
