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
 * Captures a single free-form command (unrestricted grammar, unlike the
 * wake word detector) after "EV" has been heard. Runs its own short-lived
 * SpeechService instance and reports back the final transcript, or an
 * empty string if the user said nothing before the timeout.
 */
class CommandRecognizer(private val context: Context) {

    private val TAG = "CommandRecognizer"
    private var speechService: SpeechService? = null

    fun listenForCommand(
        timeoutMs: Long = 4000L,
        onResult: (String) -> Unit
    ) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val model = VoskModelManager.getModel(context)
                // No grammar argument = open vocabulary recognition.
                val recognizer = Recognizer(model, 16000.0f)

                withContext(Dispatchers.Main) {
                    var delivered = false
                    val timeoutHandler = android.os.Handler(android.os.Looper.getMainLooper())
                    val timeoutRunnable = Runnable {
                        if (!delivered) {
                            delivered = true
                            stop()
                            onResult("")
                        }
                    }

                    speechService = SpeechService(recognizer, 16000.0f)
                    speechService?.startListening(object : RecognitionListener {
                        override fun onPartialResult(hypothesis: String?) = Unit

                        override fun onResult(hypothesis: String?) {
                            if (delivered) return
                            val text = extractText(hypothesis)
                            if (text.isNotBlank()) {
                                delivered = true
                                timeoutHandler.removeCallbacks(timeoutRunnable)
                                stop()
                                onResult(text)
                            }
                        }

                        override fun onFinalResult(hypothesis: String?) {
                            if (delivered) return
                            delivered = true
                            timeoutHandler.removeCallbacks(timeoutRunnable)
                            stop()
                            onResult(extractText(hypothesis))
                        }

                        override fun onError(exception: Exception?) {
                            Log.e(TAG, "Command recognition error", exception)
                            if (!delivered) {
                                delivered = true
                                timeoutHandler.removeCallbacks(timeoutRunnable)
                                stop()
                                onResult("")
                            }
                        }

                        override fun onTimeout() {
                            if (!delivered) {
                                delivered = true
                                stop()
                                onResult("")
                            }
                        }
                    })

                    timeoutHandler.postDelayed(timeoutRunnable, timeoutMs)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start command recognition", e)
                withContext(Dispatchers.Main) { onResult("") }
            }
        }
    }

    private fun extractText(hypothesisJson: String?): String {
        if (hypothesisJson == null) return ""
        return try {
            JSONObject(hypothesisJson).optString("text")
        } catch (e: Exception) {
            ""
        }
    }

    fun stop() {
        speechService?.stop()
        speechService?.shutdown()
        speechService = null
    }
}
