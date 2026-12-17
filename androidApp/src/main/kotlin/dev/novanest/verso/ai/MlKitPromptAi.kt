package dev.novanest.verso.ai

import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import dev.novanest.verso.ai.AiStatus
import dev.novanest.verso.ai.OnDeviceComprehensionAi

/**
 * Local-only on-device path via ML Kit GenAI Prompt API.
 * Used when `google-services.json` is missing so the app still runs without Firebase.
 */
class MlKitPromptAi : OnDeviceComprehensionAi() {
    private val model by lazy { Generation.getClient() }

    override suspend fun modelStatus(): AiStatus {
        return try {
            when (model.checkStatus()) {
                FeatureStatus.AVAILABLE -> AiStatus.Available
                FeatureStatus.DOWNLOADABLE -> AiStatus.Downloadable
                FeatureStatus.DOWNLOADING -> AiStatus.Downloading
                FeatureStatus.UNAVAILABLE -> AiStatus.Unsupported
                else -> AiStatus.Unsupported
            }
        } catch (_: Exception) {
            AiStatus.Unsupported
        }
    }

    override suspend fun generateRaw(prompt: String): String {
        val response = model.generateContent(prompt)
        return response.candidates.firstOrNull()?.text?.takeIf { it.isNotBlank() }
            ?: error("On-device model returned empty text")
    }
}
