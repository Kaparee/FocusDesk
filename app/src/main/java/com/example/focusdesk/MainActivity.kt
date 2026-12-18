package com.example.focusdesk

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.nfc.Tag
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.focusdesk.nfc.NfcDeskPresenceManager
import com.example.focusdesk.system.DndManager
import com.example.focusdesk.system.FocusAlarmScheduler
import com.example.focusdesk.ui.FocusStatus
import com.example.focusdesk.ui.FocusViewModel
import com.example.focusdesk.ui.theme.FocusDeskTheme
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.TextButton
import com.example.focusdesk.data.model.TagProfile
import com.example.focusdesk.ui.components.ProfileEditorBottomSheet

class MainActivity : ComponentActivity() {
    private val viewModel: FocusViewModel by viewModels()

    lateinit var nfcManager: NfcDeskPresenceManager
    lateinit var dndManager: DndManager
    lateinit var alarmScheduler: FocusAlarmScheduler

    var notificationPermissionPromptShown = false
    var dndSettingsPromptShown = false
    var exactAlarmSettingsPromptShown = false
    var nfcSettingsPromptShown = false

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            notificationPermissionPromptShown = true
        }

    private val sessionCompletedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            if (intent?.action == "ACTION_SESSION_COMPLETED_SUCCESS") {
                nfcManager.clearActiveSession()
                viewModel.onSessionCompleted()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        dndManager = DndManager(applicationContext)
        alarmScheduler = FocusAlarmScheduler(applicationContext)
        nfcManager = NfcDeskPresenceManager(
            activity = this,
            onTagScanned = { uid ->
                viewModel.onTagScanned(uid) { sessionId ->
                    nfcManager.setActiveSessionId(sessionId)
                }
            },
            onPhoneLiftedFromDesk = { _ ->
                nfcManager.clearActiveSession()
                viewModel.onPhoneLifted()
            },
            onTagProvisioned = {
                result -> viewModel.onTagProvisioned(result)
            }
        )

        setContent {
            FocusDeskTheme {
                val state by viewModel.uiState.collectAsState()
                val profiles by viewModel.profiles.collectAsState()
                var editingProfile by remember { mutableStateOf<TagProfile?>(null)}
                var deletingProfile by remember { mutableStateOf<TagProfile?>(null)}
                DisposableEffect(state.status) {
                    if (state.status == FocusStatus.FOCUS_ACTIVE) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                    onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
                }

                LaunchedEffect(state.status) {
                    if (state.status != FocusStatus.FOCUS_ACTIVE) {
                        nfcManager.clearActiveSession()
                    }
                }

                LaunchedEffect(state.isPairingMode) {
                    nfcManager.setPairingMode(state.isPairingMode)
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = if (state.status == FocusStatus.FOCUS_ACTIVE) Color.Black else MaterialTheme.colorScheme.background
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("FocusDesk")
                        if (state.status == FocusStatus.IDLE) {

                            Text("Status: Połóż telefon na tagu NFC")
                            if (state.isPairingMode) {
                                Text("Przyłóż NOWĄ naklejkę NFC do plecków telefonu")
                                TextButton(
                                    onClick = {
                                        viewModel.cancelPairingMode()
                                    }
                                ) {
                                    Text("Anuluj parowanie")
                                }
                            } else {
                                TextButton(
                                    onClick = {
                                        viewModel.startPairingMode()
                                    }
                                ) {
                                    Text("+ Dodaj nową naklejkę")
                                }
                            }
                            if (profiles.isEmpty()) Text("Brak zapisanych profili - przyłóż nowy tag NFC")
                            else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxWidth().weight(1f, fill=false),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(profiles, key = { it.tagUid}) {
                                        profile ->
                                        Card(
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(16.dp)
                                            ) {
                                                Text(profile.name, style = MaterialTheme.typography.titleMedium)
                                                Text("${profile.workDurationMinutes} min / ${profile.breakDurationMinutes} min - ${profile.totalCycles} bloki")
                                                Row(

                                                ) {
                                                    TextButton(
                                                        onClick = {
                                                            editingProfile = profile
                                                        }
                                                    ) {
                                                        Text("Edytuj")
                                                    }
                                                    TextButton(
                                                        onClick = {
                                                            deletingProfile = profile
                                                        }
                                                    ) {
                                                        Text("Usuń")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (state.status == FocusStatus.FOCUS_ACTIVE) {

                            BackHandler(enabled = true) { }
                            val minutes = state.remainingTimeSeconds / 60
                            val seconds = state.remainingTimeSeconds % 60
                            Text("Profil: ${state.profileName}", color = Color.LightGray)
                            Text(
                                "Pozostało: ${"%02d:%02d".format(minutes, seconds)}",
                                color = Color.White, style = MaterialTheme.typography.displayLarge
                            )
                            Text(
                                "Blok ${state.currentCycle} z ${state.maxCycles}",
                                color = Color.Gray
                            )
                            Button(
                                onClick = {
                                    nfcManager.clearActiveSession()
                                    viewModel.onManualAbort()
                                }
                            ) {
                                Text(
                                    "Przerwij sesję",
                                    color = Color.Black,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        if (state.status == FocusStatus.BREAK_ACTIVE) {

                            val minutes = state.remainingTimeSeconds / 60
                            val seconds = state.remainingTimeSeconds % 60
                            Text("Czas na przerwę! Odpocznij.")
                            Text("💧 Wypij szklankę wody i rozprostuj plecy!", color = Color(0xFF64B5F6))
                            if (state.remainingTimeSeconds >= 10) {
                                Text(
                                    "Czas na relaks: ${"%02d:%02d".format(minutes, seconds)}",
                                    color = Color(0xFF4CAF50), style = MaterialTheme.typography.displayLarge
                                )
                            } else {
                                Text(
                                    "PORA WRACAĆ DO PRACY: ${"%02d:%02d".format(minutes, seconds)}",
                                    color = Color.Red, style = MaterialTheme.typography.displayLarge
                                )
                            }
                        }
                        if (state.status == FocusStatus.ABORTED) {
                            Text("SESJA PRZERWANA - Telefon został podniesiony.",
                                color = Color.Red
                            )
                            Button(
                                onClick = {
                                    viewModel.resetToIdle()
                                }
                            ) {
                                Text(
                                    "Wróć do startu",
                                    color = Color.Black,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        if (state.status == FocusStatus.WAITING_TO_RESUME) {

                            Text("Przerwa minęła! Odłóż telefon na biurko, aby zacząć kolejny blok.")
                            if (state.overtimeSeconds > 0) {
                                val minutes = state.overtimeSeconds / 60
                                val seconds = state.overtimeSeconds % 60
                                if (minutes > 0) { Text("Spóźniasz się o: ${"%02d:%02d".format(minutes, seconds)}",
                                    color = Color.Red) }
                                else { Text("Spóźniasz się o: ${"%02d".format(seconds)} sekund",
                                    color = Color.Red)}
                                Text("Kara zostanie dopisana do następnego bloku!", color = Color(0xFFFFB300))
                            }
                        }
                    }
                    val sheetTagUid = state.pendingNewTagUid ?: editingProfile?.tagUid
                    val toDelete = deletingProfile
                    if (toDelete != null) {
                        AlertDialog(
                            onDismissRequest = {deletingProfile = null},
                            title = {Text("Usunąć profil?")},
                            text = {Text("Czy na pewno usunąć profil \"${toDelete.name}\"?") },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        viewModel.deleteProfile(toDelete)
                                        deletingProfile = null
                                    }
                                ) {
                                    Text("Usuń")
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = {
                                        deletingProfile = null
                                    }
                                ) {
                                    Text("Anuluj")
                                }
                            }
                        )
                    }
                    if (sheetTagUid != null) ProfileEditorBottomSheet(
                        tagUid = sheetTagUid,
                        existingProfile = editingProfile ?: profiles.find { it.tagUid == sheetTagUid },
                        onDismiss = {
                            viewModel.dismissNewTagPrompt()
                            editingProfile = null
                        },
                        onSave = { savedProfile ->
                            viewModel.saveProfile(savedProfile)
                            editingProfile = null
                        },
                        statusMessage = state.provisioningMessage,
                        isWarning = state.provisioningWarning,
                        )
                }
            }
        }
        requestNotificationPermissionIfNeeded()
        openMissingPermissionSettingsIfNeeded()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (notificationPermissionPromptShown) return

        notificationPermissionPromptShown = true
        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun openMissingPermissionSettingsIfNeeded() {
        if (!dndManager.hasDndPermission() && !dndSettingsPromptShown) {
            dndSettingsPromptShown = true
            dndManager.openDndSettings()
        } else if (
            !alarmScheduler.canScheduleExactAlarms() &&
            !exactAlarmSettingsPromptShown
        ) {
            exactAlarmSettingsPromptShown = true
            alarmScheduler.openExactAlarmSettings()
        }
    }

    override fun onResume() {
        super.onResume()

        val nfcAdapter = nfcManager.nfcAdapter
        if (nfcAdapter != null && !nfcAdapter.isEnabled) {
            if (!nfcSettingsPromptShown) {
                nfcSettingsPromptShown = true
                startActivity(
                    Intent(Settings.ACTION_NFC_SETTINGS).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                )
            }
        } else {
            nfcSettingsPromptShown = false
            openMissingPermissionSettingsIfNeeded()

            if (dndManager.hasDndPermission() && alarmScheduler.canScheduleExactAlarms()) {
                nfcManager.startScanning()
            }
        }

        ContextCompat.registerReceiver(
            this,
            sessionCompletedReceiver,
            IntentFilter("ACTION_SESSION_COMPLETED_SUCCESS"),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onPause() {
        nfcManager.stopScanning()
        super.onPause()
        try {
            unregisterReceiver(sessionCompletedReceiver)
        } catch (_: Exception) {}
    }
}
