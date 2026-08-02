package com.ev.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.ev.assistant.service.VoiceAssistantService
import com.ev.assistant.ui.screens.MainScreen
import com.ev.assistant.ui.theme.EvAssistantTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    /** The permissions EV needs to function. Requested together on first launch. */
    private val requiredPermissions: Array<String>
        get() {
            val base = mutableListOf(
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.CAMERA
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                base.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            return base.toTypedArray()
        }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.values.all { it }
        viewModel.onPermissionsResult(allGranted)
        if (allGranted) {
            startVoiceService()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel.updatePermissionState(hasAllPermissions())

        setContent {
            EvAssistantTheme {
                MainScreen(
                    viewModel = viewModel,
                    onRequestPermissions = { permissionLauncher.launch(requiredPermissions) },
                    onRequestBatteryExemption = { requestBatteryOptimizationExemption() },
                    onToggleService = { running ->
                        if (running) startVoiceService() else stopVoiceService()
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.updatePermissionState(hasAllPermissions())
    }

    private fun hasAllPermissions(): Boolean = requiredPermissions.all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

    private fun startVoiceService() {
        val intent = Intent(this, VoiceAssistantService::class.java)
        ContextCompat.startForegroundService(this, intent)
        viewModel.setServiceRunning(true)
    }

    private fun stopVoiceService() {
        stopService(Intent(this, VoiceAssistantService::class.java))
        viewModel.setServiceRunning(false)
    }

    /** Battery optimization kills mic-listening services; ask the user to whitelist EV. */
    private fun requestBatteryOptimizationExemption() {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = android.net.Uri.parse("package:$packageName")
        }
        startActivity(intent)
    }
}
