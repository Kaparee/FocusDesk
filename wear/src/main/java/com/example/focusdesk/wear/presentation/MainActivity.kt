package com.example.focusdesk.wear.presentation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Text
import com.example.focusdesk.wear.data.WatchActionSender
import com.example.focusdesk.wear.data.WatchHaptics
import com.example.focusdesk.wear.data.WatchSessionStatus
import com.example.focusdesk.wear.data.WatchUiState
import com.example.focusdesk.wear.data.WearProtocol
import com.example.focusdesk.wear.data.WearStateStore
import com.example.focusdesk.wear.presentation.theme.FocusDeskTheme
import com.example.focusdesk.wear.presentation.theme.WearColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val activityRecognitionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            activityRecognitionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        }
        setContent {
            val state by WearStateStore.state.collectAsState()

            DisposableEffect(state.status) {
                val sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
                val stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
                val hasPerm = ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.ACTIVITY_RECOGNITION
                ) == PackageManager.PERMISSION_GRANTED
                var baseline: Float? = null
                var lastSent = -1
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent?) {
                        val total = event?.values?.firstOrNull() ?: return
                        val base = baseline ?: total.also { baseline = it }
                        val delta = (total - base).toInt().coerceAtLeast(0)
                        if (delta != lastSent) {
                            lastSent = delta
                            WearStateStore.updateLocalSteps(delta)
                            WatchActionSender.sendSteps(this@MainActivity, delta)
                        }
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
                }
                val listen = state.status == WatchSessionStatus.BREAK_ACTIVE && stepSensor != null && hasPerm
                if (listen) {
                    sensorManager.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_UI)
                }
                onDispose {
                    if (listen) sensorManager.unregisterListener(listener)
                }
            }

            DisposableEffect(state.status) {
                val keepOn = state.status == WatchSessionStatus.FOCUS_ACTIVE ||
                    state.status == WatchSessionStatus.BREAK_ACTIVE ||
                    state.status == WatchSessionStatus.WAITING_TO_RESUME
                if (keepOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
            }

            FocusDeskTheme {
                AppScaffold {
                    WatchRootScreen(state = state)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        WearStateStore.refreshFromPhone(this)
    }
}

@Composable
private fun WatchRootScreen(state: WatchUiState) {
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var urgentHapticFiredForEnd by remember { mutableLongStateOf(-1L) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(250L)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            WearStateStore.refreshConnectionOnly(context)
            delay(3000L)
        }
    }

    // Trigger wrist warning vibration once when break hits <= 10 seconds
    val breakRemainingSec = if (state.status == WatchSessionStatus.BREAK_ACTIVE && state.endTimeMillis > 0L) {
        ((state.endTimeMillis - nowMillis + 999L) / 1000L).coerceAtLeast(0L)
    } else 0L

    LaunchedEffect(state.status, breakRemainingSec, state.endTimeMillis) {
        if (state.status == WatchSessionStatus.BREAK_ACTIVE &&
            state.endTimeMillis > 0L &&
            breakRemainingSec in 1L..10L &&
            urgentHapticFiredForEnd != state.endTimeMillis
        ) {
            urgentHapticFiredForEnd = state.endTimeMillis
            WatchHaptics.vibrateWithProfile(context, state.vibrationMode, state.vibrationPattern)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WearColors.OledBlack),
        contentAlignment = Alignment.Center
    ) {
        when {
            !state.isConnected -> DisconnectedWatchView(
                onReconnect = { WearStateStore.refreshFromPhone(context) }
            )
            state.status == WatchSessionStatus.IDLE -> IdleWatchView(
                state = state,
                nowMillis = nowMillis
            )
            state.status == WatchSessionStatus.FOCUS_ACTIVE -> FocusActiveWatchView(
                state = state,
                nowMillis = nowMillis,
                onEmergencyStop = {
                    WatchActionSender.sendAction(context, WearProtocol.PATH_ACTION_EMERGENCY_STOP)
                }
            )
            state.status == WatchSessionStatus.BREAK_ACTIVE -> BreakActiveWatchView(
                state = state,
                breakRemainingSec = breakRemainingSec,
                onReturnToWork = {
                    WatchActionSender.sendAction(context, WearProtocol.PATH_ACTION_RETURN_TO_WORK)
                }
            )
            state.status == WatchSessionStatus.WAITING_TO_RESUME -> WaitingToResumeWatchView(
                state = state,
                nowMillis = nowMillis,
                onReturnToWork = {
                    WatchActionSender.sendAction(context, WearProtocol.PATH_ACTION_RETURN_TO_WORK)
                }
            )
            state.status == WatchSessionStatus.COMPLETED_ALL_CYCLES -> CompletedWatchView(
                state = state,
                onReturnHome = {
                    WatchActionSender.sendAction(context, WearProtocol.PATH_ACTION_RETURN_HOME)
                }
            )
            else -> AbortedWatchView(
                onReturnHome = {
                    WatchActionSender.sendAction(context, WearProtocol.PATH_ACTION_RETURN_HOME)
                }
            )
        }
    }
}

