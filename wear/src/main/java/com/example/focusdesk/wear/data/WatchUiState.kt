package com.example.focusdesk.wear.data

enum class WatchSessionStatus {
    IDLE,
    FOCUS_ACTIVE,
    BREAK_ACTIVE,
    WAITING_TO_RESUME,
    ABORTED,
    COMPLETED_ALL_CYCLES
}

data class WatchUiState(
    val isConnected: Boolean = false,
    val status: WatchSessionStatus = WatchSessionStatus.IDLE,
    val profileName: String = "",
    val currentCycle: Int = 1,
    val maxCycles: Int = 1,
    val endTimeMillis: Long = 0L,
    val totalDurationSeconds: Long = 0L,
    val isEmergencyPause: Boolean = false,
    val emergencyEndTimeMillis: Long = 0L,
    val pausedRemainingSeconds: Long = 0L,
    val overtimeStartMillis: Long = 0L,
    val stepsCount: Int = 0,
    val stepGateBypassed: Boolean = false,
    val dndActive: Boolean = false,
    val todayMinutes: Int = 0,
    val lastStatusLabel: String = "Brak sesji",
    val completedFocusMinutes: Int = 0,
    val vibrationMode: String = "ALWAYS",
    val vibrationPattern: String = "STANDARD",
    val updatedAt: Long = 0L
)
