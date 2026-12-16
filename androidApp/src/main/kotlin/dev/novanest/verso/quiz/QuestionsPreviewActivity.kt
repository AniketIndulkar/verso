package dev.novanest.verso.quiz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.novanest.verso.ai.QuestionSetJson
import dev.novanest.verso.domain.AiSource
import dev.novanest.verso.domain.QuestionSet
import dev.novanest.verso.ui.QuestionsPreviewContent
import dev.novanest.verso.ui.VersoTheme

class QuestionsPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val payload = intent.getStringExtra(EXTRA_QUESTIONS_JSON).orEmpty()
        val source = runCatching {
            AiSource.valueOf(intent.getStringExtra(EXTRA_SOURCE) ?: AiSource.ON_DEVICE.name)
        }.getOrDefault(AiSource.ON_DEVICE)
        val questions = runCatching { QuestionSetJson.decode(payload) }
            .getOrDefault(QuestionSet(emptyList()))
        setContent {
            VersoTheme {
                QuestionsPreviewContent(
                    questions = questions,
                    source = source,
                    onDone = { finish() },
                )
            }
        }
    }

    companion object {
        const val EXTRA_QUESTIONS_JSON = "questions_json"
        const val EXTRA_SOURCE = "ai_source"

        fun encode(questions: QuestionSet): String = QuestionSetJson.encode(questions)
    }
}
