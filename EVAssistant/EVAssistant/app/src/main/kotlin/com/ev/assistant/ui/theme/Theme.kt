package com.ev.assistant.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val EvBackground = Color(0xFF0B1416)
val EvSurface = Color(0xFF122326)
val EvCyan = Color(0xFF22D3EE)
val EvCyanDim = Color(0xFF0E7490)
val EvTextPrimary = Color(0xFFE6F1F3)
val EvTextSecondary = Color(0xFF7C9CA6)
val EvError = Color(0xFFF87171)

private val EvDarkColorScheme = darkColorScheme(
    primary = EvCyan,
    onPrimary = EvBackground,
    secondary = EvCyanDim,
    background = EvBackground,
    onBackground = EvTextPrimary,
    surface = EvSurface,
    onSurface = EvTextPrimary,
    error = EvError
)

@Composable
fun EvAssistantTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EvDarkColorScheme,
        typography = MaterialTheme.typography,
        content = content
    )
}
