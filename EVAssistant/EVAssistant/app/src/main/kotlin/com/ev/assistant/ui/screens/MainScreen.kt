package com.ev.assistant.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ev.assistant.LogEntry
import com.ev.assistant.MainViewModel
import com.ev.assistant.ui.theme.EvCyan
import com.ev.assistant.ui.theme.EvCyanDim
import com.ev.assistant.ui.theme.EvError
import com.ev.assistant.ui.theme.EvSurface
import com.ev.assistant.ui.theme.EvTextSecondary

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onRequestPermissions: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onToggleService: (Boolean) -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "EV",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = EvCyan,
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
        )
        Text(
            text = "Offline Voice Assistant",
            fontSize = 13.sp,
            color = EvTextSecondary
        )

        Box(
            modifier = Modifier
                .padding(vertical = 32.dp)
                .size(160.dp),
            contentAlignment = Alignment.Center
        ) {
            StatusIndicator(
                isRunning = state.isServiceRunning,
                isAwaitingCommand = state.isAwaitingCommand
            )
        }

        Text(
            text = statusLabel(state.isServiceRunning, state.isAwaitingCommand),
            fontSize = 15.sp,
            color = if (state.isAwaitingCommand) EvCyan else EvTextSecondary,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        if (!state.hasPermissions) {
            Button(
                onClick = onRequestPermissions,
                colors = ButtonDefaults.buttonColors(containerColor = EvCyan),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Grant Microphone & Camera Access", color = Color.Black)
            }
        } else {
            Button(
                onClick = { onToggleService(!state.isServiceRunning) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.isServiceRunning) EvError else EvCyan
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (state.isServiceRunning) "Stop Listening" else "Start Listening",
                    color = Color.Black,
                    fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedButton(
                onClick = onRequestBatteryExemption,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            ) {
                Text("Disable Battery Optimization", color = EvCyanDim)
            }
        }

        Text(
            text = "Command Log",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = EvTextSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 28.dp, bottom = 8.dp)
        )

        CommandLog(entries = state.log)
    }
}

@Composable
private fun StatusIndicator(isRunning: Boolean, isAwaitingCommand: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isAwaitingCommand) 400 else 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val ringColor = when {
        isAwaitingCommand -> EvCyan
        isRunning -> EvCyanDim
        else -> EvTextSecondary
    }

    Box(
        modifier = Modifier
            .size(160.dp)
            .background(
                color = ringColor.copy(alpha = if (isRunning) pulseAlpha * 0.25f else 0.08f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .background(
                    color = ringColor.copy(alpha = if (isRunning) pulseAlpha else 0.3f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isAwaitingCommand) "..." else "EV",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
        }
    }
}

private fun statusLabel(isRunning: Boolean, isAwaitingCommand: Boolean): String = when {
    isAwaitingCommand -> "Listening for your command..."
    isRunning -> "Listening for \"EV\"..."
    else -> "Not listening"
}

@Composable
private fun CommandLog(entries: List<LogEntry>) {
    if (entries.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .background(EvSurface, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("No activity yet", color = EvTextSecondary, fontSize = 13.sp)
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxSize()
            .background(EvSurface, RoundedCornerShape(12.dp)),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        reverseLayout = true
    ) {
        items(entries.reversed()) { entry ->
            LogRow(entry)
        }
    }
}

@Composable
private fun LogRow(entry: LogEntry) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "${entry.timestamp}  ${entry.message}",
            fontSize = 12.sp,
            color = EvTextSecondary
        )
    }
}
