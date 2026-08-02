package com.ev.assistant.commands

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ev.assistant.receiver.AlarmReceiver
import java.util.Calendar

/**
 * Schedules one-off timers ("set timer 5 minutes") and clock alarms
 * ("set alarm 7 am") using the system AlarmManager so they fire even
 * if EV's service has been killed.
 */
class AlarmController(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /** Schedules a countdown timer. Returns the trigger time in millis, or null on failure. */
    fun setTimer(durationSeconds: Int, label: String = "EV Timer"): Long? {
        val triggerAtMillis = System.currentTimeMillis() + durationSeconds * 1000L
        val requestCode = triggerAtMillis.toInt()
        return if (schedule(triggerAtMillis, requestCode, label, isAlarm = false)) triggerAtMillis else null
    }

    /** Schedules a clock alarm for the next occurrence of hour:minute (24h). */
    fun setAlarm(hour: Int, minute: Int, label: String = "EV Alarm"): Long? {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            // If that time already passed today, roll to tomorrow.
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        val requestCode = calendar.timeInMillis.toInt()
        return if (schedule(calendar.timeInMillis, requestCode, label, isAlarm = true)) {
            calendar.timeInMillis
        } else null
    }

    private fun schedule(
        triggerAtMillis: Long,
        requestCode: Int,
        label: String,
        isAlarm: Boolean
    ): Boolean {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_LABEL, label)
            putExtra(AlarmReceiver.EXTRA_IS_ALARM, isAlarm)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                // Falls back to an inexact alarm rather than crashing; UI should
                // prompt the user to grant exact-alarm permission in Settings.
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
            true
        } catch (e: SecurityException) {
            false
        }
    }
}
