package dev.novanest.verso.quiz

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.ContextCompat
import dev.novanest.verso.VersoApp
import dev.novanest.verso.ai.QuestionSetJson
import dev.novanest.verso.domain.AiSource
import dev.novanest.verso.domain.QuestionSet
import dev.novanest.verso.ui.ListenPhase
import dev.novanest.verso.ui.QuizController
import dev.novanest.verso.ui.QuizScreen
import dev.novanest.verso.ui.VersoTheme

class QuizActivity : ComponentActivity() {
    private var pendingAutoListen: (() -> Unit)? = null

    private val micPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            pendingAutoListen?.invoke()
        }
        pendingAutoListen = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val payload = intent.getStringExtra(EXTRA_QUESTIONS_JSON).orEmpty()
        val passage = intent.getStringExtra(EXTRA_PASSAGE).orEmpty()
        val source = runCatching {
            AiSource.valueOf(intent.getStringExtra(EXTRA_SOURCE) ?: AiSource.ON_DEVICE.name)
        }.getOrDefault(AiSource.ON_DEVICE)
        val questions = runCatching { QuestionSetJson.decode(payload) }
            .getOrDefault(QuestionSet(emptyList()))

        setContent {
            val scope = rememberCoroutineScope()
            val controller = remember(questions, passage, source) {
                QuizController(
                    questions = questions,
                    passage = passage,
                    source = source,
                    comprehensionAi = VersoApp.instance.comprehensionAi,
                    answerInput = VersoApp.instance.answerInput,
                    scope = scope,
                )
            }

            fun ensureMicThen(block: () -> Unit) {
                when {
                    ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED -> block()
                    else -> {
                        pendingAutoListen = block
                        micPermission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            }

            VersoTheme {
                QuizScreen(
                    state = controller.state,
                    onClose = { finish() },
                    onTranscriptChange = controller::onTranscriptChange,
                    onChoice = controller::onChoice,
                    onDontKnow = controller::submitDontKnow,
                    onNext = controller::submitNext,
                    onToggleListen = {
                        if (controller.state.listenPhase == ListenPhase.Listening) {
                            controller.toggleListen()
                        } else {
                            ensureMicThen { controller.startListening() }
                        }
                    },
                    onAutoListen = {
                        ensureMicThen { controller.startListening() }
                    },
                    onCallTutor = {
                        Toast.makeText(
                            this,
                            if (VersoApp.instance.firebaseConfigured) {
                                "Tutor calls are not available in this build yet"
                            } else {
                                "Local-only: tutor needs your own Firebase project"
                            },
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                    firebaseConfigured = VersoApp.instance.firebaseConfigured,
                )
            }
        }
    }

    companion object {
        const val EXTRA_QUESTIONS_JSON = "questions_json"
        const val EXTRA_SOURCE = "ai_source"
        const val EXTRA_PASSAGE = "passage"

        fun encode(questions: QuestionSet): String = QuestionSetJson.encode(questions)
    }
}
