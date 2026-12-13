package dev.novanest.verso.domain

enum class SourceType {
    PROCESS_TEXT,
    SHARE,
    URL,
    SCREENSHOT,
    CLIPBOARD,
    SCAN,
    PASTE,
    EXTENSION,
    IOS_SHARE,
}

enum class CaptureState {
    NEW,
    QUIZZED,
    DISMISSED,
}

enum class SyncState {
    LOCAL_ONLY,
    PENDING,
    SYNCED,
    CONFLICT,
}

enum class QuestionType {
    RECALL,
    INFERENCE,
    MAIN_IDEA,
}

enum class AiSource {
    ON_DEVICE,
    CLOUD,
}

enum class TutorMode {
    EXPLAIN_MISSED,
    EXPLAIN_PARAGRAPH,
    VOICE_QUIZ,
    RECALL_CALL,
}

enum class AnswerMode {
    VOICE,
    CHOICE,
    TEXT,
    DONT_KNOW,
}

data class Capture(
    val id: String,
    val text: String,
    val title: String? = null,
    val url: String? = null,
    val sourceType: SourceType,
    val state: CaptureState = CaptureState.NEW,
    val createdAt: Long,
    val updatedAt: Long,
    val syncState: SyncState = SyncState.LOCAL_ONLY,
)

data class Passage(
    val id: String,
    val captureId: String,
    val text: String,
    val sectionIdx: Int? = null,
    val wordCount: Int,
)

data class Quiz(
    val id: String,
    val passageId: String,
    val source: AiSource,
    val answerMode: AnswerMode,
    val totalScore: Int? = null,
    val createdAt: Long,
    val gradedAt: Long? = null,
)

data class Question(
    val id: String,
    val type: QuestionType,
    val question: String,
    val keyPoints: List<String>,
    val evidenceQuote: String,
    val choices: List<String>,
    val correctIndex: Int,
)

data class QuestionSet(
    val questions: List<Question>,
)

data class Answer(
    val questionId: String,
    val text: String?,
    val choiceIndex: Int? = null,
    val dontKnow: Boolean = false,
)

data class Grade(
    val score: Int,
    val hit: List<String>,
    val missed: List<String>,
    val contradiction: Boolean,
    val evidenceQuote: String,
    val feedback: String,
)

data class Call(
    val id: String,
    val passageId: String,
    val mode: TutorMode,
    val startedAt: Long,
    val durationSec: Int? = null,
    val endReason: String? = null,
    val transcriptJson: String? = null,
    val cardJson: String? = null,
)

data class LearnCard(
    val title: String,
    val gotIt: List<String>,
    val stillFuzzy: List<String>,
    val oneLineSummary: String,
    val keyQuote: String,
)

data class Reminder(
    val id: String,
    val captureId: String,
    val fireAt: Long,
    val ignoredCount: Int = 0,
    val paused: Boolean = false,
)

data class ExtractedAnswer(
    val questionId: String,
    val answerText: String?,
)

data class ExtractedAnswerSet(
    val answers: List<ExtractedAnswer>,
)
