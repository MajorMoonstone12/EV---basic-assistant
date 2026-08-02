package com.ev.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ev.assistant.service.EvEvent
import com.ev.assistant.service.EvEventBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** A single line in the on-screen command log. */
data class LogEntry(val timestamp: String, val message: String)

data class MainUiState(
    val hasPermissions: Boolean = false,
    val isServiceRunning: Boolean = false,
    val isListeningForWakeWord: Boolean = false,
    val isAwaitingCommand: Boolean = false,
    val log: List<LogEntry> = emptyList()
)

class MainViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    init {
        viewModelScope.launch {
            EvEventBus.events.collect { event ->
                when (event) {
                    is EvEvent.WakeWordHeard -> addLogEntry("Wake word \"EV\" detected")
                    is EvEvent.AwaitingCommand -> setAwaitingCommand(true)
                    is EvEvent.CommandResult -> {
                        setAwaitingCommand(false)
                        addLogEntry(event.logMessage)
                    }
                    is EvEvent.ResumedListening -> setAwaitingCommand(false)
                }
            }
        }
    }

    fun updatePermissionState(granted: Boolean) {
        _uiState.value = _uiState.value.copy(hasPermissions = granted)
    }

    fun onPermissionsResult(granted: Boolean) {
        updatePermissionState(granted)
        if (!granted) {
            addLogEntry("Permissions denied — EV needs microphone + camera to work.")
        }
    }

    fun setServiceRunning(running: Boolean) {
        _uiState.value = _uiState.value.copy(
            isServiceRunning = running,
            isListeningForWakeWord = running
        )
        addLogEntry(if (running) "EV started — listening for wake word." else "EV stopped.")
    }

    fun setAwaitingCommand(awaiting: Boolean) {
        _uiState.value = _uiState.value.copy(isAwaitingCommand = awaiting)
    }

    fun addLogEntry(message: String) {
        val entry = LogEntry(timeFormat.format(Date()), message)
        val updated = (_uiState.value.log + entry).takeLast(50)
        _uiState.value = _uiState.value.copy(log = updated)
    }
}
