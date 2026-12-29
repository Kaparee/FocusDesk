package com.example.focusdesk.wear.data

import android.content.Context
import android.os.PowerManager
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.WearableListenerService

class WearDataListenerService : WearableListenerService() {
    override fun onDataChanged(dataEvents: DataEventBuffer) {
        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED &&
                event.dataItem.uri.path == WearProtocol.PATH_STATE
            ) {
                val dataMap = DataMapItem.fromDataItem(event.dataItem).dataMap
                val (prev, next) = WearStateStore.updateFromDataMap(dataMap)
                if (prev != next && (
                        next == WatchSessionStatus.BREAK_ACTIVE ||
                            next == WatchSessionStatus.WAITING_TO_RESUME ||
                            next == WatchSessionStatus.COMPLETED_ALL_CYCLES ||
                            next == WatchSessionStatus.ABORTED
                        )
                ) {
                    val state = WearStateStore.state.value
                    if (WatchHaptics.shouldVibrate(this, state.vibrationMode)) {
                        val holdMillis = WatchHaptics.holdMillisForPattern(state.vibrationPattern)
                        val wakeLock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
                            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "FocusDeskWear:Haptics")
                        wakeLock.acquire(holdMillis + 1500L)
                        WatchHaptics.vibrateWithProfile(this, state.vibrationMode, state.vibrationPattern)
                    }
                }
            }
        }
    }
}
