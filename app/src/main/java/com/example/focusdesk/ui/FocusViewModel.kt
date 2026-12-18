package com.example.focusdesk.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusdesk.data.FocusDeskDatabase
import com.example.focusdesk.data.FocusRepository
import com.example.focusdesk.data.model.DndRuleMode
import com.example.focusdesk.data.model.FocusSession
import com.example.focusdesk.data.model.SessionStatus
import com.example.focusdesk.data.model.TagProfile
import com.example.focusdesk.nfc.TagProvisionResult
import com.example.focusdesk.system.DndManager
import com.example.focusdesk.system.FocusAlarmScheduler
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FocusViewModel(application: Application) : AndroidViewModel(application) {
    private val context = getApplication<Application>().applicationContext
    private val database = FocusDeskDatabase.getDatabase(context)
    private val repository = FocusRepository(database.tagProfileDao(), database.focusSessionDao())
    private val dndManager = DndManager(context)
    private val alarmScheduler= FocusAlarmScheduler(context)
    private var activeSessionId: Long = -1L
    private var endTimeMillis: Long = -1L

    private var currentCycle: Int = 1
    private var activeProfile: TagProfile? = null
    private val _uiState = MutableStateFlow(FocusUiState())
    val uiState = _uiState.asStateFlow()

    val profiles: StateFlow<List<TagProfile>> = repository.allProfiles.stateIn(viewModelScope,
        SharingStarted.WhileSubscribed(5000), emptyList())

    private var timerJob: Job? = null

    init { restoreActiveSessionIfNeeded() }

    fun onTagScanned(uid: String, onSessionCreated: (Long) -> Unit) {
        if (activeSessionId >0 || _uiState.value.status == FocusStatus.FOCUS_ACTIVE) {
            if (activeSessionId > 0 && _uiState.value.status == FocusStatus.FOCUS_ACTIVE && activeProfile?.tagUid == uid) {
                onSessionCreated(activeSessionId)
            }
            return
        }
        if (_uiState.value.status == FocusStatus.WAITING_TO_RESUME) {
            if (currentCycle < (activeProfile?.totalCycles ?: 4)) {
                val profile = activeProfile ?: return
                currentCycle++
                viewModelScope.launch { startWorkBlock(profile, onSessionCreated) }
                return
            }
            if (currentCycle >= (activeProfile?.totalCycles ?: 4)) {
                resetToIdle()
                return
            }
        }
        viewModelScope.launch {
            currentCycle = 1
            val existingProfile = repository.getProfile(uid)
            val profile = if (existingProfile == null) {
//                val newProfile = TagProfile(
//                    tagUid = uid,
//                    name = "Biurko",
//                    workDurationMinutes = 1,
//                    breakDurationMinutes = 1,
//                    dndMode = DndRuleMode.PRIORITY_ONLY,
//                    muteMedia = true,
//                    totalCycles = 2,
//                )
//                repository.saveProfile(newProfile)
//                newProfile
                _uiState.value = _uiState.value.copy(pendingNewTagUid = uid)
                return@launch
            } else {
                existingProfile
            }

            activeProfile = profile
            startWorkBlock(profile, onSessionCreated)
        }
    }

    private suspend fun startWorkBlock(profile: TagProfile, onSessionCreated: (Long) -> Unit) {
        alarmScheduler.cancelBreakAlarm()
        val now = System.currentTimeMillis()
        val penalty = _uiState.value.overtimeSeconds
        val durationSeconds = (profile.workDurationMinutes * 60L) + penalty
        endTimeMillis = now + (durationSeconds * 1000L)

        val session = FocusSession(
            tagUid = profile.tagUid,
            profileName = profile.name,
            startTimeMillis = now,
            endTimeMillis = endTimeMillis,
            plannedDurationSeconds = profile.workDurationMinutes * 60,
            actualDurationSeconds = 0,
            status = SessionStatus.ACTIVE,
            cycleNumber = currentCycle
        )

        val sessionId = repository.recordSession(session)

        activeSessionId = sessionId
        activeProfile = profile

        dndManager.enableDnd(profile.dndMode, profile.muteMedia)
        alarmScheduler.scheduleSessionEnd(endTimeMillis, sessionId)

        _uiState.value = _uiState.value.copy(status = FocusStatus.FOCUS_ACTIVE, remainingTimeSeconds = durationSeconds, totalDurationSeconds = durationSeconds, profileName = profile.name, currentCycle = currentCycle, maxCycles = profile.totalCycles, overtimeSeconds = 0L)

        onSessionCreated(sessionId)

        startTimer()
    }

    private fun startTimer() {
        timerJob?.cancel()

        timerJob = viewModelScope.launch {
            while(true){
                val remainingTime = maxOf(0L, (endTimeMillis - System.currentTimeMillis())/ 1000L)
                _uiState.value = _uiState.value.copy(remainingTimeSeconds = remainingTime)
                if (remainingTime <= 0L) {
                    onSessionCompleted()
                    break
                }
                delay(500)
            }
        }
    }

    fun onPhoneLifted() {
        abortActiveSession(SessionStatus.ABORTED_PHONE_LIFTED)
    }

    private fun abortActiveSession(status: SessionStatus) {
        if (_uiState.value.status != FocusStatus.FOCUS_ACTIVE) return
        timerJob?.cancel()
        alarmScheduler.cancelSessionAlarm(activeSessionId)
        dndManager.disableDnd()

        val fallbackSessionId = activeSessionId
        viewModelScope.launch {
            if (fallbackSessionId > 0) {
                repository.finishSession(fallbackSessionId, status)
            }
        }

        _uiState.value = _uiState.value.copy(status = FocusStatus.ABORTED, remainingTimeSeconds = 0L)
        activeSessionId = -1L
    }

    fun onSessionCompleted() {
        if (_uiState.value.status != FocusStatus.FOCUS_ACTIVE) return
        timerJob?.cancel()
        val breakSeconds = (activeProfile?.breakDurationMinutes ?: 5) * 60L
        val completedSessionID = activeSessionId
        activeSessionId = -1L
        viewModelScope.launch {
            if (completedSessionID > 0 ) {
                repository.finishSession(completedSessionID, SessionStatus.COMPLETED)
            }
        }
        dndManager.disableDnd()
        endTimeMillis = System.currentTimeMillis() + (breakSeconds * 1000L)
        val breakWarningMillis = if (breakSeconds > 10L) endTimeMillis - 10_000L else endTimeMillis
        alarmScheduler.scheduleBreakEnd(breakWarningMillis)
        _uiState.value = _uiState.value.copy(status = FocusStatus.BREAK_ACTIVE, remainingTimeSeconds = breakSeconds, totalDurationSeconds = breakSeconds)
        startBreakTimer()
    }

    private fun startBreakTimer() {
        timerJob?.cancel()

        timerJob = viewModelScope.launch {
            while(_uiState.value.status == FocusStatus.BREAK_ACTIVE){
                val remainingTime = maxOf(0L, (endTimeMillis - System.currentTimeMillis())/ 1000L)
                _uiState.value = _uiState.value.copy(remainingTimeSeconds = remainingTime)
                if (remainingTime <= 0L) {
                    val breakEndMillis = System.currentTimeMillis()
                    _uiState.value = _uiState.value.copy(status = FocusStatus.WAITING_TO_RESUME)
                    while (_uiState.value.status == FocusStatus.WAITING_TO_RESUME) {
                        val overtime = (System.currentTimeMillis() - breakEndMillis) / 1000L
                        _uiState.value = _uiState.value.copy(overtimeSeconds = overtime)
                        delay(500)
                    }
                    break
                }
                delay(500)
            }
        }
    }

    fun onManualAbort() {
        abortActiveSession(SessionStatus.ABORTED_MANUAL)
    }

    public fun resetToIdle() {
        alarmScheduler.cancelBreakAlarm()
        timerJob?.cancel()
        activeProfile = null
        activeSessionId = -1L
        endTimeMillis = -1L
        currentCycle = 1
        _uiState.value = FocusUiState()
    }

    private fun restoreActiveSessionIfNeeded() {
        viewModelScope.launch{
            val sessions = repository.getActiveSessions()
            if (sessions.isEmpty()) return@launch
            val latest = sessions.first()
            val now = System.currentTimeMillis()
            for (old in sessions.drop(1)) {
                val status = if(old.endTimeMillis <= now) { SessionStatus.COMPLETED}
                else SessionStatus.ABORTED_MANUAL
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
            currentCycle = latest.cycleNumber
            activeProfile = profile

            val remaining = maxOf(1L, (latest.endTimeMillis - now)/1000L)
            val total = maxOf(remaining, (latest.endTimeMillis - latest.startTimeMillis)/1000L)
            alarmScheduler.scheduleSessionEnd(latest.endTimeMillis, latest.id)
            _uiState.value = _uiState.value.copy(status = FocusStatus.FOCUS_ACTIVE, remainingTimeSeconds = remaining, totalDurationSeconds = total, profileName = latest.profileName, currentCycle = latest.cycleNumber, maxCycles = profile.totalCycles, overtimeSeconds = 0L)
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
        _uiState.value = _uiState.value.copy(pendingNewTagUid = null, provisioningWarning = false, provisioningMessage = null)
    }

    fun startPairingMode(){
        if(_uiState.value.status == FocusStatus.FOCUS_ACTIVE) return
        _uiState.value = _uiState.value.copy(isPairingMode = true, provisioningMessage = null, provisioningWarning = false)
    }

    fun cancelPairingMode() {
        _uiState.value = _uiState.value.copy(isPairingMode = false)
    }

    fun onTagProvisioned(result: TagProvisionResult) {
        _uiState.value = _uiState.value.copy(isPairingMode = false, pendingNewTagUid = result.tagUid, provisioningMessage = result.message, provisioningWarning = !result.autoLaunchEnabled)
    }
}