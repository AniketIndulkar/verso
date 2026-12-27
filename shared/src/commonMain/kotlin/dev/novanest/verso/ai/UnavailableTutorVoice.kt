package dev.novanest.verso.ai

import dev.novanest.verso.domain.TutorMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class UnavailableTutorVoice(
    private val reason: String = "Tutor calls need your own Firebase project",
    availability: TutorAvailability = TutorAvailability.Unsupported,
) : TutorVoice {
    private val availabilityState = MutableStateFlow(availability)
    override val availability: Flow<TutorAvailability> = availabilityState.asStateFlow()

    override suspend fun start(
        ctx: TutorContext,
        mode: TutorMode,
        capSeconds: Int,
    ): TutorSession = FailedTutorSession(reason)
}

class FailedTutorSession(
    private val message: String,
) : TutorSession {
    private val eventsFlow = MutableSharedFlow<TutorEvent>(replay = 1)
    override val events: Flow<TutorEvent> = eventsFlow.asSharedFlow()

    init {
        eventsFlow.tryEmit(TutorEvent.Failed(message))
    }

    override fun setMuted(muted: Boolean) = Unit

    override fun setSpeaker(enabled: Boolean) = Unit

    override suspend fun end() {
        eventsFlow.tryEmit(TutorEvent.Ended("unavailable", emptyList()))
    }
}
