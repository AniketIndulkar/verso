package dev.novanest.verso.ai

import com.google.firebase.Firebase
import com.google.firebase.ai.InferenceMode
import com.google.firebase.ai.OnDeviceConfig
import com.google.firebase.ai.ai
import com.google.firebase.ai.ondevice.FirebaseAIOnDevice
import com.google.firebase.ai.ondevice.OnDeviceModelStatus
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PublicPreviewAPI
import dev.novanest.verso.ai.AiStatus
import dev.novanest.verso.ai.OnDeviceComprehensionAi

/**
 * Firebase AI Logic hybrid backend locked to [InferenceMode.ONLY_ON_DEVICE].
 * Requires a local `google-services.json` from the self-hoster's Firebase project.
 */
@OptIn(PublicPreviewAPI::class)
class FirebaseHybridAi : OnDeviceComprehensionAi() {
    private val model by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel(
                // Cloud model name is unused in ONLY_ON_DEVICE; required by the SDK signature.
                modelName = "gemini-2.5-flash",
                onDeviceConfig = OnDeviceConfig(mode = InferenceMode.ONLY_ON_DEVICE),
            )
    }

    override suspend fun modelStatus(): AiStatus {
        return try {
            when (FirebaseAIOnDevice.checkStatus()) {
                OnDeviceModelStatus.AVAILABLE -> AiStatus.Available
                OnDeviceModelStatus.DOWNLOADABLE -> AiStatus.Downloadable
                OnDeviceModelStatus.DOWNLOADING -> AiStatus.Downloading
                OnDeviceModelStatus.UNAVAILABLE -> AiStatus.Unsupported
                else -> AiStatus.Unsupported
            }
        } catch (_: Exception) {
            AiStatus.Unsupported
        }
    }

    override suspend fun generateRaw(prompt: String): String {
        val response = model.generateContent(prompt)
        return response.text?.takeIf { it.isNotBlank() }
            ?: error("On-device model returned empty text")
    }
}