@Composable
private fun DisconnectedWatchView(onReconnect: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Zegarek rozłączony",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = WearColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Brak łącza DataLayer",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            color = WearColors.TextSubtle,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))
        WatchPillButton(
            label = "Połącz ponownie",
            bg = WearColors.Elevated,
            border = WearColors.Sky,
            textColor = WearColors.TextPrimary,
            onClick = onReconnect
        )
    }
}

@Composable
private fun IdleWatchView(
    state: WatchUiState,
    nowMillis: Long
) {
    val clockText = remember(nowMillis / 30_000L) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val statusDotColor = when (state.lastStatusLabel) {
        "Brak sesji" -> WearColors.TextSubtle
        "Ukończona" -> WearColors.Green
        "Podniesiono", "Limit 3 min" -> WearColors.Red
        else -> WearColors.Amber
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 22.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = clockText,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            color = WearColors.TextMuted
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${state.todayMinutes} min",
                fontFamily = FontFamily.Monospace,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                color = WearColors.TextPrimary
            )
            Text(
                text = "dzisiaj w skupieniu",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = WearColors.TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(WearColors.Surface)
                    .border(1.dp, WearColors.Border, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(statusDotColor)
                )
                Text(
                    text = "Ostatnia: ${state.lastStatusLabel}",
                    fontSize = 10.sp,
                    color = WearColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Text(
            text = "Oczekuję na tag NFC",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            color = WearColors.Sky
        )
    }
}

@Composable
private fun FocusActiveWatchView(
    state: WatchUiState,
    nowMillis: Long,
    onEmergencyStop: () -> Unit
) {
    var confirmStopArmed by remember { mutableStateOf(false) }

    LaunchedEffect(confirmStopArmed) {
        if (!confirmStopArmed) return@LaunchedEffect
        delay(4000L)
        confirmStopArmed = false
    }

    val focusRemainingSec = if (state.isEmergencyPause) {
        state.pausedRemainingSeconds.coerceAtLeast(0L)
    } else if (state.endTimeMillis > 0L) {
        val raw = ((state.endTimeMillis - nowMillis + 999L) / 1000L).coerceAtLeast(0L)
        if (state.totalDurationSeconds > 0L) raw.coerceAtMost(state.totalDurationSeconds) else raw
    } else 0L

    val emergencyRemainingSec = if (state.isEmergencyPause && state.emergencyEndTimeMillis > 0L) {
        ((state.emergencyEndTimeMillis - nowMillis + 999L) / 1000L).coerceIn(0L, 180L)
    } else 180L

    val progress = if (state.isEmergencyPause) {
        (emergencyRemainingSec / 180f).coerceIn(0f, 1f)
    } else if (state.totalDurationSeconds > 0L) {
        (focusRemainingSec.toFloat() / state.totalDurationSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val arcColor = if (state.isEmergencyPause) WearColors.Amber else WearColors.Green

    Box(modifier = Modifier.fillMaxSize()) {
        // 260-degree open circular gauge leaving clean bottom space for the 2-tap button
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val stroke = 3.5.dp.toPx()
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(stroke / 2f, stroke / 2f)
            drawArc(
                color = WearColors.Track,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = arcColor,
                startAngle = 140f,
                sweepAngle = 260f * progress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 26.dp, bottom = 22.dp, start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (state.isEmergencyPause) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(WearColors.Amber.copy(alpha = 0.16f))
                        .border(1.dp, WearColors.Amber, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "NAGŁA PAUZA",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WearColors.Amber
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(WearColors.Surface)
                            .border(1.dp, WearColors.Border, RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${state.currentCycle}/${state.maxCycles}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = WearColors.TextSecondary
                        )
                    }
                    if (state.dndActive) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(WearColors.AmberDarkBg)
                                .border(1.dp, WearColors.Amber.copy(alpha = 0.55f), RoundedCornerShape(50))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "DND ON",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                color = WearColors.Amber
                            )
                        }
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (state.isEmergencyPause) {
                    Text(
                        text = formatMMSS(emergencyRemainingSec),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WearColors.Amber
                    )
                    Text(
                        text = "Sesja: ${formatMMSS(focusRemainingSec)}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = WearColors.TextMuted
                    )
                } else {
                    Text(
                        text = formatMMSS(focusRemainingSec),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WearColors.TextPrimary
                    )
                    Text(
                        text = state.profileName.ifBlank { "Skupienie" },
                        fontSize = 11.sp,
                        color = WearColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            WatchPillButton(
                label = if (confirmStopArmed) "Dotknij ponownie" else "Awaryjny stop",
                bg = if (confirmStopArmed) WearColors.Red else WearColors.RedDarkBg,
                border = if (confirmStopArmed) WearColors.Red else WearColors.Red.copy(alpha = 0.6f),
                textColor = if (confirmStopArmed) WearColors.OledBlack else WearColors.RedSoft,
                onClick = {
                    if (!confirmStopArmed) {
                        confirmStopArmed = true
                    } else {
                        confirmStopArmed = false
                        onEmergencyStop()
                    }
                }
            )
        }
    }
}

@Composable
private fun BreakActiveWatchView(
    state: WatchUiState,
    breakRemainingSec: Long,
    onReturnToWork: () -> Unit
) {
    val stepsGoal = 50
    val stepsUnlocked = state.stepsCount >= stepsGoal || state.stepGateBypassed
    val missingSteps = (stepsGoal - state.stepsCount).coerceAtLeast(0)
    val isUrgent = breakRemainingSec <= 10L
    val accent = if (isUrgent) WearColors.Red else WearColors.Amber

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 22.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent, RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            Text(
                text = formatMMSS(breakRemainingSec),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isUrgent) "PORA WRACAĆ DO PRACY" else "Czas na przerwę!",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isUrgent) WearColors.Red else WearColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (state.stepGateBypassed) {
                    "Tryb bez zegarka"
                } else {
                    "${state.stepsCount} / $stepsGoal kroków"
                },
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    isUrgent -> WearColors.Red
                    stepsUnlocked -> WearColors.Green
                    else -> WearColors.Amber
                }
            )
        }

        WatchPillButton(
            label = if (stepsUnlocked) "Wracam do pracy" else "Brakuje $missingSteps kr.",
            bg = when {
                !stepsUnlocked -> WearColors.Surface
                isUrgent -> WearColors.Red
                else -> WearColors.Green
            },
            border = if (stepsUnlocked) Color.Transparent else WearColors.Border,
            textColor = if (stepsUnlocked) WearColors.OledBlack else WearColors.TextSubtle,
            enabled = stepsUnlocked,
            onClick = onReturnToWork
        )
    }
}

