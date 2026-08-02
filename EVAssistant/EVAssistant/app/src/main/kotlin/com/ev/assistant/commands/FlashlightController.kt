package com.ev.assistant.commands

import android.content.Context
import android.hardware.camera2.CameraManager
import android.util.Log

/**
 * Controls the rear camera's torch (flashlight) via Camera2's dedicated
 * torch API — no need to open a full camera session, which keeps this
 * fast and battery-cheap.
 */
class FlashlightController(context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private var torchCameraId: String? = null
    private var isOn = false

    init {
        torchCameraId = findTorchCapableCamera()
    }

    private fun findTorchCapableCamera(): String? {
        return try {
            cameraManager.cameraIdList.firstOrNull { id ->
                val characteristics = cameraManager.getCameraCharacteristics(id)
                characteristics.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: Exception) {
            Log.e("FlashlightController", "Could not enumerate cameras", e)
            null
        }
    }

    fun turnOn(): Boolean = setTorch(true)
    fun turnOff(): Boolean = setTorch(false)
    fun toggle(): Boolean = setTorch(!isOn)
    fun isFlashlightOn(): Boolean = isOn

    private fun setTorch(on: Boolean): Boolean {
        val id = torchCameraId ?: return false
        return try {
            cameraManager.setTorchMode(id, on)
            isOn = on
            true
        } catch (e: Exception) {
            Log.e("FlashlightController", "Failed to set torch mode", e)
            false
        }
    }
}
