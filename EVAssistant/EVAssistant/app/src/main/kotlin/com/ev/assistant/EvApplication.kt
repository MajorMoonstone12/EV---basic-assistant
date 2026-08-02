package com.ev.assistant

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class EvApplication : Application() {

    companion object {
        const val CHANNEL_SERVICE = "ev_service_channel"
        const val CHANNEL_ALARM = "ev_alarm_channel"
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)

        val serviceChannel = NotificationChannel(
            CHANNEL_SERVICE,
            "EV Listening Service",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows when EV is listening for the wake word"
        }

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARM,
            "EV Alarms & Timers",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Timer and alarm notifications triggered by voice command"
        }

        manager.createNotificationChannel(serviceChannel)
        manager.createNotificationChannel(alarmChannel)
    }
}
