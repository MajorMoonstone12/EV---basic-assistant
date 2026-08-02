package com.ev.assistant.audio

import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import java.util.Locale
import kotlin.math.sin

/**
 * Handles all non-visual feedback: the "I heard the wake word" beep,
 * and short spoken confirmations ("Flashlight on", "Timer set").
 *
 * Both beep and voice can be toggled off independently in Settings (Phase 4).
 */
class AudioFeedback(context: Context) {

    var beepEnabled = true
    var voiceEnabled = true

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                ttsReady = true
            }
        }
    }

    fun speak(text: String) {
        if (!voiceEnabled || !ttsReady) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ev_utterance")
    }

    /** Plays a short two-tone beep so the user knows EV is now listening for a command. */
    fun playWakeBeep() {
        if (!beepEnabled) return
        playTone(frequencyHz = 880, durationMs = 120)
    }

    /** Lower, shorter tone for "command not understood" or errors. */
    fun playErrorTone() {
        if (!beepEnabled) return
        playTone(frequencyHz = 320, durationMs = 200)
    }

    private fun playTone(frequencyHz: Int, durationMs: Int) {
        val sampleRate = 44100
        val numSamples = (durationMs / 1000.0 * sampleRate).toInt()
        val samples = ShortArray(numSamples)
        for (i in samples.indices) {
            val angle = 2.0 * Math.PI * i * frequencyHz / sampleRate
            samples[i] = (sin(angle) * Short.MAX_VALUE * 0.6).toInt().toShort()
        }

        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(samples.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        audioTrack.write(samples, 0, samples.size)
        audioTrack.play()
        // Release once playback finishes; short-lived so a simple delayed release is fine.
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            audioTrack.release()
        }, durationMs.toLong() + 50)
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
    }
}
