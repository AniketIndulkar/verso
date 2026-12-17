package dev.novanest.verso

import android.app.Application
import dev.novanest.verso.ai.AndroidComprehensionAiFactory
import dev.novanest.verso.ai.AnswerInput
import dev.novanest.verso.ai.ComprehensionAi
import dev.novanest.verso.ai.FirebaseConfig
import dev.novanest.verso.data.CaptureRepository
import dev.novanest.verso.data.VersoDatabase
import dev.novanest.verso.data.createVersoDatabase
import dev.novanest.verso.voice.MlKitAnswerInput

class VersoApp : Application() {
    lateinit var database: VersoDatabase
        private set
    lateinit var captureRepository: CaptureRepository
        private set
    lateinit var comprehensionAi: ComprehensionAi
        private set
    lateinit var answerInput: AnswerInput
        private set
    var firebaseConfigured: Boolean = false
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        database = createVersoDatabase(this)
        captureRepository = CaptureRepository(database)
        firebaseConfigured = FirebaseConfig.isPresent(this)
        comprehensionAi = AndroidComprehensionAiFactory.create(this)
        answerInput = MlKitAnswerInput(this)
    }

    companion object {
        lateinit var instance: VersoApp
            private set
    }
}
