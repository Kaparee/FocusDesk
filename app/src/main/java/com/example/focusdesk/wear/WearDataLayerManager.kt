package com.example.focusdesk.wear

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class WearStateSnapshot(
    val status: String,
    val profileName: String,
    val currentCycle: Int,
    val maxCycles: Int,
    val endTimeMillis: Long,
    val totalDurationSeconds: Long,
    val isEmergencyPause: Boolean,
    val emergencyEndTimeMillis: Long,
    val pausedRemainingSeconds: Long,
    val overtimeStartMillis: Long,
    val stepsCount: Int,
    val stepGateBypassed: Boolean,
    val dndActive: Boolean,
    val todayMinutes: Int,
    val lastStatusLabel: String,
    val completedFocusMinutes: Int,
    val vibrationMode: String,
    val vibrationPattern: String
)

class WearDataLayerManager(context: Context) {
    private val appContext = context.applicationContext
    private val nodeClient = Wearable.getNodeClient(appContext)
    private val dataClient = Wearable.getDataClient(appContext)

    private val _isWatchConnected = MutableStateFlow(false)
    val isWatchConnected: StateFlow<Boolean> = _isWatchConnected.asStateFlow()

    fun refreshConnectionStatus() {
        nodeClient.connectedNodes
            .addOnSuccessListener { nodes ->
                _isWatchConnected.value = nodes.isNotEmpty()
            }
            .addOnFailureListener { e ->
                Log.w("FocusDeskWear", "Nie udało się sprawdzić węzłów Wear OS", e)
                _isWatchConnected.value = false
            }
    }

    fun pushState(snapshot: WearStateSnapshot) {
        val request = PutDataMapRequest.create(WearProtocol.PATH_STATE).apply {
            dataMap.putString(WearProtocol.KEY_STATUS, snapshot.status)
            dataMap.putString(WearProtocol.KEY_PROFILE_NAME, snapshot.profileName)
            dataMap.putInt(WearProtocol.KEY_CURRENT_CYCLE, snapshot.currentCycle)
            dataMap.putInt(WearProtocol.KEY_MAX_CYCLES, snapshot.maxCycles)
            dataMap.putLong(WearProtocol.KEY_END_TIME_MILLIS, snapshot.endTimeMillis)
            dataMap.putLong(WearProtocol.KEY_TOTAL_DURATION_SECONDS, snapshot.totalDurationSeconds)
            dataMap.putBoolean(WearProtocol.KEY_IS_EMERGENCY_PAUSE, snapshot.isEmergencyPause)
            dataMap.putLong(WearProtocol.KEY_EMERGENCY_END_TIME_MILLIS, snapshot.emergencyEndTimeMillis)
            dataMap.putLong(WearProtocol.KEY_PAUSED_REMAINING_SECONDS, snapshot.pausedRemainingSeconds)
            dataMap.putLong(WearProtocol.KEY_OVERTIME_START_MILLIS, snapshot.overtimeStartMillis)
            dataMap.putInt(WearProtocol.KEY_STEPS_COUNT, snapshot.stepsCount)
            dataMap.putBoolean(WearProtocol.KEY_STEP_GATE_BYPASSED, snapshot.stepGateBypassed)
            dataMap.putBoolean(WearProtocol.KEY_DND_ACTIVE, snapshot.dndActive)
            dataMap.putInt(WearProtocol.KEY_TODAY_MINUTES, snapshot.todayMinutes)
            dataMap.putString(WearProtocol.KEY_LAST_STATUS_LABEL, snapshot.lastStatusLabel)
            val now = System.currentTimeMillis()
            dataMap.putInt(WearProtocol.KEY_COMPLETED_FOCUS_MINUTES, snapshot.completedFocusMinutes)
            dataMap.putString(WearProtocol.KEY_VIBRATION_MODE, snapshot.vibrationMode)
            dataMap.putString(WearProtocol.KEY_VIBRATION_PATTERN, snapshot.vibrationPattern)
            dataMap.putLong(WearProtocol.KEY_SERVER_NOW_MILLIS, now)
            dataMap.putLong(WearProtocol.KEY_UPDATED_AT, now)
        }.asPutDataRequest().setUrgent()

        dataClient.putDataItem(request)
            .addOnFailureListener { e ->
                Log.w("FocusDeskWear", "Nie udało się wysłać stanu do zegarka", e)
            }
    }
}
