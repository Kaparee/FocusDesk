package com.example.focusdesk.system.receiver

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Build
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.focusdesk.MainActivity
import com.example.focusdesk.data.FocusDeskDatabase
import com.example.focusdesk.data.FocusRepository
import com.example.focusdesk.data.model.SessionStatus
import com.example.focusdesk.data.model.VibrationMode
import com.example.focusdesk.data.model.VibrationPattern
import com.example.focusdesk.system.DndManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

class FocusAlarmReceiver : BroadcastReceiver() {
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    override fun onReceive(context: Context, intent: Intent) {
        val vibrationMode = intent.getStringExtra("EXTRA_VIBRATION_MODE")
            ?.let { runCatching { VibrationMode.valueOf(it) }.getOrNull() }
            ?: VibrationMode.ALWAYS
        val vibrationPattern = intent.getStringExtra("EXTRA_VIBRATION_PATTERN")
            ?.let { runCatching { VibrationPattern.valueOf(it) }.getOrNull() }
            ?: VibrationPattern.STANDARD
        val enableNotifications = intent.getBooleanExtra("EXTRA_ENABLE_NOTIFICATIONS", true)

        when (intent.action) {
            "ACTION_SESSION_FINISHED" -> {
                val pendingResult = goAsync()
                DndManager(context).disableDnd()
                val success = Intent("ACTION_SESSION_COMPLETED_SUCCESS")
                success.`package` = context.packageName
                context.sendBroadcast(success)

                val willVibrate = shouldVibrate(context, vibrationMode)
                val holdMillis = vibrationHoldMillis(vibrationPattern)
                val wakeLock = if (willVibrate) {
                    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                    pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "FocusDesk:SessionEnd").apply {
                        acquire(holdMillis + 1500L)
                    }
                } else null

                if (willVibrate) {
                    triggerVibration(context, vibrationPattern)
                }
                if (enableNotifications) {
                    showBreakNotification(context)
                }

                val sessionId = intent.getLongExtra("EXTRA_SESSION_ID", -1L)
                if (sessionId < 1) {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                    pendingResult.finish()
                    return
                }

                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val db = FocusDeskDatabase.getDatabase(context)
                        val repository = FocusRepository(
                            tagProfileDAO = db.tagProfileDao(),
                            focusSessionDAO = db.focusSessionDao()
                        )
                        repository.finishSession(sessionId, SessionStatus.COMPLETED)
                        if (willVibrate) delay(holdMillis)
                    } finally {
                        if (wakeLock?.isHeld == true) {
                            wakeLock.release()
                        }
                        pendingResult.finish()
                    }
                }
            }
            "ACTION_BREAK_FINISHED" -> {
                val pendingResult = goAsync()
                val willVibrate = shouldVibrate(context, vibrationMode)
                val holdMillis = vibrationHoldMillis(vibrationPattern)
                val wakeLock = if (willVibrate) {
                    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                    powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "FocusDesk:BreakEnd").apply {
                        acquire(holdMillis + 1500L)
                    }
                } else null

                if (willVibrate) {
                    triggerVibration(context, vibrationPattern)
                }
                if (enableNotifications) {
                    showWorkNotification(context)
                }

                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        if (willVibrate) delay(holdMillis)
                    } finally {
                        if (wakeLock?.isHeld == true) {
                            wakeLock.release()
                        }
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private fun vibrationHoldMillis(pattern: VibrationPattern): Long = when (pattern) {
        VibrationPattern.SHORT -> 1000L
        VibrationPattern.STANDARD -> 4500L
        VibrationPattern.STRONG -> 5800L
    }

    private fun shouldVibrate(context: Context, mode: VibrationMode): Boolean {
        return when (mode) {
            VibrationMode.OFF -> false
            VibrationMode.ALWAYS -> true
            VibrationMode.SCREEN_ON_ONLY -> {
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                powerManager.isInteractive
            }
        }
    }

    private fun triggerVibration(context: Context, pattern: VibrationPattern = VibrationPattern.STANDARD) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                manager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }

            if (!vibrator.hasVibrator()) return

//        CoroutineScope(Dispatchers.IO).launch {
//            for (i in 1..4) {
//                val effect = VibrationEffect.createOneShot(800L, 255)
//                vibrator.vibrate(effect)
//                delay(400)
//            }
//        }
            val (timings, amplitudes) = when (pattern) {
                VibrationPattern.SHORT ->
                    longArrayOf(220, 150, 220) to intArrayOf(220, 0, 220)
                VibrationPattern.STANDARD ->
                    longArrayOf(800, 300, 240, 200, 240, 300, 2000) to intArrayOf(255, 0, 200, 0, 200, 0, 255)
                VibrationPattern.STRONG ->
                    longArrayOf(1200, 250, 600, 250, 600, 250, 2200) to intArrayOf(255, 0, 255, 0, 255, 0, 255)
            }

            val effect =
                if (vibrator.hasAmplitudeControl()) {

                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {

                    VibrationEffect.createWaveform(timings, -1)
                }
            if (effect != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_ALARM)
                        .build()
                    vibrator.vibrate(effect, attrs)
                } else {
                    @Suppress("DEPRECATION")
                    val audioAttrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .build()
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(effect, audioAttrs)
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
        } catch (e: Exception) {
            Log.e("FocusDesk", "Błąd wibracji", e)
        }

    }

    private fun createOpenAppPendingIntent(context: Context): PendingIntent {
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun postReminderNotification(
        context: Context,
        channelId: String,
        channelName: String,
        title: String,
        text: String,
        notificationKey: String
    ) {
        try {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val channel = NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                enableVibration(false)
            }
            notificationManager.createNotificationChannel(channel)

            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(createOpenAppPendingIntent(context))
                .setAutoCancel(true)
                .setOngoing(false)
                .build()

            NotificationManagerCompat.from(context)
                .notify(notificationKey.hashCode(), notification)
        } catch (_: Exception) {
        }
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun showBreakNotification(context: Context) {
        postReminderNotification(
            context = context,
            channelId = "focusdesk_break_v3",
            channelName = "Przerwa w sesji",
            title = "Czas na przerwę",
            text = "FocusDesk kończy blok pracy",
            notificationKey = "focusdesk_break"
        )
    }

    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    private fun showWorkNotification(context: Context) {
        postReminderNotification(
            context = context,
            channelId = "focusdesk_work_v4",
            channelName = "Powrót do pracy",
            title = "Czas wrócić do pracy",
            text = "FocusDesk rozpoczyna kolejny blok pracy",
            notificationKey = "focusdesk_work"
        )
    }
}