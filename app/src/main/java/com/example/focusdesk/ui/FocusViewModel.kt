package com.example.focusdesk.ui

import android.app.Application
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusdesk.data.FocusDeskDatabase
import com.example.focusdesk.data.FocusRepository
import com.example.focusdesk.data.model.FocusSession
import com.example.focusdesk.data.model.SessionStatus
import com.example.focusdesk.data.model.TagProfile
import com.example.focusdesk.data.model.VibrationMode
import com.example.focusdesk.data.model.VibrationPattern
import com.example.focusdesk.nfc.TagProvisionResult
import com.example.focusdesk.system.DndManager
import com.example.focusdesk.system.FocusAlarmScheduler
import com.example.focusdesk.wear.WearActionBus
import com.example.focusdesk.wear.WearDataLayerManager
import com.example.focusdesk.wear.WearProtocol
import com.example.focusdesk.wear.WearStateSnapshot
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class FocusViewModel(application: Application) : AndroidViewModel(application) {
    private val context = getApplication<Application>().applicationContext
    private val prefs = context.getSharedPreferences("focusdesk_wellness", Context.MODE_PRIVATE)
    private val database = FocusDeskDatabase.getDatabase(context)
    private val repository = FocusRepository(database.tagProfileDao(), database.focusSessionDao())
    private val dndManager = DndManager(context)
    private val alarmScheduler = FocusAlarmScheduler(context)
    private val wearManager = WearDataLayerManager(context)

    private var activeSessionId: Long = -1L
    private var endTimeMillis: Long = -1L
    private var emergencyEndTimeMillis: Long = 0L
    private var overtimeStartMillis: Long = 0L
    private var currentCycle: Int = 1
    private var activeProfile: TagProfile? = null
    private var isStartingWorkBlock: Boolean = false
    private var lastTodayMinutes: Int = 0
    private var lastStatusLabel: String = "Brak sesji"

    private var timerJob: Job? = null
    private var emergencyTimerJob: Job? = null
    private var activeBlockStartMillis: Long = 0L
    private var pausedFocusRemainingMillis: Long = 0L
    private var completedFocusSecondsAcc: Long = 0L
    private var completedBlocksAcc: Int = 0

    private val _uiState = MutableStateFlow(FocusUiState(waterCountToday = loadWaterCountToday()))
    val uiState = _uiState.asStateFlow()

    val profiles: StateFlow<List<TagProfile>> = repository.allProfiles.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val sessions: StateFlow<List<FocusSession>> = repository.allSessions.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val wearConnected: StateFlow<Boolean> = wearManager.isWatchConnected

    private val _wearSessionStarted = MutableSharedFlow<Long>(extraBufferCapacity = 4)
    val wearSessionStarted: SharedFlow<Long> = _wearSessionStarted.asSharedFlow()

    init {
        wearManager.refreshConnectionStatus()
        observeWearActions()
        observeSessionsForWear()
        restoreActiveSessionIfNeeded()
    }

    fun refreshWearConnection() {
        wearManager.refreshConnectionStatus()
    }

    private fun observeWearActions() {
        viewModelScope.launch {
            WearActionBus.actions.collect { event ->
                when (event.path) {
                    WearProtocol.PATH_ACTION_EMERGENCY_STOP -> {
                        onManualAbort()
                    }
                    WearProtocol.PATH_ACTION_RETURN_TO_WORK -> {
                        resumeFromBreakNow { sessionId ->
                            _wearSessionStarted.tryEmit(sessionId)
                        }
                    }
                    WearProtocol.PATH_ACTION_RETURN_HOME -> {
                        if (_uiState.value.status == FocusStatus.ABORTED ||
                            _uiState.value.status == FocusStatus.COMPLETED_ALL_CYCLES
                        ) {
                            resetToIdle()
                        }
                    }
                    WearProtocol.PATH_ACTION_STEPS -> {
                        updateStepsCount(maxOf(_uiState.value.stepsCount, event.intPayload))
                    }
                }
            }
        }
    }

    private fun observeSessionsForWear() {
        viewModelScope.launch {
            repository.allSessions.collect { list ->
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val todayStart = cal.timeInMillis
                val todaySec = list
                    .filter { it.startTimeMillis >= todayStart && it.status != SessionStatus.ACTIVE }
                    .sumOf { it.actualDurationSeconds }
                lastTodayMinutes = (todaySec / 60f).roundToInt()

                val latestFinished = list.firstOrNull { it.status != SessionStatus.ACTIVE }
                lastStatusLabel = when (latestFinished?.status) {
                    SessionStatus.COMPLETED -> "Ukończona"
                    SessionStatus.ABORTED_PHONE_LIFTED -> "Podniesiono"
                    SessionStatus.ABORTED_MANUAL -> "Ręcznie"
                    SessionStatus.ABORTED_EMERGENCY_TIMEOUT -> "Limit 3 min"
                    else -> "Brak sesji"
                }
                syncStateToWear()
            }
        }
    }

    private fun syncStateToWear() {
        val state = _uiState.value
        wearManager.pushState(
            WearStateSnapshot(
                status = state.status.name,
                profileName = state.profileName,
                currentCycle = state.currentCycle,
                maxCycles = state.maxCycles,
                endTimeMillis = if (state.status == FocusStatus.FOCUS_ACTIVE || state.status == FocusStatus.BREAK_ACTIVE) {
                    endTimeMillis
                } else 0L,
                totalDurationSeconds = state.totalDurationSeconds,
                isEmergencyPause = state.isEmergencyPauseActive,
                emergencyEndTimeMillis = if (state.isEmergencyPauseActive) emergencyEndTimeMillis else 0L,
                pausedRemainingSeconds = if (state.isEmergencyPauseActive) {
                    (pausedFocusRemainingMillis + 999L) / 1000L
                } else 0L,
                overtimeStartMillis = if (state.status == FocusStatus.WAITING_TO_RESUME) overtimeStartMillis else 0L,
                stepsCount = state.stepsCount,
                stepGateBypassed = state.stepGateBypassed,
                dndActive = state.status == FocusStatus.FOCUS_ACTIVE,
                todayMinutes = lastTodayMinutes,
                lastStatusLabel = lastStatusLabel,
                completedFocusMinutes = state.completedFocusMinutes,
                vibrationMode = (activeProfile?.vibrationMode ?: VibrationMode.ALWAYS).name,
                vibrationPattern = (activeProfile?.vibrationPattern ?: VibrationPattern.STANDARD).name
            )
        )
    }

    private fun todayKey(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    private fun loadWaterCountToday(): Int {
        val savedDay = prefs.getString("water_day", null)
        return if (savedDay == todayKey()) prefs.getInt("water_count", 0).coerceIn(0, 8) else 0
    }

    fun addWaterGlass() {
        val current = loadWaterCountToday()
        val updated = (current + 1).coerceAtMost(8)
        prefs.edit()
            .putString("water_day", todayKey())
            .putInt("water_count", updated)
            .apply()
        _uiState.value = _uiState.value.copy(waterCountToday = updated)
    }

    fun updateStepsCount(steps: Int) {
        if (_uiState.value.status != FocusStatus.BREAK_ACTIVE) return
        val safeSteps = maxOf(_uiState.value.stepsCount, steps.coerceAtLeast(0))
        if (safeSteps == _uiState.value.stepsCount) return
        _uiState.value = _uiState.value.copy(stepsCount = safeSteps)
        syncStateToWear()
    }

    fun toggleStepGateBypass() {
        _uiState.value = _uiState.value.copy(stepGateBypassed = !_uiState.value.stepGateBypassed)
        syncStateToWear()
    }

    fun onTagScanned(uid: String, onSessionCreated: (Long) -> Unit) {
        if (isStartingWorkBlock) return

        if (_uiState.value.isEmergencyPauseActive && _uiState.value.status == FocusStatus.FOCUS_ACTIVE) {
            if (activeProfile?.tagUid == uid) {
                resumeFromEmergencyPause(onSessionCreated)
            }
            return
        }

        if (activeSessionId > 0 || _uiState.value.status == FocusStatus.FOCUS_ACTIVE) {
            if (activeSessionId > 0 && _uiState.value.status == FocusStatus.FOCUS_ACTIVE && activeProfile?.tagUid == uid) {
                onSessionCreated(activeSessionId)
            }
            return
        }

        if (_uiState.value.status == FocusStatus.BREAK_ACTIVE) return

        if (_uiState.value.status == FocusStatus.WAITING_TO_RESUME) {
            val maxCycles = activeProfile?.totalCycles ?: 4
            if (currentCycle < maxCycles) {
                val profile = activeProfile ?: return
                val nextCycle = currentCycle + 1
                isStartingWorkBlock = true
                viewModelScope.launch { startWorkBlock(profile, nextCycle, onSessionCreated) }
                return
            }
            resetToIdle()
            return
        }

        isStartingWorkBlock = true
        viewModelScope.launch {
            val existingProfile = repository.getProfile(uid)
            if (existingProfile == null) {
                isStartingWorkBlock = false
                _uiState.value = _uiState.value.copy(pendingNewTagUid = uid)
                return@launch
            }

            activeProfile = existingProfile
            startWorkBlock(existingProfile, 1, onSessionCreated)
        }
    }

    private suspend fun startWorkBlock(
        profile: TagProfile,
        targetCycle: Int,
        onSessionCreated: (Long) -> Unit
    ) {
        try {
            alarmScheduler.cancelBreakAlarm()
            emergencyTimerJob?.cancel()
            val now = System.currentTimeMillis()
            val penalty = if (profile.overtimePenaltyEnabled) _uiState.value.overtimeSeconds else 0L
            val durationSeconds = (profile.workDurationMinutes * 60L) + penalty
            endTimeMillis = now + (durationSeconds * 1000L)
            activeBlockStartMillis = now
            pausedFocusRemainingMillis = 0L

            if (targetCycle == 1) {
                completedFocusSecondsAcc = 0L
                completedBlocksAcc = 0
            }

            val session = FocusSession(
                tagUid = profile.tagUid,
                profileName = profile.name,
                startTimeMillis = now,
                endTimeMillis = endTimeMillis,
                plannedDurationSeconds = profile.workDurationMinutes * 60,
                actualDurationSeconds = 0,
                status = SessionStatus.ACTIVE,
                cycleNumber = targetCycle
            )

            val sessionId = repository.recordSession(session)

            currentCycle = targetCycle
            activeSessionId = sessionId
            activeProfile = profile

            dndManager.enableDnd(profile.dndMode, profile.muteMedia)
            alarmScheduler.scheduleSessionEnd(
                endTimeMillis = endTimeMillis,
                sessionId = sessionId,
                vibrationMode = profile.vibrationMode,
                vibrationPattern = profile.vibrationPattern,
                enableNotifications = profile.enableNotifications
            )

            _uiState.value = _uiState.value.copy(
                status = FocusStatus.FOCUS_ACTIVE,
                remainingTimeSeconds = durationSeconds,
                totalDurationSeconds = durationSeconds,
                profileName = profile.name,
                dndMode = profile.dndMode,
                muteMedia = profile.muteMedia,
                overtimePenaltyEnabled = profile.overtimePenaltyEnabled,
                currentCycle = currentCycle,
                maxCycles = profile.totalCycles,
                overtimeSeconds = 0L,
                lastPenaltySeconds = penalty,
                lastAbortReason = null,
                lastPlannedMinutes = profile.workDurationMinutes,
                isEmergencyPauseActive = false,
                emergencyRemainingSeconds = EMERGENCY_MAX_SECONDS,
                stepsCount = 0,
                stepGateBypassed = false,
                waterCountToday = loadWaterCountToday()
            )

            onSessionCreated(sessionId)
            syncStateToWear()
            startTimer()
        } finally {
            isStartingWorkBlock = false
        }
    }

    fun toggleEmergencyPause(onResumed: (Long) -> Unit, onPaused: () -> Unit) {
        if (_uiState.value.status != FocusStatus.FOCUS_ACTIVE) return
        if (_uiState.value.isEmergencyPauseActive) {
            resumeFromEmergencyPause(onResumed)
        } else {
            onPaused()
            startEmergencyPause()
        }
    }

    private fun startEmergencyPause() {
        if (_uiState.value.status != FocusStatus.FOCUS_ACTIVE || _uiState.value.isEmergencyPauseActive) return
        timerJob?.cancel()
        pausedFocusRemainingMillis = maxOf(1000L, endTimeMillis - System.currentTimeMillis())
        alarmScheduler.cancelSessionAlarm(activeSessionId)

        emergencyEndTimeMillis = System.currentTimeMillis() + EMERGENCY_MAX_SECONDS * 1000L
        _uiState.value = _uiState.value.copy(
            isEmergencyPauseActive = true,
            emergencyRemainingSeconds = EMERGENCY_MAX_SECONDS
        )
        syncStateToWear()

        emergencyTimerJob?.cancel()
        emergencyTimerJob = viewModelScope.launch {
            while (_uiState.value.isEmergencyPauseActive && _uiState.value.status == FocusStatus.FOCUS_ACTIVE) {
                val remMillis = emergencyEndTimeMillis - System.currentTimeMillis()
                val remSeconds = maxOf(0L, (remMillis + 999L) / 1000L)
                _uiState.value = _uiState.value.copy(emergencyRemainingSeconds = remSeconds)
                if (remMillis <= 0L) {
                    abortActiveSession(SessionStatus.ABORTED_EMERGENCY_TIMEOUT)
                    break
                }
                delay(250)
            }
        }
    }

    private fun resumeFromEmergencyPause(onSessionCreated: (Long) -> Unit) {
        if (!_uiState.value.isEmergencyPauseActive || _uiState.value.status != FocusStatus.FOCUS_ACTIVE) return
        emergencyTimerJob?.cancel()
        val profile = activeProfile
        val remainingMillis = pausedFocusRemainingMillis.coerceAtLeast(1000L)
        endTimeMillis = System.currentTimeMillis() + remainingMillis
        pausedFocusRemainingMillis = 0L

        if (profile != null && activeSessionId > 0) {
            alarmScheduler.scheduleSessionEnd(
                endTimeMillis = endTimeMillis,
                sessionId = activeSessionId,
                vibrationMode = profile.vibrationMode,
                vibrationPattern = profile.vibrationPattern,
                enableNotifications = profile.enableNotifications
            )
            onSessionCreated(activeSessionId)
        }

        _uiState.value = _uiState.value.copy(
            isEmergencyPauseActive = false,
            emergencyRemainingSeconds = EMERGENCY_MAX_SECONDS,
            remainingTimeSeconds = (remainingMillis + 999L) / 1000L
        )
        emergencyEndTimeMillis = 0L
        syncStateToWear()
        startTimer()
    }

    fun resumeFromBreakNow(onSessionCreated: (Long) -> Unit) {
        val status = _uiState.value.status
        if (status != FocusStatus.BREAK_ACTIVE && status != FocusStatus.WAITING_TO_RESUME) return
        val profile = activeProfile ?: return
        val maxCycles = profile.totalCycles
        if (currentCycle >= maxCycles) {
            finishCycleEarly()
            return
        }
        if (isStartingWorkBlock) return
        timerJob?.cancel()
        alarmScheduler.cancelBreakAlarm()
        val nextCycle = currentCycle + 1
        isStartingWorkBlock = true
        viewModelScope.launch { startWorkBlock(profile, nextCycle, onSessionCreated) }
    }

    private fun startTimer() {
        timerJob?.cancel()

        timerJob = viewModelScope.launch {
            while (true) {
                val remainingMillis = endTimeMillis - System.currentTimeMillis()
                val remainingTime = maxOf(0L, (remainingMillis + 999L) / 1000L)
                _uiState.value = _uiState.value.copy(remainingTimeSeconds = remainingTime)
                if (remainingMillis <= 0L) {
                    onSessionCompleted()
                    break
                }
                delay(250)
            }
        }
    }

    fun onPhoneLifted() {
        if (_uiState.value.isEmergencyPauseActive) return
        abortActiveSession(SessionStatus.ABORTED_PHONE_LIFTED)
    }

    private fun abortActiveSession(status: SessionStatus) {
        if (_uiState.value.status != FocusStatus.FOCUS_ACTIVE) return
        timerJob?.cancel()
        emergencyTimerJob?.cancel()
        alarmScheduler.cancelSessionAlarm(activeSessionId)
        dndManager.disableDnd()

        val fallbackSessionId = activeSessionId
        val actualSeconds = if (activeBlockStartMillis > 0L) {
            maxOf(0L, (System.currentTimeMillis() - activeBlockStartMillis) / 1000L)
        } else {
            maxOf(0L, _uiState.value.totalDurationSeconds - _uiState.value.remainingTimeSeconds)
        }
        viewModelScope.launch {
            if (fallbackSessionId > 0) {
                repository.finishSession(fallbackSessionId, status)
            }
        }

        _uiState.value = _uiState.value.copy(
            status = FocusStatus.ABORTED,
            remainingTimeSeconds = 0L,
            isEmergencyPauseActive = false,
            lastAbortReason = status,
            lastActualSeconds = actualSeconds
        )
        activeSessionId = -1L
        emergencyEndTimeMillis = 0L
        overtimeStartMillis = 0L
        syncStateToWear()
    }

    fun onSessionCompleted() {
        if (_uiState.value.status != FocusStatus.FOCUS_ACTIVE) return
        timerJob?.cancel()
        emergencyTimerJob?.cancel()

        val completedSessionID = activeSessionId
        activeSessionId = -1L
        val finishedDuration = if (activeBlockStartMillis > 0L) {
            maxOf(0L, (System.currentTimeMillis() - activeBlockStartMillis) / 1000L)
        } else {
            (activeProfile?.workDurationMinutes ?: 0) * 60L
        }
        completedFocusSecondsAcc += finishedDuration
        completedBlocksAcc += 1

        dndManager.disableDnd()

        val totalCycles = activeProfile?.totalCycles ?: _uiState.value.maxCycles
        if (currentCycle >= totalCycles) {
            if (completedSessionID > 0) {
                alarmScheduler.cancelSessionAlarm(completedSessionID)
            }
            alarmScheduler.cancelBreakAlarm()
            runCatching {
                NotificationManagerCompat.from(context).cancel("focusdesk_break".hashCode())
            }
            _uiState.value = _uiState.value.copy(
                status = FocusStatus.COMPLETED_ALL_CYCLES,
                remainingTimeSeconds = 0L,
                isEmergencyPauseActive = false,
                completedBlocksCount = completedBlocksAcc,
                completedFocusMinutes = (completedFocusSecondsAcc / 60f).roundToInt().coerceAtLeast(
                    if (completedFocusSecondsAcc > 0L) 1 else 0
                ),
                waterCountToday = loadWaterCountToday(),
                sessionFocusRate = 100,
                sessionFocusRateDelta = 0
            )
            syncStateToWear()
            viewModelScope.launch {
                if (completedSessionID > 0) {
                    repository.finishSession(completedSessionID, SessionStatus.COMPLETED)
                }
                val rate = computeTodayFocusRate()
                _uiState.value = _uiState.value.copy(sessionFocusRate = rate)
            }
            return
        }

        viewModelScope.launch {
            if (completedSessionID > 0) {
                repository.finishSession(completedSessionID, SessionStatus.COMPLETED)
            }
        }

        val breakSeconds = (activeProfile?.breakDurationMinutes ?: 5) * 60L
        endTimeMillis = System.currentTimeMillis() + (breakSeconds * 1000L)
        val warningSeconds = activeProfile?.breakWarningSeconds ?: 10
        val breakWarningMillis = if (warningSeconds > 0 && breakSeconds > warningSeconds) {
            endTimeMillis - (warningSeconds * 1000L)
        } else {
            endTimeMillis
        }
        alarmScheduler.scheduleBreakEnd(
            breakEndTimeMillis = breakWarningMillis,
            vibrationMode = activeProfile?.vibrationMode ?: VibrationMode.ALWAYS,
            vibrationPattern = activeProfile?.vibrationPattern ?: VibrationPattern.STANDARD,
            enableNotifications = activeProfile?.enableNotifications ?: true
        )
        val inactivityAlert = (completedFocusSecondsAcc / 60L) >= 60L
        _uiState.value = _uiState.value.copy(
            status = FocusStatus.BREAK_ACTIVE,
            remainingTimeSeconds = breakSeconds,
            totalDurationSeconds = breakSeconds,
            isEmergencyPauseActive = false,
            inactivityAlertActive = inactivityAlert,
            stepsCount = 0,
            stepGateBypassed = false,
            waterCountToday = loadWaterCountToday()
        )
        overtimeStartMillis = 0L
        syncStateToWear()
        startBreakTimer()
    }

    private suspend fun computeTodayFocusRate(): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStart = cal.timeInMillis
        val todayFinished = repository.allSessions.first().filter {
            it.startTimeMillis >= todayStart && it.status != SessionStatus.ACTIVE
        }
        if (todayFinished.isEmpty()) return 100
        val completed = todayFinished.count { it.status == SessionStatus.COMPLETED }
        return ((completed.toFloat() / todayFinished.size.toFloat()) * 100f).roundToInt()
    }

    private fun startBreakTimer() {
        timerJob?.cancel()

        timerJob = viewModelScope.launch {
            while (_uiState.value.status == FocusStatus.BREAK_ACTIVE) {
                val remainingMillis = endTimeMillis - System.currentTimeMillis()
                val remainingTime = maxOf(0L, (remainingMillis + 999L) / 1000L)
                _uiState.value = _uiState.value.copy(remainingTimeSeconds = remainingTime)
                if (remainingMillis <= 0L) {
                    val breakEndMillis = System.currentTimeMillis()
                    overtimeStartMillis = breakEndMillis
                    _uiState.value = _uiState.value.copy(status = FocusStatus.WAITING_TO_RESUME)
                    syncStateToWear()
                    while (_uiState.value.status == FocusStatus.WAITING_TO_RESUME) {
                        val overtime = if (activeProfile?.overtimePenaltyEnabled != false) {
                            (System.currentTimeMillis() - breakEndMillis) / 1000L
                        } else {
                            0L
                        }
                        _uiState.value = _uiState.value.copy(overtimeSeconds = overtime)
                        delay(500)
                    }
                    break
                }
                delay(250)
            }
        }
    }

    fun onManualAbort() {
        abortActiveSession(SessionStatus.ABORTED_MANUAL)
    }

    fun resetToIdle() {
        alarmScheduler.cancelBreakAlarm()
        timerJob?.cancel()
        emergencyTimerJob?.cancel()
        activeProfile = null
        activeSessionId = -1L
        endTimeMillis = -1L
        currentCycle = 1
        isStartingWorkBlock = false
        activeBlockStartMillis = 0L
        pausedFocusRemainingMillis = 0L
        completedFocusSecondsAcc = 0L
        completedBlocksAcc = 0
        emergencyEndTimeMillis = 0L
        overtimeStartMillis = 0L
        _uiState.value = FocusUiState(waterCountToday = loadWaterCountToday())
        syncStateToWear()
    }

    private fun restoreActiveSessionIfNeeded() {
        viewModelScope.launch {
            val sessions = repository.getActiveSessions()
            if (sessions.isEmpty()) return@launch
            val latest = sessions.first()
            val now = System.currentTimeMillis()
            for (old in sessions.drop(1)) {
                val status = if (old.endTimeMillis <= now) SessionStatus.COMPLETED else SessionStatus.ABORTED_MANUAL
                repository.finishSession(old.id, status)
            }
            if (latest.endTimeMillis <= now) {
                repository.finishSession(latest.id, SessionStatus.COMPLETED)
                dndManager.disableDnd()
                return@launch
            }
            val profile = repository.getProfile(latest.tagUid)
            if (profile == null) {
                repository.finishSession(latest.id, SessionStatus.ABORTED_MANUAL)
                dndManager.disableDnd()
                return@launch
            }
            activeSessionId = latest.id
            endTimeMillis = latest.endTimeMillis
            activeBlockStartMillis = latest.startTimeMillis
            currentCycle = latest.cycleNumber
            activeProfile = profile

            val remaining = maxOf(1L, (latest.endTimeMillis - now) / 1000L)
            val total = maxOf(remaining, (latest.endTimeMillis - latest.startTimeMillis) / 1000L)
            alarmScheduler.scheduleSessionEnd(
                endTimeMillis = latest.endTimeMillis,
                sessionId = latest.id,
                vibrationMode = profile.vibrationMode,
                vibrationPattern = profile.vibrationPattern,
                enableNotifications = profile.enableNotifications
            )
            _uiState.value = _uiState.value.copy(
                status = FocusStatus.FOCUS_ACTIVE,
                remainingTimeSeconds = remaining,
                totalDurationSeconds = total,
                profileName = latest.profileName,
                dndMode = profile.dndMode,
                muteMedia = profile.muteMedia,
                overtimePenaltyEnabled = profile.overtimePenaltyEnabled,
                currentCycle = latest.cycleNumber,
                maxCycles = profile.totalCycles,
                overtimeSeconds = 0L,
                lastPlannedMinutes = profile.workDurationMinutes,
                waterCountToday = loadWaterCountToday()
            )
            startTimer()
        }
    }

    fun saveProfile(profile: TagProfile) {
        viewModelScope.launch {
            repository.saveProfile(profile.copy(updatedAt = System.currentTimeMillis()))
            dismissNewTagPrompt()
        }
    }

    fun deleteProfile(profile: TagProfile) {
        viewModelScope.launch {
            repository.deleteProfile(profile)
            if (activeProfile?.tagUid == profile.tagUid) activeProfile = null
        }
    }

    fun dismissNewTagPrompt() {
        _uiState.value = _uiState.value.copy(
            pendingNewTagUid = null,
            provisioningWarning = false,
            provisioningMessage = null
        )
    }

    fun startPairingMode() {
        if (_uiState.value.status == FocusStatus.FOCUS_ACTIVE) return
        _uiState.value = _uiState.value.copy(
            isPairingMode = true,
            provisioningMessage = null,
            provisioningWarning = false
        )
    }

    fun cancelPairingMode() {
        _uiState.value = _uiState.value.copy(isPairingMode = false)
    }

    fun onTagProvisioned(result: TagProvisionResult) {
        _uiState.value = _uiState.value.copy(
            isPairingMode = false,
            pendingNewTagUid = result.tagUid,
            provisioningMessage = result.message,
            provisioningWarning = !result.autoLaunchEnabled
        )
    }

    fun clearSessionHistory() {
        viewModelScope.launch {
            repository.clearAllSessions()
        }
    }

    fun finishCycleEarly() {
        if (_uiState.value.status != FocusStatus.BREAK_ACTIVE &&
            _uiState.value.status != FocusStatus.WAITING_TO_RESUME
        ) return
        alarmScheduler.cancelBreakAlarm()
        timerJob?.cancel()
        dndManager.disableDnd()
        _uiState.value = _uiState.value.copy(
            status = FocusStatus.COMPLETED_ALL_CYCLES,
            completedBlocksCount = completedBlocksAcc,
            completedFocusMinutes = (completedFocusSecondsAcc / 60f).roundToInt().coerceAtLeast(
                if (completedFocusSecondsAcc > 0L) 1 else 0
            ),
            waterCountToday = loadWaterCountToday(),
            sessionFocusRate = 100,
            sessionFocusRateDelta = 0
        )
        overtimeStartMillis = 0L
        syncStateToWear()
        viewModelScope.launch {
            val rate = computeTodayFocusRate()
            _uiState.value = _uiState.value.copy(sessionFocusRate = rate)
        }
    }

    companion object {
        const val EMERGENCY_MAX_SECONDS = 180L
    }
}
