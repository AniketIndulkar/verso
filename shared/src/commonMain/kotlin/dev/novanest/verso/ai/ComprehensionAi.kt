package dev.novanest.verso.ai

import dev.novanest.verso.domain.ExtractedAnswer
import dev.novanest.verso.domain.Grade
import dev.novanest.verso.domain.LearnCard
import dev.novanest.verso.domain.Question
import dev.novanest.verso.domain.QuestionSet
import dev.novanest.verso.domain.TutorMode

data class TutorTurn(
    val role: String,
    val text: String,
)

interface ComprehensionAi {
    suspend fun status(): AiStatus
    suspend fun pickPassage(sections: List<String>): AiResult<Int>
    suspend fun generateQuestions(passage: String): AiResult<QuestionSet>
    suspend fun grade(passage: String, question: Question, answer: String): AiResult<Grade>
    suspend fun extractAnswers(
        questions: List<Question>,
        transcript: List<TutorTurn>,
    ): AiResult<List<ExtractedAnswer>>
    suspend fun summarizeCall(
        passage: String,
        transcript: List<TutorTurn>,
        mode: TutorMode,
    ): AiResult<LearnCard>
}
