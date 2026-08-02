package com.ev.assistant.service

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.ev.assistant.EvApplication
import com.ev.assistant.MainActivity
import com.ev.assistant.R
import com.ev.assistant.audio.AudioFeedback
import com.ev.assistant.commands.CommandEngine
import com.ev.assistant.recognition.CommandRecognizer
import com.ev.assistant.recognition.WakeWordDetector

/**
 * Foreground service that keeps the mic pipeline alive while the app is
 * backgrounded. Owns the full listen → detect wake word → capture command
 * → execute → resume cycle.
 *
 * Foreground + a persistent low-priority notification is required by
 * Android for any ongoing microphone use once the app leaves the
 * foreground (and is what lets this survive far longer than a plain
 * background service without special exemptions).
 */
class VoiceAssistantService : Service() {

    private val NOTIFICATION_ID = 42

    private lateinit var wakeWordDetector: WakeWordDetector
    private lateinit var commandRecognizer: CommandRecognizer
    private lateinit var commandEngine: CommandEngine
    private lateinit var audioFeedback: AudioFeedback

    override fun onCreate() {
        super.onCreate()

        audioFeedback = AudioFeedback(this)
        commandEngine = CommandEngine(this)
        commandRecognizer = CommandRecognizer(this)
        wakeWordDetector = WakeWordDetector(this) { onWakeWordHeard() }

        startForeground(NOTIFICATION_ID, buildNotification("Listening for \"EV\"..."))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        wakeWordDetector.start()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        wakeWordDetector.stop()
        commandRecognizer.stop()
        audioFeedback.shutdown()
        super.onDestroy()
    }

    private fun onWakeWordHeard() {
        EvEventBus.tryEmit(EvEvent.WakeWordHeard)
        wakeWordDetector.pauseForCommand()
        audioFeedback.playWakeBeep()
        updateNotification("Listening for a command...")
        EvEventBus.tryEmit(EvEvent.AwaitingCommand)

        commandRecognizer.listenForCommand { spokenText ->
            if (spokenText.isBlank()) {
                audioFeedback.playErrorTone()
                EvEventBus.tryEmit(EvEvent.CommandResult(false, "No command heard"))
            } else {
                val result = commandEngine.execute(spokenText)
                when (result) {
                    is com.ev.assistant.commands.CommandResult.Success -> {
                        audioFeedback.speak(result.spokenReply)
                        EvEventBus.tryEmit(EvEvent.CommandResult(true, result.logMessage))
                    }
                    is com.ev.assistant.commands.CommandResult.Failure -> {
                        audioFeedback.speak(result.spokenReply)
                        audioFeedback.playErrorTone()
                        EvEventBus.tryEmit(EvEvent.CommandResult(false, result.logMessage))
                    }
                }
            }

            updateNotification("Listening for \"EV\"...")
            wakeWordDetector.resumeListening()
            EvEventBus.tryEmit(EvEvent.ResumedListening)
        }
    }

    private fun buildNotification(text: String): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = android.app.PendingIntent.getActivity(
            this, 0, openAppIntent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, EvApplication.CHANNEL_SERVICE)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("EV Assistant")
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun updateNotification(text: String) {
        val manager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(text))
    }
}
