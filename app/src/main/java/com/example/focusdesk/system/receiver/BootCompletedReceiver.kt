package com.example.focusdesk.system.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.focusdesk.data.FocusDeskDatabase
import com.example.focusdesk.data.FocusRepository
import com.example.focusdesk.data.model.SessionStatus
import com.example.focusdesk.system.DndManager
import com.example.focusdesk.system.FocusAlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver: BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = FocusDeskDatabase.getDatabase(context)
                    val repository = FocusRepository(
                        tagProfileDAO = db.tagProfileDao(),
                        focusSessionDAO = db.focusSessionDao()
                    )
                    val alarmScheduler = FocusAlarmScheduler(context)
                    val dndManager = DndManager(context)

                    val sessions = repository.getActiveSessions()
                    if (sessions.isEmpty()) return@launch
                    val now = System.currentTimeMillis()
                    val latest = sessions.first()

                    for(old in sessions.drop(1)){
                        val status = if (old.endTimeMillis <= now) SessionStatus.COMPLETED
                        else SessionStatus.ABORTED_MANUAL
                        repository.finishSession(old.id, status)
                    }



                    if (latest.endTimeMillis <= now) {
                        repository.finishSession(latest.id, SessionStatus.COMPLETED)
                        dndManager.disableDnd()
                    }

                    if (latest.endTimeMillis > now) {
                        if (alarmScheduler.canScheduleExactAlarms()) {
                            val profile = repository.getProfile(latest.tagUid)
                            if (profile != null) {
                                alarmScheduler.scheduleSessionEnd(
                                    endTimeMillis = latest.endTimeMillis,
                                    sessionId = latest.id,
                                    vibrationMode = profile.vibrationMode,
                                    vibrationPattern = profile.vibrationPattern,
                                    enableNotifications = profile.enableNotifications
                                )
                                dndManager.enableDnd(profile.dndMode, profile.muteMedia)
                            } else {
                                alarmScheduler.scheduleSessionEnd(latest.endTimeMillis, latest.id)
                            }
                        }
                    }
                } catch (_: Exception) {

                } finally {
                    pendingResult.finish()
                }
            }
        } else {
            return
        }
    }
}