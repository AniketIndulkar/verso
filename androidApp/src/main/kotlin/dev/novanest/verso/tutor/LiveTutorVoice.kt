package dev.novanest.verso.tutor

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.core.content.ContextCompat
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveAudioConversationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.realtimeInputConfig
import dev.novanest.verso.ai.FailedTutorSession
import dev.novanest.verso.ai.TranscriptMerger
import dev.novanest.verso.ai.SilenceWatch
import dev.novanest.verso.ai.TutorAvailability
import dev.novanest.verso.ai.TutorCallLimits
import dev.novanest.verso.ai.TutorContext
import dev.novanest.verso.ai.TutorDailyCap
import dev.novanest.verso.ai.TutorEvent
import dev.novanest.verso.ai.TutorPrompt
import dev.novanest.verso.ai.TutorSession
import dev.novanest.verso.ai.TutorTranscriptTurn
import dev.novanest.verso.ai.TutorVoice
import dev.novanest.verso.domain.TutorMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Gemini Live API tutor via Firebase AI Logic.
 * Audio is streamed for the call and is never written to disk.
 */
@OptIn(PublicPreviewAPI::class)
class LiveTutorVoice(
    context: Context,
) : TutorVoice {
    private val appContext = context.applicationContext
    private val availabilityState = MutableStateFlow(currentAvailability())
    override val availability: Flow<TutorAvailability> = availabilityState.asStateFlow()

    override suspend fun start(
        ctx: TutorContext,
        mode: TutorMode,
        capSeconds: Int,
    ): TutorSession {
        refreshAvailability()
        if (!hasNetwork(appContext)) {
            return FailedTutorSession("Tutor calls need a network connection")
        }
        val used = TutorDailyUsageStore.usedSeconds(appContext)
        val remainingCap = TutorDailyCap.callCapSeconds(
            usedSeconds = used,
            requestedCapSeconds = capSeconds,
        )
        if (remainingCap <= 0) {
            return FailedTutorSession("Daily tutor time is used up")
        }
        val session = LiveTutorSession(appContext, ctx, mode, remainingCap)
        session.begin()
        return session
    }

    fun refreshAvailability() {
        availabilityState.value = currentAvailability()
    }

    private fun currentAvailability(): TutorAvailability {
        val micGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (!micGranted) return TutorAvailability.NeedsMic
        if (!hasNetwork(appContext)) return TutorAvailability.Offline
        if (!TutorConsentStore.isRemembered(appContext)) return TutorAvailability.NeedsConsent
        val used = TutorDailyUsageStore.usedLocal(appContext)
        if (!TutorDailyCap.canStart(used)) return TutorAvailability.DailyCapReached
        return TutorAvailability.Ready
    }
}

