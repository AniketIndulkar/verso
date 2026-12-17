package dev.novanest.verso.ai

import dev.novanest.verso.domain.AiSource
import dev.novanest.verso.domain.ExtractedAnswer
import dev.novanest.verso.domain.Grade
import dev.novanest.verso.domain.LearnCard
import dev.novanest.verso.domain.Question
import dev.novanest.verso.domain.QuestionSet
import dev.novanest.verso.domain.TutorMode

/**
 * Shared on-device question path: status + verified generation.
 * Platform code supplies raw text generation and model status.
 */
abstract class OnDeviceComprehensionAi : ComprehensionAi {
    protected abstract suspend fun modelStatus(): AiStatus
    protected abstract suspend fun generateRaw(prompt: String): String

    override suspend fun status(): AiStatus = modelStatus()

    override suspend fun pickPassage(sections: List<String>): AiResult<Int> {
        if (sections.isEmpty()) return AiResult.Err("No sections")
        return AiResult.Ok(0, AiSource.ON_DEVICE)
    }

    override suspend fun generateQuestions(passage: String): AiResult<QuestionSet> {
        return when (val current = modelStatus()) {
            AiStatus.Available -> VerifiedQuestionGenerator.generate(
                passage = passage,
                source = AiSource.ON_DEVICE,
                generateRaw = ::generateRaw,
            )
            AiStatus.Downloadable -> AiResult.Err(
                "On-device model can be downloaded on this phone",
                current,
            )
            AiStatus.Downloading -> AiResult.Err(
                "On-device model is still downloading",
                current,
            )
            AiStatus.Unsupported -> AiResult.Err(
                "Needs a supported phone or cloud opt-in",
                current,
            )
            AiStatus.CloudOptInRequired -> AiResult.Err(
                "Cloud opt-in required for quizzes on this device",
                current,
            )
        }
    }

    override suspend fun grade(
        passage: String,
        question: Question,
        answer: String,
    ): AiResult<Grade> {
        return when (val current = modelStatus()) {
            AiStatus.Available -> VerifiedGradeGenerator.grade(
                passage = passage,
                question = question,
                answer = answer,
                source = AiSource.ON_DEVICE,
                generateRaw = ::generateRaw,
            )
            AiStatus.Downloadable -> AiResult.Err(
                "On-device model can be downloaded on this phone",
                current,
            )
            AiStatus.Downloading -> AiResult.Err(
                "On-device model is still downloading",
                current,
            )
            AiStatus.Unsupported -> AiResult.Err(
                "Needs a supported phone or cloud opt-in",
                current,
            )
            AiStatus.CloudOptInRequired -> AiResult.Err(
                "Cloud opt-in required for quizzes on this device",
                current,
            )
        }
    }

    override suspend fun extractAnswers(
        questions: List<Question>,
        transcript: List<TutorTurn>,
    ): AiResult<List<ExtractedAnswer>> = AiResult.Err("Answer extraction lands in a later build")

    override suspend fun summarizeCall(
        passage: String,
        transcript: List<TutorTurn>,
        mode: TutorMode,
    ): AiResult<LearnCard> = AiResult.Err("Call summary lands in a later build")
}
