package com.ev.assistant.commands

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

sealed class CommandResult {
    data class Success(val spokenReply: String, val logMessage: String) : CommandResult()
    data class Failure(val spokenReply: String, val logMessage: String) : CommandResult()
}

/**
 * Turns the raw text captured after the wake word into an action.
 * Matching is intentionally simple keyword/regex based — fast, offline,
 * and predictable, which matters more than flexibility for a voice
 * assistant that mostly runs "hands-free while driving/cooking" style commands.
 */
class CommandEngine(private val context: Context) {

    private val flashlight = FlashlightController(context)
    private val alarms = AlarmController(context)

    private val timerRegex = Regex("""timer.*?(\d+)\s*(second|sec|minute|min|hour|hr)""")
    private val alarmRegex = Regex("""alarm.*?(\d{1,2})(?:[:. ](\d{2}))?\s*(am|pm)?""")

    fun execute(rawText: String): CommandResult {
        val text = rawText.lowercase().trim()

        return when {
            text.contains("flash") && (text.contains(" on") || text.contains("turn on")) ->
                flashlightOn()

            text.contains("flash") && (text.contains(" off") || text.contains("turn off")) ->
                flashlightOff()

            text.contains("flash") ->
                flashlightToggle()

            text.contains("timer") ->
                handleTimer(text)

            text.contains("alarm") ->
                handleAlarm(text)

            text.contains("play") || text.contains("music") || text.contains("outer tune") || text.contains("outertune") ->
                launchOuterTune()

            else ->
                CommandResult.Failure(
                    spokenReply = "Sorry, I didn't understand that.",
                    logMessage = "Unrecognized command: \"$rawText\""
                )
        }
    }

    private fun flashlightOn(): CommandResult {
        return if (flashlight.turnOn()) {
            CommandResult.Success("Flashlight on", "Flashlight turned ON")
        } else {
            CommandResult.Failure("Couldn't turn on the flashlight", "Flashlight ON failed")
        }
    }

    private fun flashlightOff(): CommandResult {
        return if (flashlight.turnOff()) {
            CommandResult.Success("Flashlight off", "Flashlight turned OFF")
        } else {
            CommandResult.Failure("Couldn't turn off the flashlight", "Flashlight OFF failed")
        }
    }

    private fun flashlightToggle(): CommandResult {
        val nowOn = flashlight.toggle()
        return CommandResult.Success(
            if (nowOn) "Flashlight on" else "Flashlight off",
            "Flashlight toggled ${if (nowOn) "ON" else "OFF"}"
        )
    }

    private fun handleTimer(text: String): CommandResult {
        val match = timerRegex.find(text)
            ?: return CommandResult.Failure(
                "Sorry, I didn't catch the timer duration",
                "Timer parse failed: \"$text\""
            )

        val amount = match.groupValues[1].toIntOrNull() ?: return CommandResult.Failure(
            "Sorry, I didn't catch that duration",
            "Timer parse failed: \"$text\""
        )
        val unit = match.groupValues[2]

        val seconds = when {
            unit.startsWith("sec") -> amount
            unit.startsWith("min") -> amount * 60
            unit.startsWith("hour") || unit.startsWith("hr") -> amount * 3600
            else -> amount
        }

        val label = "$amount ${unitLabel(unit, amount)}"
        val triggered = alarms.setTimer(seconds, "Timer: $label")

        return if (triggered != null) {
            CommandResult.Success("Timer set for $label", "Timer set: $label")
        } else {
            CommandResult.Failure("Couldn't set that timer", "Timer scheduling failed: \"$text\"")
        }
    }

    private fun unitLabel(unit: String, amount: Int): String {
        val plural = if (amount == 1) "" else "s"
        return when {
            unit.startsWith("sec") -> "second$plural"
            unit.startsWith("min") -> "minute$plural"
            else -> "hour$plural"
        }
    }

    private fun handleAlarm(text: String): CommandResult {
        val match = alarmRegex.find(text)
            ?: return CommandResult.Failure(
                "Sorry, I didn't catch that time",
                "Alarm parse failed: \"$text\""
            )

        var hour = match.groupValues[1].toIntOrNull() ?: return CommandResult.Failure(
            "Sorry, I didn't catch that time",
            "Alarm parse failed: \"$text\""
        )
        val minute = match.groupValues[2].toIntOrNull() ?: 0
        val meridiem = match.groupValues[3]

        if (meridiem == "pm" && hour < 12) hour += 12
        if (meridiem == "am" && hour == 12) hour = 0

        val triggered = alarms.setAlarm(hour, minute)
        val displayHour = if (hour % 12 == 0) 12 else hour % 12
        val displayMeridiem = if (hour < 12) "AM" else "PM"
        val timeLabel = String.format("%d:%02d %s", displayHour, minute, displayMeridiem)

        return if (triggered != null) {
            CommandResult.Success("Alarm set for $timeLabel", "Alarm set: $timeLabel")
        } else {
            CommandResult.Failure("Couldn't set that alarm", "Alarm scheduling failed: \"$text\"")
        }
    }

    /** Launches OuterTune if installed; falls back gracefully if it isn't. */
    private fun launchOuterTune(): CommandResult {
        val packageName = "com.dd3boh.outertune"
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)

        return if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            CommandResult.Success("Opening Outer Tune", "Launched OuterTune")
        } else {
            CommandResult.Failure(
                "Outer Tune isn't installed",
                "OuterTune launch failed: package not found"
            )
        }
    }
}
