package dev.novanest.verso.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.audio.AudioSource
import com.google.mlkit.genai.speechrecognition.SpeechRecognition
import com.google.mlkit.genai.speechrecognition.SpeechRecognizerOptions
import com.google.mlkit.genai.speechrecognition.SpeechRecognizerResponse
import com.google.mlkit.genai.speechrecognition.speechRecognizerOptions
import com.google.mlkit.genai.speechrecognition.speechRecognizerRequest
import dev.novanest.verso.ai.AnswerInput
import dev.novanest.verso.ai.SpeechEvent
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow

/**
 * On-device voice answers via ML Kit GenAI Speech Recognition.
 * Prefers Advanced mode; falls back to Basic on API 31+ when Advanced is unavailable.
 */
class MlKitAnswerInput(
    private val context: Context,
) : AnswerInput {
    override fun listen(locale: String): Flow<SpeechEvent> = flow {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            emit(
                SpeechEvent.Error(
                    message = "Microphone permission denied",
                    permissionDenied = true,
                ),
            )
            return@flow
        }

        val parsedLocale = runCatching { Locale.forLanguageTag(locale) }
            .getOrDefault(Locale.US)

        val modes = buildList {
            add(SpeechRecognizerOptions.Mode.MODE_ADVANCED)
            if (Build.VERSION.SDK_INT >= 31) {
                add(SpeechRecognizerOptions.Mode.MODE_BASIC)
            }
        }

        var lastError: String? = null
        for (mode in modes) {
            val recognizer = SpeechRecognition.getClient(
                speechRecognizerOptions {
                    this.locale = parsedLocale
                    preferredMode = mode
                },
            )
            try {
                when (val status = recognizer.checkStatus()) {
                    FeatureStatus.AVAILABLE -> Unit
                    FeatureStatus.DOWNLOADABLE -> {
                        val download = recognizer.download().first {
                            it is DownloadStatus.DownloadCompleted ||
                                it is DownloadStatus.DownloadFailed
                        }
                        if (download is DownloadStatus.DownloadFailed) {
                            lastError = "Speech model download failed"
                            continue
                        }
                    }
                    FeatureStatus.DOWNLOADING -> {
                        lastError = "Speech model is still downloading"
                        continue
                    }
                    else -> {
                        lastError = "On-device speech is unavailable on this phone"
                        continue
                    }
                }

                val audioSource = AudioSource.fromMic()
                try {
                    val request = speechRecognizerRequest {
                        this.audioSource = audioSource
                    }
                    recognizer.startRecognition(request).collect { response ->
                        when (response) {
                            is SpeechRecognizerResponse.PartialTextResponse -> {
                                if (response.text.isNotBlank()) {
                                    emit(SpeechEvent.Partial(response.text))
                                }
                            }
                            is SpeechRecognizerResponse.FinalTextResponse -> {
                                if (response.text.isNotBlank()) {
                                    emit(SpeechEvent.Final(response.text))
                                }
                            }
                            is SpeechRecognizerResponse.ErrorResponse -> {
                                emit(
                                    SpeechEvent.Error(
                                        response.e.message ?: "Speech recognition failed",
                                    ),
                                )
                            }
                            else -> Unit
                        }
                    }
                } finally {
                    runCatching { audioSource.close() }
                }
                return@flow
            } catch (error: Exception) {
                lastError = error.message ?: "Speech recognition failed"
            } finally {
                runCatching { recognizer.stopRecognition() }
                runCatching { recognizer.close() }
            }
        }
        emit(
            SpeechEvent.Error(
                lastError
                    ?: "On-device speech needs Android 12+ or a Gemini Nano phone",
            ),
        )
    }.catch { error ->
        emit(SpeechEvent.Error(error.message ?: "Speech recognition failed"))
    }
}

/** Typing-only path for unit tests and devices without speech. */
class TypingOnlyAnswerInput : AnswerInput {
    override fun listen(locale: String): Flow<SpeechEvent> = flow {
        emit(
            SpeechEvent.Error(
                message = "Voice unavailable · type your answer",
                permissionDenied = false,
            ),
        )
    }
}
