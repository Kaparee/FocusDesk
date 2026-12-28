package com.example.focusdesk.nfc

import android.app.Activity
import android.nfc.*
import android.nfc.NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable
import android.nfc.tech.NfcA
import android.os.Bundle
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.IOException
import kotlinx.coroutines.Job
import kotlin.math.max

data class TagProvisionResult(val tagUid: String, val autoLaunchEnabled: Boolean, val message: String)

class NfcDeskPresenceManager(
    private val activity: Activity,
    var onTagScanned: ((tagUid: String) -> Unit)? = null,
    var onPhoneLiftedFromDesk: ((sessionId: Long) -> Unit)?,
    var onTagProvisioned: ((TagProvisionResult) -> Unit)? = null) {

    val nfcAdapter: NfcAdapter? = NfcAdapter.getDefaultAdapter(activity)

    private var presenceJob: Job? = null
    private var activeNfcA: NfcA? = null
    @Volatile private var lastSeenMillis: Long = 0L
    @Volatile private var lastScanDispatchMillis: Long = 0L
    private var isMonitoringActive = false
    @Volatile private var isPairingMode = false
    private var activeSessionId: Long = -1L
    private var currentTag: Tag? = null


    fun setPairingMode(enabled: Boolean) {
        if (isPairingMode != enabled) {
            isPairingMode = enabled
            startScanning()
        }
    }

    fun setActiveSessionId(sessionId: Long) {
        if (isMonitoringActive && activeSessionId == sessionId) return
        activeSessionId = sessionId
        isMonitoringActive = true
        if (currentTag != null) startPresenceCheckLoop(currentTag!!, sessionId)
    }

    fun startScanning() {
        val info = nfcAdapter?.isEnabled
        if(info == true) {
            val flags = if (isPairingMode) {
                NfcAdapter.FLAG_READER_NFC_A
            } else {
                NfcAdapter.FLAG_READER_NFC_A or FLAG_READER_SKIP_NDEF_CHECK
            }
            nfcAdapter.enableReaderMode(activity, NfcAdapter.ReaderCallback { tag -> handleTagDiscovered(tag) },
                 flags, Bundle()
            )
        } else {
            return
        }
    }

    fun stopScanning() {
        isMonitoringActive = false
        presenceJob?.cancel()
        presenceJob = null
        try {
            activeNfcA?.close()
        } catch (_: Exception) {

        }
        activeNfcA = null
        try {
            nfcAdapter?.disableReaderMode(activity)
        } catch (_: Exception) {

        }
    }

    private fun handleTagDiscovered(tag: Tag) {
        val uidHex = tag.id.joinToString(":") { "%02X".format(it) }
        currentTag = tag
        if(isPairingMode && !isMonitoringActive) {
            isPairingMode = false
            provisionTagWithAar(tag, uidHex)
            return
        }

        if (isMonitoringActive && activeSessionId > 0) {
            val freshNfcA = NfcA.get(tag) ?: return
            try {
                if (!freshNfcA.isConnected) freshNfcA.connect()
                activeNfcA = freshNfcA
                lastSeenMillis = System.currentTimeMillis()
            } catch (_: Exception) {}
        } else {
            val now = System.currentTimeMillis()
            if (now - lastScanDispatchMillis < 1000L) return
            lastScanDispatchMillis = now
            activity.runOnUiThread {
                onTagScanned?.invoke(uidHex)
            }
        }
    }

    private fun provisionTagWithAar(tag: Tag, uidHex: String) {
        CoroutineScope(Dispatchers.IO).launch {
            val aarRecord = NdefRecord.createApplicationRecord(activity.packageName)
            val message = NdefMessage(arrayOf(aarRecord))

            val result = try {
                val ndef = Ndef.get(tag)
                val formatable = NdefFormatable.get(tag)
                if (ndef != null) {
                    try {
                        ndef.connect()
                        val existing = ndef.ndefMessage

                        val isOurAar = existing?.records?.size == 1 && existing.records[0].let {
                            it.tnf == NdefRecord.TNF_EXTERNAL_TYPE &&
                                    it.type.decodeToString() == "android.com:pkg" &&
                                    it.payload.decodeToString() == activity.packageName
                        }

                        if(existing == null || existing.records.isEmpty() || existing.records.all { it.tnf == NdefRecord.TNF_EMPTY } || isOurAar) {
                            if (ndef.isWritable) {
                                ndef.writeNdefMessage(message)
                                TagProvisionResult(uidHex, true, "Zapisano kod uruchamiania aplikacji na nakleje")
                            } else {
                                TagProvisionResult(uidHex, false, "Naklejka jest tylko do odczytu - nie będzie sama uruchamiać aplikacji z pulpitu")
                            }
                        } else {
                            TagProvisionResult(uidHex, false, "Naklejka ma już inne dane - nie będzie sama uruchamiać aplikacji z pulpitu")
                        }
                    } finally {
                        try { ndef.close() } catch (_: Exception) {}
                    }
                } else if ( formatable != null) {
                    try {
                        formatable.connect()
                        formatable.format(message)
                        TagProvisionResult(uidHex, true, "Sformatowano naklejkę i zapisano kod uruchamiania aplikacji")
                    } finally {
                        try { formatable.close() } catch (_: Exception) {}
                    }
                } else {
                    TagProvisionResult(uidHex, false, "Nie udało się zapisać AAR na tagu - sesja zadziała po UID przy otwartej aplikacji.")
                }
            } catch (e: Exception) {
                e.message?.let { Log.e("FocusDesk", it) }
                TagProvisionResult(uidHex, false, "Nie udało się zapisać AAR na tagu - sesja zadziała po UID przy otwartej aplikacji.")
            }
            CoroutineScope(Dispatchers.Main).launch {
                onTagProvisioned?.invoke(result)
            }
        }
    }

    fun startPresenceCheckLoop(tag: Tag, sessionId: Long) {
        val nfcA = NfcA.get(tag) ?: return
        activeNfcA = nfcA
        presenceJob?.cancel()
        presenceJob = CoroutineScope(Dispatchers.IO).launch {
            try {
                lastSeenMillis = System.currentTimeMillis()
                val gracePeriodMillis = 2000L
                while (isMonitoringActive) {
                    val nfc = activeNfcA
                    try {
                        if (nfc == null) {
                            throw IOException("Brak aktywnego taga NFC")
                        }
                        if (!nfc.isConnected) {
                            nfc.connect()
                        }
                        nfc.transceive(byteArrayOf(0x30.toByte(), 0x00.toByte()))
                        lastSeenMillis = System.currentTimeMillis()
                        delay(1000)
                    } catch (e: Exception) {
                        val timeSinceLastSeen = System.currentTimeMillis() - lastSeenMillis
                        if (timeSinceLastSeen >= gracePeriodMillis) {
                            isMonitoringActive = false
                            CoroutineScope(Dispatchers.Main).launch {
                                onPhoneLiftedFromDesk?.invoke(sessionId)
                            }
                            break
                        }
                        delay(300)
                    }
                }
            } catch (e: Exception) {
                if (isMonitoringActive) {
                    CoroutineScope(Dispatchers.Main).launch { onPhoneLiftedFromDesk?.invoke(sessionId) }
                    isMonitoringActive = false
                }
                return@launch
            } finally {
                try {
                    activeNfcA?.close()
                    presenceJob = null
                    isMonitoringActive = false
                } catch (_: Exception) {}
                activeNfcA = null
            }
        }
    }

    fun clearActiveSession() {
        isMonitoringActive = false
        presenceJob?.cancel()
        presenceJob = null
        try {
            activeNfcA?.close()
        } catch (e: Exception){}
        activeNfcA = null
        activeSessionId = -1L
        lastScanDispatchMillis = 0L
    }
}