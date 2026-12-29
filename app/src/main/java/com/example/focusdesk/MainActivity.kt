package com.example.focusdesk

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowInsets.Type
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.focusdesk.data.model.FocusSession
import com.example.focusdesk.data.model.TagProfile
import com.example.focusdesk.nfc.NfcDeskPresenceManager
import com.example.focusdesk.system.DndManager
import com.example.focusdesk.system.FocusAlarmScheduler
import com.example.focusdesk.ui.FocusStatus
import com.example.focusdesk.ui.FocusViewModel
import com.example.focusdesk.ui.components.FocusIcons
import com.example.focusdesk.ui.components.PairingWaitSheet
import com.example.focusdesk.ui.components.PermissionsSheet
import com.example.focusdesk.ui.components.ProfileEditorBottomSheet
import com.example.focusdesk.ui.components.formatFullDate
import com.example.focusdesk.ui.components.formatTimeHHMM
import com.example.focusdesk.ui.components.pluralizePl
import com.example.focusdesk.ui.screens.AbortedScreen
import com.example.focusdesk.ui.screens.BreakActiveScreen
import com.example.focusdesk.ui.screens.CompletedAllCyclesScreen
import com.example.focusdesk.ui.screens.DiagnostykaScreen
import com.example.focusdesk.ui.screens.FocusActiveScreen
import com.example.focusdesk.ui.screens.HealthCheckItem
import com.example.focusdesk.ui.screens.PulpitScreen
import com.example.focusdesk.ui.screens.StatystykiScreen
import com.example.focusdesk.ui.screens.WaitingToResumeScreen
import com.example.focusdesk.ui.theme.FdColors
import com.example.focusdesk.ui.theme.FocusDeskTheme
import org.json.JSONArray
import org.json.JSONObject
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : ComponentActivity() {
    private val viewModel: FocusViewModel by viewModels()

    lateinit var nfcManager: NfcDeskPresenceManager
    lateinit var dndManager: DndManager
    lateinit var alarmScheduler: FocusAlarmScheduler

    private var resumeTick by mutableIntStateOf(0)
    private var showPermissionsSheet by mutableStateOf(false)
    private var exportStatusMessage by mutableStateOf<String?>(null)

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            resumeTick++
        }

    private val activityRecognitionPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            resumeTick++
        }

    private val createCsvLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
            if (uri != null) exportSessionsCsv(uri)
        }

    private val createJsonLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
            if (uri != null) exportFullBackupJson(uri)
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
            onTagProvisioned = { result ->
                viewModel.onTagProvisioned(result)
            }
        )

        setContent {
            FocusDeskTheme {
                val state by viewModel.uiState.collectAsState()
                val profiles by viewModel.profiles.collectAsState()
                val sessions by viewModel.sessions.collectAsState()
                val wearConnected by viewModel.wearConnected.collectAsState()
                var editingProfile by remember { mutableStateOf<TagProfile?>(null) }
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route ?: "pulpit"

                val tick = resumeTick
                val nfcEnabled = remember(tick) { nfcManager.nfcAdapter?.isEnabled == true }
                val hasDnd = remember(tick) { dndManager.hasDndPermission() }
                val hasExactAlarms = remember(tick) { alarmScheduler.canScheduleExactAlarms() }
                val hasNotifications = remember(tick) { hasNotificationPermission() }
                val ignoringBattery = remember(tick) { isIgnoringBatteryOptimizations() }
                val hasActivityRec = remember(tick) { hasActivityRecognitionPermission() }
                var isAodDimmed by remember { mutableStateOf(false) }

                val missingPermissions = remember(nfcEnabled, hasDnd, hasExactAlarms, hasNotifications) {
                    buildList {
                        if (!nfcEnabled) add("NFC")
                        if (!hasDnd) add("Nie przeszkadzać (DND)")
                        if (!hasExactAlarms) add("Dokładne alarmy")
                        if (!hasNotifications) add("Powiadomienia")
                    }
                }

                val permissionSheetItems = remember(
                    nfcEnabled,
                    hasDnd,
                    hasExactAlarms,
                    hasNotifications,
                    ignoringBattery,
                    hasActivityRec
                ) {
                    buildList {
                        add(
                            HealthCheckItem(
                                label = "Moduł NFC",
                                sublabel = "Skanowanie naklejek NTAG215",
                                status = if (nfcEnabled) "Aktywny" else "Wyłączony",
                                ok = nfcEnabled,
                                onFix = { openNfcSettings() }
                            )
                        )
                        add(
                            HealthCheckItem(
                                label = "Dostęp do DND",
                                sublabel = "Wyciszanie podczas sesji",
                                status = if (hasDnd) "Przyznano" else "Nieprzyznano",
                                ok = hasDnd,
                                onFix = { dndManager.openDndSettings() }
                            )
                        )
                        add(
                            HealthCheckItem(
                                label = "Dokładne alarmy",
                                sublabel = "SCHEDULE_EXACT_ALARM",
                                status = if (hasExactAlarms) "Przyznano" else "Nieprzyznano",
                                ok = hasExactAlarms,
                                onFix = { alarmScheduler.openExactAlarmSettings() }
                            )
                        )
                        add(
                            HealthCheckItem(
                                label = "Powiadomienia",
                                sublabel = "POST_NOTIFICATIONS",
                                status = if (hasNotifications) "Przyznano" else "Nieprzyznano",
                                ok = hasNotifications,
                                onFix = { requestNotificationsOneTap() }
                            )
                        )
                        add(
                            HealthCheckItem(
                                label = "Optymalizacja baterii",
                                sublabel = "Stabilne alarmy w tle",
                                status = if (ignoringBattery) "Wyłączona" else "Ograniczona",
                                ok = ignoringBattery,
                                onFix = { requestIgnoreBatteryOneTap() }
                            )
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            add(
                                HealthCheckItem(
                                    label = "Aktywność fizyczna",
                                    sublabel = "Krokomierz na przerwie",
                                    status = if (hasActivityRec) "Przyznano" else "Opcjonalne",
                                    ok = hasActivityRec,
                                    onFix = { requestActivityRecognitionOneTap() }
                                )
                            )
                        }
                    }
                }

                val healthItems = remember(permissionSheetItems, wearConnected) {
                    permissionSheetItems + HealthCheckItem(
                        label = "Smartwatch Wear OS",
                        status = if (wearConnected) "Sparowany" else "Rozłączony",
                        ok = wearConnected
                    )
                }


                DisposableEffect(state.status, hasActivityRec) {
                    val sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
                    val stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
                    var baseline: Float? = null
                    val listener = object : SensorEventListener {
                        override fun onSensorChanged(event: SensorEvent?) {
                            val total = event?.values?.firstOrNull() ?: return
                            val base = baseline ?: total.also { baseline = it }
                            val delta = (total - base).toInt().coerceAtLeast(0)
                            viewModel.updateStepsCount(delta)
                        }
                        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
                    }
                    val shouldListen = state.status == FocusStatus.BREAK_ACTIVE &&
                        stepSensor != null &&
                        hasActivityRec
                    if (shouldListen) {
                        sensorManager.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_UI)
                    }
                    onDispose {
                        if (shouldListen) sensorManager.unregisterListener(listener)
                    }
                }

                DisposableEffect(state.status) {
                    if (state.status == FocusStatus.FOCUS_ACTIVE) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                    onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
                }

                DisposableEffect(state.status, isAodDimmed) {
                    val insetsController = WindowCompat.getInsetsController(window, window.decorView)

                    insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

                    val layoutParams = window.attributes

                    if (state.status == FocusStatus.FOCUS_ACTIVE) {
                        insetsController.hide(WindowInsetsCompat.Type.systemBars())
                        if (isAodDimmed) {
                            layoutParams.screenBrightness = 0.03f
                        } else {
                            layoutParams.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                        }
                        window.attributes = layoutParams
                    } else {
                        insetsController.show(WindowInsetsCompat.Type.systemBars())
                        layoutParams.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                        window.attributes = layoutParams
                    }

                    onDispose {
                        insetsController.show(WindowInsetsCompat.Type.systemBars())
                        layoutParams.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                        window.attributes = layoutParams
                    }
                }

                LaunchedEffect(state.status) {
                    if (state.status != FocusStatus.FOCUS_ACTIVE) {
                        nfcManager.clearActiveSession()
                    }
                }

                LaunchedEffect(state.isPairingMode) {
                    nfcManager.setPairingMode(state.isPairingMode)
                }

                LaunchedEffect(Unit) {
                    viewModel.wearSessionStarted.collect { sessionId ->
                        nfcManager.setActiveSessionId(sessionId)
                    }
                }

                LaunchedEffect(Unit) {
                    while (true) {
                        viewModel.refreshWearConnection()
                        kotlinx.coroutines.delay(3000L)
                    }
                }

                val isIdle = state.status == FocusStatus.IDLE

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = if (state.status == FocusStatus.FOCUS_ACTIVE) FdColors.OledBlack else FdColors.Bg,
                    bottomBar = {
                        if (isIdle && !state.isPairingMode && !showPermissionsSheet) {
                            Column {
                                HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)
                                NavigationBar(
                                    containerColor = FdColors.Surface,
                                    tonalElevation = 0.dp
                                ) {
                                    val items = listOf(
                                        Triple("pulpit", "Pulpit", FocusIcons.Home),
                                        Triple("statystyki", "Statystyki", FocusIcons.BarChart),
                                        Triple("diagnostyka", "Diagnostyka", FocusIcons.Wrench)
                                    )
                                    items.forEach { (route, label, icon) ->
                                        NavigationBarItem(
                                            selected = currentRoute == route,
                                            onClick = {
                                                if (currentRoute != route) {
                                                    navController.navigate(route) {
                                                        popUpTo("pulpit") { saveState = true }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                }
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = label,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = label,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = FdColors.Sky,
                                                selectedTextColor = FdColors.TextPrimary,
                                                unselectedIconColor = FdColors.TextSubtle,
                                                unselectedTextColor = FdColors.TextSubtle,
                                                indicatorColor = FdColors.Elevated
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (state.status) {
                            FocusStatus.IDLE -> {
                                NavHost(
                                    navController = navController,
                                    startDestination = "pulpit",
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    composable("pulpit") {
                                        PulpitScreen(
                                            profiles = profiles,
                                            missingPermissions = missingPermissions,
                                            watchConnected = wearConnected,
                                            onFixPermissions = { showPermissionsSheet = true },
                                            onEditProfile = { editingProfile = it },
                                            onAddNewTag = { viewModel.startPairingMode() }
                                        )
                                    }
                                    composable("statystyki") {
                                        StatystykiScreen(
                                            sessions = sessions,
                                            profiles = profiles
                                        )
                                    }
                                    composable("diagnostyka") {
                                        DiagnostykaScreen(
                                            healthItems = healthItems,
                                            onExportCsv = { createCsvLauncher.launch("focusdesk_history.csv") },
                                            onExportJson = { createJsonLauncher.launch("focusdesk_backup.json") },
                                            onClearHistory = {
                                                viewModel.clearSessionHistory()
                                                exportStatusMessage = "Historia sesji została wyczyszczona."
                                            },
                                            statusMessage = exportStatusMessage
                                        )
                                    }
                                }

                                if (state.isPairingMode) {
                                    PairingWaitSheet(onCancel = { viewModel.cancelPairingMode() })
                                }

                                if (showPermissionsSheet) {
                                    PermissionsSheet(
                                        items = permissionSheetItems,
                                        onContinue = { showPermissionsSheet = false }
                                    )
                                }
                            }

                            FocusStatus.FOCUS_ACTIVE -> {
                                BackHandler(enabled = true) { }
                                FocusActiveScreen(
                                    state = state,
                                    onToggleEmergencyPause = {
                                        viewModel.toggleEmergencyPause(
                                            onResumed = { sessionId -> nfcManager.setActiveSessionId(sessionId) },
                                            onPaused = { nfcManager.clearActiveSession() }
                                        )
                                    },
                                    onConfirmManualAbort = {
                                        nfcManager.clearActiveSession()
                                        viewModel.onManualAbort()
                                    },
                                    isAodDimmed = isAodDimmed,
                                    onAodDimmedChange = {isAodDimmed = it}
                                )
                            }

                            FocusStatus.BREAK_ACTIVE -> {
                                BreakActiveScreen(
                                    state = state,
                                    watchConnected = wearConnected,
                                    onAddWater = { viewModel.addWaterGlass() },
                                    onToggleStepGateBypass = { viewModel.toggleStepGateBypass() },
                                    onResumeNextBlock = {
                                        viewModel.resumeFromBreakNow { sessionId ->
                                            nfcManager.setActiveSessionId(sessionId)
                                        }
                                    }
                                )
                            }

                            FocusStatus.WAITING_TO_RESUME -> {
                                WaitingToResumeScreen(
                                    state = state,
                                    onFinishCycle = { viewModel.finishCycleEarly() }
                                )
                            }

                            FocusStatus.ABORTED -> {
                                AbortedScreen(
                                    state = state,
                                    onReturnHome = { viewModel.resetToIdle() }
                                )
                            }

                            FocusStatus.COMPLETED_ALL_CYCLES -> {
                                CompletedAllCyclesScreen(
                                    state = state,
                                    onReturnHome = { viewModel.resetToIdle() }
                                )
                            }
                        }

                        val sheetTagUid = state.pendingNewTagUid ?: editingProfile?.tagUid
                        if (sheetTagUid != null) {
                            val existing = editingProfile ?: profiles.find { it.tagUid == sheetTagUid }
                            ProfileEditorBottomSheet(
                                tagUid = sheetTagUid,
                                existingProfile = existing,
                                onDismiss = {
                                    viewModel.dismissNewTagPrompt()
                                    editingProfile = null
                                },
                                onSave = { savedProfile ->
                                    viewModel.saveProfile(savedProfile)
                                    editingProfile = null
                                },
                                onDelete = if (existing != null) { profileToDelete ->
                                    viewModel.deleteProfile(profileToDelete)
                                    editingProfile = null
                                } else null,
                                statusMessage = state.provisioningMessage,
                                isWarning = state.provisioningWarning
                            )
                        }
                    }
                }
            }
        }
    }

    private fun hasNotificationPermission(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun hasActivityRecognitionPermission(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(packageName)
    }

    private fun openNfcSettings() {
        startActivity(
            Intent(Settings.ACTION_NFC_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        )
    }

    private fun requestNotificationsOneTap() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) || !hasNotificationPermission()) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                )
            }
        }
    }

    private fun requestActivityRecognitionOneTap() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            activityRecognitionPermission.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        }
    }

    @SuppressLint("BatteryLife")
    private fun requestIgnoreBatteryOneTap() {
        runCatching {
            startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:$packageName")
                }
            )
        }.onFailure {
            startActivity(
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
            )
        }
    }

    private fun exportSessionsCsv(uri: Uri) {
        val sessions = viewModel.sessions.value
        runCatching {
            val sb = StringBuilder()
            sb.appendLine("id,profil,plan_sek,faktycznie_sek,data,start,koniec,cykl,status")
            sessions.forEach { s ->
                val escapedName = s.profileName.replace("\"", "\"\"")
                sb.appendLine(
                    "${s.id},\"$escapedName\",${s.plannedDurationSeconds},${s.actualDurationSeconds}," +
                        "${formatFullDate(s.startTimeMillis)},${formatTimeHHMM(s.startTimeMillis)}," +
                        "${formatTimeHHMM(s.endTimeMillis)},${s.cycleNumber},${s.status.name}"
                )
            }
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(sb.toString().toByteArray(Charsets.UTF_8))
            }
            exportStatusMessage = "Zapisano CSV (${pluralizePl(sessions.size, "wiersz", "wiersze", "wierszy")})."
        }.onFailure {
            exportStatusMessage = "Nie udało się zapisać pliku CSV."
        }
    }

    private fun exportFullBackupJson(uri: Uri) {
        val profiles = viewModel.profiles.value
        val sessions = viewModel.sessions.value
        runCatching {
            val root = JSONObject().apply {
                put("app", "FocusDesk")
                put("schemaVersion", 5)
                put("exportedAtMillis", System.currentTimeMillis())
                put("tagProfiles", JSONArray().apply {
                    profiles.forEach { p ->
                        put(JSONObject().apply {
                            put("tagUid", p.tagUid)
                            put("name", p.name)
                            put("iconKey", p.iconKey)
                            put("accentColorHex", p.accentColorHex)
                            put("workDurationMinutes", p.workDurationMinutes)
                            put("breakDurationMinutes", p.breakDurationMinutes)
                            put("totalCycles", p.totalCycles)
                            put("dndMode", p.dndMode.name)
                            put("muteMedia", p.muteMedia)
                            put("vibrationMode", p.vibrationMode.name)
                            put("vibrationPattern", p.vibrationPattern.name)
                            put("breakWarningSeconds", p.breakWarningSeconds)
                            put("enableNotifications", p.enableNotifications)
                            put("overtimePenaltyEnabled", p.overtimePenaltyEnabled)
                        })
                    }
                })
                put("focusSessions", JSONArray().apply {
                    sessions.forEach { s: FocusSession ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("tagUid", s.tagUid)
                            put("profileName", s.profileName)
                            put("startTimeMillis", s.startTimeMillis)
                            put("endTimeMillis", s.endTimeMillis)
                            put("plannedDurationSeconds", s.plannedDurationSeconds)
                            put("actualDurationSeconds", s.actualDurationSeconds)
                            put("cycleNumber", s.cycleNumber)
                            put("status", s.status.name)
                        })
                    }
                })
            }
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            }
            exportStatusMessage = "Zapisano backup JSON (${pluralizePl(profiles.size, "profil", "profile", "profili")}, ${pluralizePl(sessions.size, "sesja", "sesje", "sesji")})."
        }.onFailure {
            exportStatusMessage = "Nie udało się zapisać backupu JSON."
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
        viewModel.refreshWearConnection()

        val nfcAdapter = nfcManager.nfcAdapter
        if (nfcAdapter != null && nfcAdapter.isEnabled &&
            dndManager.hasDndPermission() &&
            alarmScheduler.canScheduleExactAlarms()
        ) {
            nfcManager.startScanning()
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
        } catch (_: Exception) { }
    }
}
