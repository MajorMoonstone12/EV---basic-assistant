package com.ev.assistant.recognition

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService

/**
 * Listens continuously for the wake word "EV".
 *
 * Uses a Vosk grammar restricted to a tiny vocabulary (instead of free
 * dictation) — this is the key trick for keeping CPU/battery use low:
 * a constrained grammar is dramatically cheaper to evaluate per audio
 * frame than open vocabulary recognition.
 *
 * PHASE 2 UPGRADE PATH: swap this class's internals for Picovoice
 * Porcupine (see README) once a custom "EV" .ppn model is generated —
 * Porcupine is purpose-built for wake-word spotting and uses roughly
 * 1-2% CPU vs Vosk's ~5-8% for the same job. The public interface
 * below (start/stop/onWakeWordDetected) can stay identical, so nothing
 * else in the app needs to change.
 */
class WakeWordDetector(
    private val context: Context,
    private val onWakeWordDetected: () -> Unit
) {
    private val TAG = "WakeWordDetector"

    // Restricting the grammar to these few words is what makes this
    // lightweight; Vosk only has to distinguish between a handful of
    // sounds rather than transcribing full speech.
    private val grammar = """["ev", "hey ev", "[unk]"]"""

    private var speechService: SpeechService? = null
    private var recognizer: Recognizer? = null
    private var isListening = false

    fun start() {
        if (isListening) return

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val model = VoskModelManager.getModel(context)
                recognizer = Recognizer(model, 16000.0f, grammar)

                withContext(Dispatchers.Main) {
                    speechService = SpeechService(recognizer, 16000.0f)
                    speechService?.startListening(listener)
                    isListening = true
                    Log.i(TAG, "Wake word detection started")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start wake word detection", e)
            }
        }
    }

    fun stop() {
        speechService?.stop()
        speechService?.shutdown()
        speechService = null
        recognizer = null
        isListening = false
        Log.i(TAG, "Wake word detection stopped")
    }

    fun pauseForCommand() {
        speechService?.setPause(true)
    }

    fun resumeListening() {
        speechService?.setPause(false)
    }

    private val listener = object : RecognitionListener {
        override fun onPartialResult(hypothesis: String?) {
            checkForWakeWord(hypothesis)
        }

        override fun onResult(hypothesis: String?) {
            checkForWakeWord(hypothesis)
        }

        override fun onFinalResult(hypothesis: String?) {
            checkForWakeWord(hypothesis)
        }

        override fun onError(exception: Exception?) {
            Log.e(TAG, "Recognition error", exception)
        }

        override fun onTimeout() {
            // Continuous listening mode; nothing to do on timeout.
        }

        private fun checkForWakeWord(hypothesisJson: String?) {
            if (hypothesisJson == null) return
            try {
                val json = JSONObject(hypothesisJson)
                val text = (json.optString("text").ifEmpty { json.optString("partial") }).lowercase()
                if (text.contains("ev")) {
                    onWakeWordDetected()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse recognition result", e)
            }
        }
    }
}