@Composable
private fun WaitingToResumeWatchView(
    state: WatchUiState,
    nowMillis: Long,
    onReturnToWork: () -> Unit
) {
    val overtimeSec = if (state.overtimeStartMillis > 0L) {
        ((nowMillis - state.overtimeStartMillis) / 1000L).coerceAtLeast(0L)
    } else 0L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 24.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(WearColors.Red.copy(alpha = 0.16f))
                .border(1.dp, WearColors.Red, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = "+${formatMMSS(overtimeSec)} KARA",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = WearColors.Red
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Przerwa minęła!",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = WearColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Odłóż telefon na biurko",
                fontSize = 11.sp,
                color = WearColors.TextMuted,
                textAlign = TextAlign.Center
            )
        }

        WatchPillButton(
            label = "Wracam do pracy",
            bg = WearColors.Green,
            border = WearColors.Green,
            textColor = WearColors.OledBlack,
            onClick = onReturnToWork
        )
    }
}

@Composable
private fun CompletedWatchView(
    state: WatchUiState,
    onReturnHome: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 26.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "✓",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = WearColors.Green
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Cykl ukończony!",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = WearColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${state.completedFocusMinutes} min skupienia",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = WearColors.Green
            )
        }
        WatchPillButton(
            label = "Wróć",
            bg = WearColors.Elevated,
            border = WearColors.Green.copy(alpha = 0.55f),
            textColor = WearColors.TextPrimary,
            onClick = onReturnHome
        )
    }
}

@Composable
private fun AbortedWatchView(onReturnHome: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 26.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "✕",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = WearColors.Red
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Sesja przerwana",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = WearColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "DND przywrócone",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = WearColors.TextMuted
            )
        }
        WatchPillButton(
            label = "Wróć",
            bg = WearColors.Elevated,
            border = WearColors.BorderStrong,
            textColor = WearColors.TextPrimary,
            onClick = onReturnHome
        )
    }
}

@Composable
private fun WatchPillButton(
    label: String,
    bg: Color,
    border: Color,
    textColor: Color,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .widthIn(min = 128.dp, max = 168.dp)
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

private fun formatMMSS(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val mins = safe / 60L
    val secs = safe % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
