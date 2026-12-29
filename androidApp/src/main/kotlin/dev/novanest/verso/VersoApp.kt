package dev.novanest.verso

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.auth.FirebaseAuth
import dev.novanest.verso.ai.AndroidComprehensionAiFactory
import dev.novanest.verso.ai.AnswerInput
import dev.novanest.verso.ai.ComprehensionAi
import dev.novanest.verso.ai.FirebaseConfig
import dev.novanest.verso.data.CaptureRepository
import dev.novanest.verso.data.VersoDatabase
import dev.novanest.verso.data.createVersoDatabase
import dev.novanest.verso.sync.CaptureSyncEngine
import dev.novanest.verso.sync.FirebaseSyncBackend
import dev.novanest.verso.sync.SyncBackend
import dev.novanest.verso.sync.UnavailableSyncBackend
import dev.novanest.verso.ocr.MlKitOcrEngine
import dev.novanest.verso.tutor.LiveTutorVoice
import dev.novanest.verso.voice.MlKitAnswerInput
import dev.novanest.verso.ai.TutorVoice
import dev.novanest.verso.ai.UnavailableTutorVoice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class VersoApp : Application() {
    lateinit var database: VersoDatabase
        private set
    lateinit var captureRepository: CaptureRepository
        private set
    lateinit var comprehensionAi: ComprehensionAi
        private set
    lateinit var answerInput: AnswerInput
        private set
    lateinit var ocrEngine: MlKitOcrEngine
        private set
    lateinit var tutorVoice: TutorVoice
        private set
    lateinit var syncBackend: SyncBackend
        private set
    lateinit var syncEngine: CaptureSyncEngine
        private set
    var firebaseConfigured: Boolean = false
        private set
    var paired by mutableStateOf(false)
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var syncStarted = false

    override fun onCreate() {
        super.onCreate()
        instance = this
        database = createVersoDatabase(this)
        captureRepository = CaptureRepository(database)
        firebaseConfigured = FirebaseConfig.isPresent(this)
        comprehensionAi = AndroidComprehensionAiFactory.create(this)
        answerInput = MlKitAnswerInput(this)
        ocrEngine = MlKitOcrEngine()
        tutorVoice = if (firebaseConfigured) LiveTutorVoice(this) else UnavailableTutorVoice()
        syncBackend = if (firebaseConfigured) FirebaseSyncBackend() else UnavailableSyncBackend
        syncEngine = CaptureSyncEngine(captureRepository, syncBackend)
        if (firebaseConfigured) {
            FirebaseAuth.getInstance().addAuthStateListener {
                refreshPaired()
                if (paired) startCaptureSync()
            }
        }
        refreshPaired()
        if (paired) startCaptureSync()
    }

    fun refreshPaired() {
        paired = firebaseConfigured &&
            runCatching { FirebaseAuth.getInstance().currentUser != null }.getOrDefault(false)
    }

    fun requestCaptureSync() {
        if (!paired) return
        appScope.launch {
            runCatching { syncEngine.syncOnce() }
        }
    }

    fun startCaptureSync() {
        if (!paired || syncStarted) {
            requestCaptureSync()
            return
        }
        syncStarted = true
        appScope.launch {
            runCatching { syncEngine.syncOnce() }
            syncBackend.observeRemoteCaptures()
                .catch { syncStarted = false }
                .collect { remote ->
                    runCatching { syncEngine.applyRemoteSnapshot(remote) }
                }
        }
    }

    companion object {
        lateinit var instance: VersoApp
            private set
    }
}
