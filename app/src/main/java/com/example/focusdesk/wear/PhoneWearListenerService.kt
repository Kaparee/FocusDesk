package com.example.focusdesk.wear

import android.util.Log
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class WearActionEvent(val path: String, val intPayload: Int = 0)

object WearActionBus {
    private val _actions = MutableSharedFlow<WearActionEvent>(extraBufferCapacity = 16)
    val actions: SharedFlow<WearActionEvent> = _actions.asSharedFlow()

    fun emit(path: String, intPayload: Int = 0) {
        _actions.tryEmit(WearActionEvent(path, intPayload))
    }
}

class PhoneWearListenerService : WearableListenerService() {
    override fun onMessageReceived(messageEvent: MessageEvent) {
        when (messageEvent.path) {
            WearProtocol.PATH_ACTION_EMERGENCY_STOP,
            WearProtocol.PATH_ACTION_RETURN_TO_WORK,
            WearProtocol.PATH_ACTION_RETURN_HOME -> {
                Log.d("FocusDeskWear", "Odebrano akcję z zegarka: ${messageEvent.path}")
                WearActionBus.emit(messageEvent.path)
            }
            WearProtocol.PATH_ACTION_STEPS -> {
                val steps = messageEvent.data.decodeToString().toIntOrNull() ?: return
                WearActionBus.emit(messageEvent.path, steps)
            }
            else -> super.onMessageReceived(messageEvent)
        }
    }
}
