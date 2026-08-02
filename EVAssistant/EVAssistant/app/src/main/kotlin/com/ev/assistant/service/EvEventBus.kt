package com.ev.assistant.service

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed class EvEvent {
    data object WakeWordHeard : EvEvent()
    data object AwaitingCommand : EvEvent()
    data class CommandResult(val success: Boolean, val logMessage: String) : EvEvent()
    data object ResumedListening : EvEvent()
}

/**
 * Process-wide event stream from [VoiceAssistantService] to the UI layer.
 * Since the service and the activity/ViewModel run in the same process,
 * a simple shared flow is enough — no need for a bound-service AIDL
 * setup or LocalBroadcastManager.
 */
object EvEventBus {
    private val _events = MutableSharedFlow<EvEvent>(replay = 0, extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    suspend fun emit(event: EvEvent) {
        _events.emit(event)
    }

    fun tryEmit(event: EvEvent) {
        _events.tryEmit(event)
    }
}
