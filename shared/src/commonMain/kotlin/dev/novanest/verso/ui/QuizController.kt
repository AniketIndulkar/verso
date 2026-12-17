package dev.novanest.verso.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.novanest.verso.ai.AiResult
import dev.novanest.verso.ai.AnswerGrader
import dev.novanest.verso.ai.AnswerInput
import dev.novanest.verso.ai.ComprehensionAi
import dev.novanest.verso.ai.SpeechEvent
import dev.novanest.verso.domain.AiSource
import dev.novanest.verso.domain.Answer
import dev.novanest.verso.domain.QuestionSet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class QuizController(
    questions: QuestionSet,
    passage: String,
    source: AiSource,
    private val comprehensionAi: ComprehensionAi,
    private val answerInput: AnswerInput,
    private val scope: CoroutineScope,
    private val locale: String = "en-US",
) {
    var state by mutableStateOf(
        QuizUiState(
            questions = questions,
            passage = passage,
            source = source,
        ),
    )
        private set

    private var listenJob: Job? = null
    private var silenceJob: Job? = null

    fun onTranscriptChange(text: String) {
        state = state.copy(
            transcript = text,
            selectedChoice = null,
            errorMessage = null,
        )
    }

    fun onChoice(index: Int) {
        stopListening()
        val cleared = if (state.selectedChoice == index) null else index
        state = state.copy(
            selectedChoice = cleared,
            transcript = if (cleared == null) state.transcript else "",
            listenPhase = ListenPhase.Idle,
            statusMessage = "Tap anywhere here to speak",
            errorMessage = null,
        )
    }

    fun toggleListen() {
        when (state.listenPhase) {
            ListenPhase.Listening -> stopListening()
            ListenPhase.Idle, ListenPhase.Denied, ListenPhase.Unavailable -> startListening()
        }
    }

    fun startListening() {
        if (state.grading || state.finished) return
        stopListening()
        state = state.copy(
            selectedChoice = null,
            listenPhase = ListenPhase.Listening,
            statusMessage = "Listening · tap to stop",
            errorMessage = null,
        )
        listenJob = scope.launch {
            answerInput.listen(locale)
                .catch { error ->
                    emitDeniedOrError(error.message ?: "Speech failed")
                }
                .collect { event ->
                    when (event) {
                        is SpeechEvent.Partial -> {
                            state = state.copy(
                                transcript = event.text,
                                listenPhase = ListenPhase.Listening,
                                statusMessage = "Listening · tap to stop",
                            )
                            armSilenceStop()
                        }
                        is SpeechEvent.Final -> {
                            state = state.copy(
                                transcript = event.text,
                                listenPhase = ListenPhase.Idle,
                                statusMessage = "Tap anywhere here to speak",
                            )
                            stopListening(keepTranscript = true)
                        }
                        is SpeechEvent.Error -> {
                            if (event.permissionDenied) {
                                state = state.copy(
                                    listenPhase = ListenPhase.Denied,
                                    statusMessage = "Mic denied · type your answer above",
                                    errorMessage = event.message,
                                )
                            } else {
                                state = state.copy(
                                    listenPhase = ListenPhase.Unavailable,
                                    statusMessage = "Voice unavailable · type your answer",
                                    errorMessage = event.message,
                                )
                            }
                            stopListening(keepTranscript = true)
                        }
                    }
                }
        }
    }

    fun stopListening(keepTranscript: Boolean = true) {
        silenceJob?.cancel()
        silenceJob = null
        listenJob?.cancel()
        listenJob = null
        if (state.listenPhase == ListenPhase.Listening) {
            state = state.copy(
                listenPhase = ListenPhase.Idle,
                statusMessage = "Tap anywhere here to speak",
                transcript = if (keepTranscript) state.transcript else state.transcript,
            )
        }
    }

    fun submitDontKnow() {
        if (state.grading || state.finished) return
        stopListening()
        scope.launch {
            submit(
                Answer(
                    questionId = state.current?.id.orEmpty(),
                    text = null,
                    dontKnow = true,
                ),
            )
        }
    }

    fun submitNext() {
        if (state.grading || state.finished) return
        val question = state.current ?: return
        stopListening()
        val answer = when {
            state.selectedChoice != null -> Answer(
                questionId = question.id,
                text = null,
                choiceIndex = state.selectedChoice,
            )
            else -> Answer(
                questionId = question.id,
                text = state.transcript.trim().ifBlank { null },
            )
        }
        scope.launch { submit(answer) }
    }

    private suspend fun submit(answer: Answer) {
        val question = state.current ?: return
        state = state.copy(grading = true, errorMessage = null)
        val result = AnswerGrader.grade(
            passage = state.passage,
            question = question,
            answer = answer,
            source = state.source,
        ) { passage, q, text ->
            comprehensionAi.grade(passage, q, text)
        }
        when (result) {
            is AiResult.Ok -> {
                val graded = state.graded + GradedAnswer(
                    question = question,
                    answer = answer,
                    grade = result.value,
                    source = result.source,
                )
                val nextIndex = state.index + 1
                if (nextIndex >= state.questions.questions.size) {
                    state = state.copy(
                        graded = graded,
                        grading = false,
                        finished = true,
                        index = nextIndex,
                    )
                } else {
                    state = state.copy(
                        graded = graded,
                        grading = false,
                        index = nextIndex,
                        transcript = "",
                        selectedChoice = null,
                        listenPhase = ListenPhase.Idle,
                        statusMessage = "Tap anywhere here to speak",
                        errorMessage = null,
                    )
                }
            }
            is AiResult.Err -> {
                state = state.copy(
                    grading = false,
                    errorMessage = result.message,
                )
            }
        }
    }

    private fun armSilenceStop() {
        silenceJob?.cancel()
        silenceJob = scope.launch {
            delay(SILENCE_STOP_MS)
            if (state.listenPhase == ListenPhase.Listening) {
                stopListening(keepTranscript = true)
            }
        }
    }

    private fun emitDeniedOrError(message: String) {
        val denied = message.contains("permission", ignoreCase = true) ||
            message.contains("denied", ignoreCase = true)
        state = state.copy(
            listenPhase = if (denied) ListenPhase.Denied else ListenPhase.Unavailable,
            statusMessage = if (denied) {
                "Mic denied · type your answer above"
            } else {
                "Voice unavailable · type your answer"
            },
            errorMessage = message,
        )
    }

    companion object {
        const val SILENCE_STOP_MS = 2_000L
    }
}
