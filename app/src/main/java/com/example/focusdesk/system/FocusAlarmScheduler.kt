package com.example.focusdesk.system

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.app.PendingIntent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.focusdesk.MainActivity
import com.example.focusdesk.data.model.VibrationMode
import com.example.focusdesk.data.model.VibrationPattern
import com.example.focusdesk.system.receiver.FocusAlarmReceiver

class FocusAlarmScheduler(private val context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                alarmManager.canScheduleExactAlarms()
    }

    fun openExactAlarmSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        }
        context.startActivity(intent)
    }

    fun scheduleSessionEnd(
        endTimeMillis: Long,
        sessionId: Long,
        vibrationMode: VibrationMode = VibrationMode.ALWAYS,
        vibrationPattern: VibrationPattern = VibrationPattern.STANDARD,
        enableNotifications: Boolean = true
    ): Boolean {
        if (!canScheduleExactAlarms()) return false

        val intent = Intent(context, FocusAlarmReceiver::class.java)
        intent.action = "ACTION_SESSION_FINISHED"
        intent.putExtra("EXTRA_SESSION_ID", sessionId)
        intent.putExtra("EXTRA_VIBRATION_MODE", vibrationMode.name)
        intent.putExtra("EXTRA_VIBRATION_PATTERN", vibrationPattern.name)
        intent.putExtra("EXTRA_ENABLE_NOTIFICATIONS", enableNotifications)
        val pendingIntent = PendingIntent.getBroadcast(context,
            sessionId.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        try {
            if (vibrationMode == VibrationMode.ALWAYS) {
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(endTimeMillis, createShowAppPendingIntent()),
                    pendingIntent
                )
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endTimeMillis, pendingIntent)
            }
            return true
        } catch (e: SecurityException) {
            return false
        }
    }

    fun cancelSessionAlarm(sessionId: Long) {
        val intent = Intent(context, FocusAlarmReceiver::class.java)
        intent.action = "ACTION_SESSION_FINISHED"
        intent.putExtra("EXTRA_SESSION_ID", sessionId)
        val pendingIntent = PendingIntent.getBroadcast(context,
            sessionId.toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarmManager.cancel(pendingIntent)
    }

    fun scheduleBreakEnd(
        breakEndTimeMillis: Long,
        vibrationMode: VibrationMode = VibrationMode.ALWAYS,
        vibrationPattern: VibrationPattern = VibrationPattern.STANDARD,
        enableNotifications: Boolean = true
    ): Boolean {
        if (!canScheduleExactAlarms()) return false

        val intent = Intent(context, FocusAlarmReceiver::class.java)
        intent.action = "ACTION_BREAK_FINISHED"
        intent.putExtra("EXTRA_VIBRATION_MODE", vibrationMode.name)
        intent.putExtra("EXTRA_VIBRATION_PATTERN", vibrationPattern.name)
        intent.putExtra("EXTRA_ENABLE_NOTIFICATIONS", enableNotifications)
        val pendingIntent = PendingIntent.getBroadcast(context,
            -999, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        try {
            if (vibrationMode == VibrationMode.ALWAYS) {
                val alarmClockInfo = AlarmManager.AlarmClockInfo(breakEndTimeMillis, createShowAppPendingIntent())
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            } else {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, breakEndTimeMillis, pendingIntent)
            }
            return true
        } catch (e: SecurityException) {
            return false
        }
    }

    private fun createShowAppPendingIntent(): PendingIntent {
        return PendingIntent.getActivity(
            context,
            -998,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun cancelBreakAlarm() {
        val intent = Intent(context, FocusAlarmReceiver::class.java)
        intent.action = "ACTION_BREAK_FINISHED"
        val pendingIntent = PendingIntent.getBroadcast(context,
            -999, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarmManager.cancel(pendingIntent)
    }
}