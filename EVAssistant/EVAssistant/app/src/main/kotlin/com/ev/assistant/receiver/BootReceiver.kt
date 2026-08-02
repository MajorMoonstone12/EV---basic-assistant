package com.ev.assistant.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.ev.assistant.service.VoiceAssistantService

/**
 * Restarts EV's listening service after a reboot — but only if the user
 * previously had it running and enabled "start on boot" in Settings
 * (Phase 4). Reading that preference is stubbed here as always-off
 * until the Settings screen lands, to avoid surprising the user with
 * background listening they didn't explicitly opt into.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val prefs = context.getSharedPreferences("ev_settings", Context.MODE_PRIVATE)
        val startOnBoot = prefs.getBoolean("start_on_boot", false)
        if (!startOnBoot) return

        val serviceIntent = Intent(context, VoiceAssistantService::class.java)
        ContextCompat.startForegroundService(context, serviceIntent)
    }
}
