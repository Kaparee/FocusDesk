package com.example.focusdesk.wear.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.android.gms.wearable.DataMap
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object WearStateStore {
    private val _state = MutableStateFlow(WatchUiState())
    val state: StateFlow<WatchUiState> = _state.asStateFlow()

    fun updateFromDataMap(dataMap: DataMap): Pair<WatchSessionStatus, WatchSessionStatus> {
        val previousStatus = _state.value.status
        val nextStatus = dataMap.getString(WearProtocol.KEY_STATUS)
            ?.let { runCatching { WatchSessionStatus.valueOf(it) }.getOrNull() }
            ?: WatchSessionStatus.IDLE

        _state.value = WatchUiState(
            isConnected = true,
            status = nextStatus,
            profileName = dataMap.getString(WearProtocol.KEY_PROFILE_NAME).orEmpty(),
            currentCycle = dataMap.getInt(WearProtocol.KEY_CURRENT_CYCLE, 1),
            maxCycles = dataMap.getInt(WearProtocol.KEY_MAX_CYCLES, 1),
            endTimeMillis = dataMap.getLong(WearProtocol.KEY_END_TIME_MILLIS, 0L),
            totalDurationSeconds = dataMap.getLong(WearProtocol.KEY_TOTAL_DURATION_SECONDS, 0L),
            isEmergencyPause = dataMap.getBoolean(WearProtocol.KEY_IS_EMERGENCY_PAUSE, false),
            emergencyEndTimeMillis = dataMap.getLong(WearProtocol.KEY_EMERGENCY_END_TIME_MILLIS, 0L),
            pausedRemainingSeconds = dataMap.getLong(WearProtocol.KEY_PAUSED_REMAINING_SECONDS, 0L),
            overtimeStartMillis = dataMap.getLong(WearProtocol.KEY_OVERTIME_START_MILLIS, 0L),
            stepsCount = dataMap.getInt(WearProtocol.KEY_STEPS_COUNT, 0),
            stepGateBypassed = dataMap.getBoolean(WearProtocol.KEY_STEP_GATE_BYPASSED, false),
            dndActive = dataMap.getBoolean(WearProtocol.KEY_DND_ACTIVE, false),
            todayMinutes = dataMap.getInt(WearProtocol.KEY_TODAY_MINUTES, 0),
            lastStatusLabel = dataMap.getString(WearProtocol.KEY_LAST_STATUS_LABEL) ?: "Brak sesji",
            completedFocusMinutes = dataMap.getInt(WearProtocol.KEY_COMPLETED_FOCUS_MINUTES, 0),
            vibrationMode = dataMap.getString(WearProtocol.KEY_VIBRATION_MODE) ?: "ALWAYS",
            vibrationPattern = dataMap.getString(WearProtocol.KEY_VIBRATION_PATTERN) ?: "STANDARD",
            updatedAt = dataMap.getLong(WearProtocol.KEY_UPDATED_AT, 0L)
        )
        return previousStatus to nextStatus
    }

    fun refreshConnectionOnly(context: Context) {
        val nodeClient = Wearable.getNodeClient(context.applicationContext)
        nodeClient.connectedNodes
            .addOnSuccessListener { nodes ->
                val connected = nodes.isNotEmpty()
                if (_state.value.isConnected != connected) {
                    setConnected(connected)
                }
            }
            .addOnFailureListener {
                setConnected(false)
            }
    }

    fun updateLocalSteps(steps: Int) {
        if (steps > _state.value.stepsCount) {
            _state.value = _state.value.copy(stepsCount = steps)
        }
    }

    fun setConnected(connected: Boolean) {
        _state.value = _state.value.copy(isConnected = connected)
    }

    fun refreshFromPhone(context: Context) {
        val appContext = context.applicationContext
        val nodeClient = Wearable.getNodeClient(appContext)
        val dataClient = Wearable.getDataClient(appContext)

        nodeClient.connectedNodes
            .addOnSuccessListener { nodes ->
                val connected = nodes.isNotEmpty()
                setConnected(connected)
                if (!connected) return@addOnSuccessListener

                val uri = Uri.Builder()
                    .scheme("wear")
                    .authority("*")
                    .path(WearProtocol.PATH_STATE)
                    .build()

                dataClient.getDataItems(uri)
                    .addOnSuccessListener { buffer ->
                        try {
                            var latestMap: DataMap? = null
                            var latestUpdatedAt = -1L
                            for (item in buffer) {
                                val map = DataMapItem.fromDataItem(item).dataMap
                                val updated = map.getLong(WearProtocol.KEY_UPDATED_AT, 0L)
                                if (updated >= latestUpdatedAt) {
                                    latestUpdatedAt = updated
                                    latestMap = map
                                }
                            }
                            if (latestMap != null) {
                                updateFromDataMap(latestMap)
                            }
                        } finally {
                            buffer.release()
                        }
                    }
                    .addOnFailureListener { e ->
                        Log.w("FocusDeskWear", "Nie udało się odczytać stanu z DataClient", e)
                    }
            }
            .addOnFailureListener { e ->
                Log.w("FocusDeskWear", "Brak połączenia z telefonem", e)
                setConnected(false)
            }
    }
}
