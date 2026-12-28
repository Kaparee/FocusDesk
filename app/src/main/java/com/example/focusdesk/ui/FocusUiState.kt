package com.example.focusdesk.ui

import com.example.focusdesk.data.model.DndRuleMode
import com.example.focusdesk.data.model.SessionStatus

enum class FocusStatus {
    IDLE,
    FOCUS_ACTIVE,
    BREAK_ACTIVE,
    WAITING_TO_RESUME,
    ABORTED,
    COMPLETED_ALL_CYCLES
}

data class FocusUiState(
    val status: FocusStatus = FocusStatus.IDLE,
    val remainingTimeSeconds: Long = 0L,
    val totalDurationSeconds: Long = 0L,
    val profileName: String = "",
    val dndMode: DndRuleMode = DndRuleMode.PRIORITY_ONLY,
    val muteMedia: Boolean = true,
    val overtimePenaltyEnabled: Boolean = true,
    val currentCycle: Int = 1,
    val maxCycles: Int = 1,
    val overtimeSeconds: Long = 0L,
    val lastPenaltySeconds: Long = 0L,
    val lastAbortReason: SessionStatus? = null,
    val lastPlannedMinutes: Int = 0,
    val lastActualSeconds: Long = 0L,
    val completedBlocksCount: Int = 0,
    val completedFocusMinutes: Int = 0,
    val isEmergencyPauseActive: Boolean = false,
    val emergencyRemainingSeconds: Long = 180L,
    val waterCountToday: Int = 0,
    val inactivityAlertActive: Boolean = false,
    val stepsCount: Int = 0,
    val stepGateBypassed: Boolean = false,
    val sessionFocusRate: Int = 0,
    val sessionFocusRateDelta: Int = 0,
    val pendingNewTagUid: String? = null,
    val isPairingMode: Boolean = false,
    val provisioningMessage: String? = null,
    val provisioningWarning: Boolean = false
)
