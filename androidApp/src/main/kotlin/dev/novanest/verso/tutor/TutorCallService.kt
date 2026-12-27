package dev.novanest.verso.tutor

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import dev.novanest.verso.VersoApp
import dev.novanest.verso.ai.TutorCallJson
import dev.novanest.verso.ai.TutorCallLimits
import dev.novanest.verso.ai.TutorContext
import dev.novanest.verso.ai.TutorDailyCap
import dev.novanest.verso.ai.TutorEvent
import dev.novanest.verso.ai.TutorSession
import dev.novanest.verso.domain.TutorMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TutorCallService : Service() {
    private val binder = LocalBinder()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectJob: Job? = null
    private var session: TutorSession? = null
    private var connectedAtMs: Long = 0L
    private var recorded = false

    private val uiState = MutableStateFlow(TutorCallRuntimeState())
    val state: StateFlow<TutorCallRuntimeState> = uiState.asStateFlow()

    inner class LocalBinder : Binder() {
        fun service(): TutorCallService = this@TutorCallService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_END -> {
                scope.launch { endCall() }
                return START_NOT_STICKY
            }
            ACTION_START -> {
                if (session != null) {
                    startInForeground()
                    return START_NOT_STICKY
                }
                val payload = intent.getStringExtra(EXTRA_PAYLOAD).orEmpty()
                val decoded = runCatching { TutorCallJson.decode(payload) }.getOrNull()
                if (decoded == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                startInForeground()
                scope.launch { beginCall(decoded.first, decoded.second) }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        collectJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    fun setMuted(muted: Boolean) {
        session?.setMuted(muted)
        uiState.value = uiState.value.copy(muted = muted)
    }

    fun setSpeaker(enabled: Boolean) {
        session?.setSpeaker(enabled)
        uiState.value = uiState.value.copy(speakerOn = enabled)
    }

    suspend fun endCall() {
        session?.end()
        session = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private suspend fun beginCall(ctx: TutorContext, mode: TutorMode) {
        val used = TutorDailyUsageStore.usedSeconds(this)
        val cap = TutorDailyCap.callCapSeconds(used)
        if (cap <= 0) {
            uiState.value = TutorCallRuntimeState(
                passage = ctx.passage,
                mode = mode,
                ended = true,
                connecting = false,
                statusMessage = "Daily tutor time is used up",
            )
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        uiState.value = TutorCallRuntimeState(
            passage = ctx.passage,
            mode = mode,
            remainingSeconds = cap,
            connecting = true,
            statusMessage = "Connecting…",
        )
        try {
            val started = VersoApp.instance.tutorVoice.start(ctx, mode, cap)
            session = started
            collectJob = scope.launch {
                started.events.collect { event ->
                    when (event) {
                        TutorEvent.Connecting -> {
                            uiState.value = uiState.value.copy(connecting = true, statusMessage = "Connecting…")
                        }
                        TutorEvent.Connected -> {
                            if (connectedAtMs == 0L) connectedAtMs = System.currentTimeMillis()
                            uiState.value = uiState.value.copy(
                                connecting = false,
                                statusMessage = "The tutor will speak first.",
                            )
                            refreshNotification()
                        }
                        is TutorEvent.Transcript -> {
                            uiState.value = uiState.value.copy(transcript = event.turns, interrupted = false)
                        }
                        TutorEvent.Interrupted -> {
                            uiState.value = uiState.value.copy(interrupted = true)
                        }
                        is TutorEvent.RemainingSeconds -> {
                            uiState.value = uiState.value.copy(remainingSeconds = event.seconds)
                            refreshNotification()
                        }
                        TutorEvent.WrapUp -> {
                            uiState.value = uiState.value.copy(statusMessage = "About a minute left")
                        }
                        is TutorEvent.Ended -> {
                            recordUsageIfNeeded()
                            uiState.value = uiState.value.copy(
                                ended = true,
                                connecting = false,
                                transcript = event.transcript,
                                statusMessage = endMessage(event.reason),
                            )
                            session = null
                            stopForeground(STOP_FOREGROUND_REMOVE)
                            stopSelf()
                        }
                        is TutorEvent.Failed -> {
                            uiState.value = uiState.value.copy(
                                connecting = false,
                                ended = true,
                                statusMessage = event.message,
                            )
                            session = null
                            stopForeground(STOP_FOREGROUND_REMOVE)
                            stopSelf()
                        }
                    }
                }
            }
        } catch (error: Exception) {
            uiState.value = uiState.value.copy(
                connecting = false,
                ended = true,
                statusMessage = error.message ?: "Could not start the tutor call",
            )
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private suspend fun recordUsageIfNeeded() {
        if (recorded) return
        recorded = true
        val started = connectedAtMs
        if (started <= 0L) return
        val elapsed = ((System.currentTimeMillis() - started) / 1_000L).toInt()
            .coerceIn(0, TutorCallLimits.HARD_MAX_CAP_SECONDS)
        TutorDailyUsageStore.recordElapsed(this, elapsed)
    }

    private fun startInForeground() {
        ensureChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun refreshNotification() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, TutorCallActivity::class.java)
                .putExtra(TutorCallActivity.EXTRA_ATTACH, true)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val end = PendingIntent.getService(
            this,
            1,
            Intent(this, TutorCallService::class.java).setAction(ACTION_END),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val remaining = uiState.value.remainingSeconds
        val minutes = remaining / 60
        val seconds = remaining % 60
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Tutor call")
            .setContentText("Talking · %d:%02d left".format(minutes, seconds))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(open)
            .addAction(0, "End", end)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .build()
    }

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Tutor calls",
            NotificationManager.IMPORTANCE_LOW,
        )
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val ACTION_START = "dev.novanest.verso.tutor.START"
        const val ACTION_END = "dev.novanest.verso.tutor.END"
        const val EXTRA_PAYLOAD = "tutor_call_payload"
        private const val CHANNEL_ID = "tutor_call"
        private const val NOTIFICATION_ID = 41

        fun start(context: Context, payload: String) {
            val intent = Intent(context, TutorCallService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_PAYLOAD, payload)
            context.startForegroundService(intent)
        }

        private fun endMessage(reason: String): String = when (reason) {
            "silence" -> "Call ended after silence"
            "cap" -> "Call ended"
            "network_loss" -> "Call ended because the network dropped"
            else -> "Call ended"
        }
    }
}

data class TutorCallRuntimeState(
    val passage: String = "",
    val mode: TutorMode = TutorMode.EXPLAIN_MISSED,
    val remainingSeconds: Int = TutorCallLimits.DEFAULT_CAP_SECONDS,
    val transcript: List<dev.novanest.verso.ai.TutorTranscriptTurn> = emptyList(),
    val muted: Boolean = false,
    val speakerOn: Boolean = true,
    val connecting: Boolean = true,
    val ended: Boolean = false,
    val statusMessage: String? = null,
    val interrupted: Boolean = false,
)
