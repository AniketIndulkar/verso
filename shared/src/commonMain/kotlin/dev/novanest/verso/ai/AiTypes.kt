package dev.novanest.verso.ai

import dev.novanest.verso.domain.AiSource

sealed class AiStatus {
    data object Available : AiStatus()
    data object Downloadable : AiStatus()
    data object Downloading : AiStatus()
    data object Unsupported : AiStatus()
    data object CloudOptInRequired : AiStatus()
}

sealed class AiResult<out T> {
    data class Ok<T>(
        val value: T,
        val source: AiSource,
    ) : AiResult<T>()

    data class Err(
        val message: String,
        val status: AiStatus? = null,
    ) : AiResult<Nothing>()
}

fun AiStatus.label(): String = when (this) {
    AiStatus.Available -> "On-device ready"
    AiStatus.Downloadable -> "On-device model downloadable"
    AiStatus.Downloading -> "Downloading on-device model"
    AiStatus.Unsupported -> "Needs a supported phone or cloud opt-in"
    AiStatus.CloudOptInRequired -> "Cloud opt-in required"
}
