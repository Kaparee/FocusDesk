package com.example.focusdesk.wear.data

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.Wearable

object WatchActionSender {
    fun sendAction(
        context: Context,
        path: String,
        payload: ByteArray = ByteArray(0),
        onDone: ((Boolean) -> Unit)? = null
    ) {
        val appContext = context.applicationContext
        val nodeClient = Wearable.getNodeClient(appContext)
        val messageClient = Wearable.getMessageClient(appContext)

        nodeClient.connectedNodes
            .addOnSuccessListener { nodes ->
                if (nodes.isEmpty()) {
                    WearStateStore.setConnected(false)
                    onDone?.invoke(false)
                    return@addOnSuccessListener
                }
                val targetNode = nodes.firstOrNull { it.isNearby } ?: nodes.first()
                messageClient.sendMessage(targetNode.id, path, payload)
                    .addOnSuccessListener { onDone?.invoke(true) }
                    .addOnFailureListener { e ->
                        Log.w("FocusDeskWear", "Nie udało się wysłać akcji $path", e)
                        onDone?.invoke(false)
                    }
            }
            .addOnFailureListener { e ->
                Log.w("FocusDeskWear", "Nie udało się pobrać węzłów", e)
                WearStateStore.setConnected(false)
                onDone?.invoke(false)
            }
    }

    fun sendSteps(context: Context, steps: Int) {
        val bytes = steps.toString().toByteArray(Charsets.UTF_8)
        sendAction(context, WearProtocol.PATH_ACTION_STEPS, bytes)
    }
}
