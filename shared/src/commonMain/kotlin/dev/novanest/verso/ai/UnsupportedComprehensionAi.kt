package dev.novanest.verso.ai

import dev.novanest.verso.domain.ExtractedAnswer
import dev.novanest.verso.domain.Grade
import dev.novanest.verso.domain.LearnCard
import dev.novanest.verso.domain.Question
import dev.novanest.verso.domain.QuestionSet
import dev.novanest.verso.domain.TutorMode

/**
 * Placeholder used on targets without a native on-device implementation yet.
 */
class UnsupportedComprehensionAi(
    private val reason: String = "On-device quiz needs a supported device",
) : ComprehensionAi {
    override suspend fun status(): AiStatus = AiStatus.Unsupported

    override suspend fun pickPassage(sections: List<String>): AiResult<Int> =
        AiResult.Err(reason, AiStatus.Unsupported)

    override suspend fun generateQuestions(passage: String): AiResult<QuestionSet> =
        AiResult.Err(reason, AiStatus.Unsupported)

    override suspend fun grade(
        passage: String,
        question: Question,
        answer: String,
    ): AiResult<Grade> = AiResult.Err(reason, AiStatus.Unsupported)

    override suspend fun extractAnswers(
        questions: List<Question>,
        transcript: List<TutorTurn>,
    ): AiResult<List<ExtractedAnswer>> = AiResult.Err(reason, AiStatus.Unsupported)

    override suspend fun summarizeCall(
        passage: String,
        transcript: List<TutorTurn>,
        mode: TutorMode,
    ): AiResult<LearnCard> = AiResult.Err(reason, AiStatus.Unsupported)
}