@OptIn(PublicPreviewAPI::class)
private class LiveTutorSession(
    private val context: Context,
    private val tutorContext: TutorContext,
    private val mode: TutorMode,
    private val capSeconds: Int,
) : TutorSession {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val eventsFlow = MutableSharedFlow<TutorEvent>(extraBufferCapacity = 32, replay = 1)
    override val events: Flow<TutorEvent> = eventsFlow.asSharedFlow()

    private val mutex = Mutex()
    private var liveSession: LiveSession? = null
    private var conversationJob: Job? = null
    private var timerJob: Job? = null
    private var silenceJob: Job? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var transcript: List<TutorTranscriptTurn> = emptyList()
    private var muted = false
    private var speakerOn = true
    private var ended = false
    private var wrapUpSent = false
    private var lastTutorAt = 0L
    private val silenceWatch = SilenceWatch()
    private val audioManager = context.getSystemService(AudioManager::class.java)

    fun begin() {
        eventsFlow.tryEmit(TutorEvent.Connecting)
        conversationJob = scope.launch {
            try {
                applyAudioRoute()
                val session = connectWithFallback()
                liveSession = session
                eventsFlow.tryEmit(TutorEvent.Connected)
                silenceWatch.markActivity(System.currentTimeMillis())
                startTimer()
                startSilenceWatch()
                watchNetwork()
                val conversation = liveAudioConversationConfig {
                    enableInterruptions = true
                    transcriptHandler = { input, output ->
                        scope.launch { onTranscript(input?.text, output?.text) }
                    }
                    goAwayHandler = {
                        scope.launch { finish("server_going_away") }
                    }
                }
                session.send(
                    "Begin the call now. Greet the learner in one short sentence and ask what felt unclear.",
                    turnComplete = true,
                )
                session.startAudioConversation(conversation)
            } catch (error: Exception) {
                eventsFlow.tryEmit(TutorEvent.Failed(error.message ?: "Could not start the tutor call"))
                finish("error")
            }
        }
    }

    override fun setMuted(muted: Boolean) {
        this.muted = muted
        audioManager.isMicrophoneMute = muted
    }

    override fun setSpeaker(enabled: Boolean) {
        speakerOn = enabled
        applyAudioRoute()
    }

    override suspend fun end() {
        finish("user_ended")
    }

    private suspend fun connectWithFallback(): LiveSession {
        val prompt = TutorPrompt.build(
            ctx = tutorContext,
            mode = mode,
            capMinutes = (capSeconds + 59) / 60,
        )
        return try {
            connectModel(TutorCallLimits.LIVE_MODEL_PRIMARY, prompt)
        } catch (primary: Exception) {
            try {
                connectModel(TutorCallLimits.LIVE_MODEL_FALLBACK, prompt)
            } catch (_: Exception) {
                throw primary
            }
        }
    }

    private suspend fun connectModel(modelName: String, prompt: String): LiveSession {
        val liveModel = Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
            modelName = modelName,
            systemInstruction = content { text(prompt) },
            generationConfig = liveGenerationConfig {
                responseModality = ResponseModality.AUDIO
                speechConfig = SpeechConfig(voice = Voice(TutorCallLimits.VOICE_NAME))
                inputAudioTranscription = AudioTranscriptionConfig()
                outputAudioTranscription = AudioTranscriptionConfig()
                realtimeInputConfig = realtimeInputConfig {
                    activityHandling = com.google.firebase.ai.type.RealtimeInputConfig.ActivityHandling.INTERRUPT
                }
            },
        )
        return liveModel.connect()
    }

    private fun startTimer() {
        timerJob = scope.launch {
            var remaining = capSeconds
            eventsFlow.tryEmit(TutorEvent.RemainingSeconds(remaining))
            while (isActive && remaining > 0 && !ended) {
                delay(1_000)
                remaining -= 1
                eventsFlow.tryEmit(TutorEvent.RemainingSeconds(remaining))
                if (!wrapUpSent && remaining == TutorCallLimits.WRAP_UP_REMAINING_SECONDS) {
                    wrapUpSent = true
                    eventsFlow.tryEmit(TutorEvent.WrapUp)
                    runCatching {
                        liveSession?.send(
                            "About one minute left. Summarise in one sentence what was covered and ask what is still fuzzy.",
                            turnComplete = true,
                        )
                    }
                }
            }
            if (!ended) finish("cap")
        }
    }

    private fun startSilenceWatch() {
        silenceJob = scope.launch {
            while (isActive && !ended) {
                delay(1_000)
                if (silenceWatch.expired(System.currentTimeMillis())) {
                    finish("silence")
                    break
                }
            }
        }
    }

    private fun watchNetwork() {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onLost(network: Network) {
                if (!hasNetwork(context)) {
                    scope.launch { finish("network_loss") }
                }
            }
        }
        networkCallback = callback
        manager.registerNetworkCallback(
            NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build(),
            callback,
        )
    }

    private suspend fun onTranscript(input: String?, output: String?) {
        mutex.withLock {
            if (!output.isNullOrBlank()) {
                transcript = TranscriptMerger.apply(transcript, "tutor", output)
                lastTutorAt = System.currentTimeMillis()
                silenceWatch.markActivity(lastTutorAt)
            }
            if (!input.isNullOrBlank()) {
                if (lastTutorAt > 0L && System.currentTimeMillis() - lastTutorAt < 4_000) {
                    eventsFlow.tryEmit(TutorEvent.Interrupted)
                }
                transcript = TranscriptMerger.apply(transcript, "learner", input)
                silenceWatch.markActivity(System.currentTimeMillis())
            }
            eventsFlow.tryEmit(TutorEvent.Transcript(transcript))
        }
    }

    private suspend fun finish(reason: String) {
        mutex.withLock {
            if (ended) return
            ended = true
        }
        timerJob?.cancel()
        silenceJob?.cancel()
        conversationJob?.cancel()
        networkCallback?.let { callback ->
            runCatching {
                context.getSystemService(ConnectivityManager::class.java)
                    ?.unregisterNetworkCallback(callback)
            }
        }
        networkCallback = null
        runCatching { liveSession?.stopAudioConversation() }
        runCatching { liveSession?.close() }
        audioManager.isMicrophoneMute = false
        transcript = TranscriptMerger.commit(transcript)
        eventsFlow.tryEmit(TutorEvent.Ended(reason, transcript))
    }

    private fun applyAudioRoute() {
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        @Suppress("DEPRECATION")
        audioManager.isSpeakerphoneOn = speakerOn
        audioManager.isMicrophoneMute = muted
    }
}

internal fun hasNetwork(context: Context): Boolean {
    val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
    val network = manager.activeNetwork ?: return false
    val caps = manager.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
