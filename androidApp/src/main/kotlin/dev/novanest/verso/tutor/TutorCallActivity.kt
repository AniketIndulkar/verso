package dev.novanest.verso.tutor

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import dev.novanest.verso.ai.TutorCallJson
import dev.novanest.verso.ai.TutorCallLimits
import dev.novanest.verso.ai.TutorContext
import dev.novanest.verso.domain.TutorMode
import dev.novanest.verso.ui.TutorCallScreen
import dev.novanest.verso.ui.TutorCallUiState
import dev.novanest.verso.ui.VersoTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class TutorCallActivity : ComponentActivity() {
    private var uiState by mutableStateOf(
        TutorCallUiState(passage = "", connecting = true),
    )
    private var service: TutorCallService? = null
    private var collectJob: Job? = null
    private var pendingStart: (() -> Unit)? = null
    private var bound = false

    private val micPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            pendingStart?.invoke()
        } else {
            uiState = uiState.copy(
                connecting = false,
                ended = true,
                statusMessage = "Microphone permission is required for tutor calls",
            )
        }
        pendingStart = null
    }

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ ->
        pendingStart?.invoke()
        pendingStart = null
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val local = binder as? TutorCallService.LocalBinder ?: return
            val boundService = local.service()
            service = boundService
            collectJob?.cancel()
            collectJob = lifecycleScope.launch {
                boundService.state.collect { runtime ->
                    uiState = uiState.copy(
                        passage = runtime.passage.ifBlank { uiState.passage },
                        modeLabel = modeLabel(runtime.mode),
                        remainingSeconds = runtime.remainingSeconds,
                        transcript = runtime.transcript,
                        muted = runtime.muted,
                        speakerOn = runtime.speakerOn,
                        connecting = runtime.connecting,
                        ended = runtime.ended,
                        statusMessage = runtime.statusMessage,
                        interrupted = runtime.interrupted,
                    )
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val attach = intent.getBooleanExtra(EXTRA_ATTACH, false)
        val payload = intent.getStringExtra(EXTRA_PAYLOAD).orEmpty()
        val decoded = runCatching { TutorCallJson.decode(payload) }.getOrNull()
        val tutorContext = decoded?.first ?: TutorContext(title = "", passage = "")
        val mode = decoded?.second ?: TutorMode.EXPLAIN_MISSED
        uiState = TutorCallUiState(
            passage = tutorContext.passage,
            modeLabel = modeLabel(mode),
            remainingSeconds = TutorCallLimits.DEFAULT_CAP_SECONDS,
        )

        setContent {
            VersoTheme {
                TutorCallScreen(
                    state = uiState,
                    onMinimise = { finish() },
                    onToggleMute = {
                        val next = !uiState.muted
                        uiState = uiState.copy(muted = next)
                        service?.setMuted(next)
                    },
                    onToggleSpeaker = {
                        val next = !uiState.speakerOn
                        uiState = uiState.copy(speakerOn = next)
                        service?.setSpeaker(next)
                    },
                    onEnd = { endAndClose() },
                )
            }
        }

        if (attach || payload.isBlank()) {
            bindToCall()
        } else {
            ensureMicThen {
                TutorCallService.start(this, payload)
                bindToCall()
            }
        }
    }

    override fun onDestroy() {
        collectJob?.cancel()
        if (bound) {
            unbindService(connection)
            bound = false
        }
        super.onDestroy()
    }

    private fun ensureMicThen(block: () -> Unit) {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED -> ensureNotificationsThen(block)
            else -> {
                pendingStart = { ensureNotificationsThen(block) }
                micPermission.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    private fun ensureNotificationsThen(block: () -> Unit) {
        if (Build.VERSION.SDK_INT < 33) {
            block()
            return
        }
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED -> block()
            else -> {
                pendingStart = block
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun bindToCall() {
        bound = bindService(
            Intent(this, TutorCallService::class.java),
            connection,
            BIND_AUTO_CREATE,
        )
    }

    private fun endAndClose() {
        lifecycleScope.launch {
            service?.endCall()
            finish()
        }
    }

    companion object {
        const val EXTRA_PAYLOAD = "tutor_call_payload"
        const val EXTRA_ATTACH = "tutor_call_attach"

        fun modeLabel(mode: TutorMode): String = when (mode) {
            TutorMode.EXPLAIN_MISSED -> "Explaining what you missed"
            TutorMode.EXPLAIN_PARAGRAPH -> "Explaining this passage"
            TutorMode.VOICE_QUIZ -> "Voice quiz"
            TutorMode.RECALL_CALL -> "Recall call"
        }
    }
}
