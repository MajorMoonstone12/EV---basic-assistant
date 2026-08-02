package com.ev.assistant.recognition

import android.content.Context
import android.util.Log
import kotlinx.coroutines.suspendCancellableCoroutine
import org.vosk.Model
import org.vosk.android.StorageService
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Vosk's model files live in app assets and must be unpacked to internal
 * storage once before use. This manager does that unpacking and caches
 * the resulting [Model] so wake-word detection and command recognition
 * can share a single loaded model instead of duplicating ~40MB in memory.
 */
object VoskModelManager {

    private const val TAG = "VoskModelManager"
    private const val MODEL_ASSET_PATH = "vosk-model-small-en-us"

    @Volatile
    private var cachedModel: Model? = null

    suspend fun getModel(context: Context): Model {
        cachedModel?.let { return it }

        return suspendCancellableCoroutine { continuation ->
            StorageService.unpack(
                context,
                MODEL_ASSET_PATH,
                "model",
                { model ->
                    cachedModel = model
                    Log.i(TAG, "Vosk model loaded successfully")
                    if (continuation.isActive) continuation.resume(model)
                },
                { exception ->
                    Log.e(TAG, "Failed to unpack Vosk model", exception)
                    if (continuation.isActive) continuation.resumeWithException(exception)
                }
            )
        }
    }
}
