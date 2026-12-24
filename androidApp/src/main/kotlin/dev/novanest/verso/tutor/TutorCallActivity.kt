package dev.novanest.verso.tutor

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import dev.novanest.verso.VersoApp
import dev.novanest.verso.ai.TutorCallJson
import dev.novanest.verso.ai.TutorCallLimits
import dev.novanest.verso.ai.TutorContext
import dev.novanest.verso.ai.TutorEvent
import dev.novanest.verso.ai.TutorSession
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
    private var session: TutorSession? = null
    private var collectJob: Job? = null
    private var pendingStart: (() -> Unit)? = null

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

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
                    onMinimise = { finishCall() },
                    onToggleMute = {
                        val next = !uiState.muted
                        uiState = uiState.copy(muted = next)
                        session?.setMuted(next)
                    },
                    onToggleSpeaker = {
                        val next = !uiState.speakerOn
                        uiState = uiState.copy(speakerOn = next)
                        session?.setSpeaker(next)
                    },
                    onEnd = { finishCall() },
                )
            }
        }

        ensureMicThen { startCall(tutorContext, mode) }
    }

    override fun onDestroy() {
        collectJob?.cancel()
        val current = session
        session = null
        if (current != null) {
            lifecycleScope.launch { current.end() }
        }
        super.onDestroy()
    }

    private fun ensureMicThen(block: () -> Unit) {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED -> block()
            else -> {
                pendingStart = block
                micPermission.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    private fun startCall(tutorContext: TutorContext, mode: TutorMode) {
        lifecycleScope.launch {
            try {
                val started = VersoApp.instance.tutorVoice.start(
                    ctx = tutorContext,
                    mode = mode,
                    capSeconds = TutorCallLimits.DEFAULT_CAP_SECONDS,
                )
                session = started
                collectJob = launch {
                    started.events.collect { event ->
                        when (event) {
                            TutorEvent.Connecting -> {
                                uiState = uiState.copy(connecting = true, statusMessage = "Connecting…")
                            }
                            TutorEvent.Connected -> {
                                uiState = uiState.copy(
                                    connecting = false,
                                    statusMessage = "The tutor will speak first.",
                                )
                            }
                            is TutorEvent.Transcript -> {
                                uiState = uiState.copy(transcript = event.turns, interrupted = false)
                            }
                            TutorEvent.Interrupted -> {
                                uiState = uiState.copy(interrupted = true)
                            }
                            is TutorEvent.RemainingSeconds -> {
                                uiState = uiState.copy(remainingSeconds = event.seconds)
                            }
                            TutorEvent.WrapUp -> {
                                uiState = uiState.copy(statusMessage = "About a minute left")
                            }
                            is TutorEvent.Ended -> {
                                uiState = uiState.copy(
                                    ended = true,
                                    connecting = false,
                                    transcript = event.transcript,
                                    statusMessage = "Call ended",
                                )
                            }
                            is TutorEvent.Failed -> {
                                uiState = uiState.copy(
                                    connecting = false,
                                    ended = true,
                                    statusMessage = event.message,
                                )
                            }
                        }
                    }
                }
            } catch (error: Exception) {
                uiState = uiState.copy(
                    connecting = false,
                    ended = true,
                    statusMessage = error.message ?: "Could not start the tutor call",
                )
            }
        }
    }

    private fun finishCall() {
        lifecycleScope.launch {
            session?.end()
            session = null
            finish()
        }
    }

    companion object {
        const val EXTRA_PAYLOAD = "tutor_call_payload"

        private fun modeLabel(mode: TutorMode): String = when (mode) {
            TutorMode.EXPLAIN_MISSED -> "Explaining what you missed"
            TutorMode.EXPLAIN_PARAGRAPH -> "Explaining this passage"
            TutorMode.VOICE_QUIZ -> "Voice quiz"
            TutorMode.RECALL_CALL -> "Recall call"
        }
    }
}
