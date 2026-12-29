package com.example.focusdesk.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusdesk.data.model.DndRuleMode
import com.example.focusdesk.data.model.SessionStatus
import com.example.focusdesk.ui.FocusUiState
import com.example.focusdesk.ui.components.FocusIcons
import com.example.focusdesk.ui.components.formatMMSS
import com.example.focusdesk.ui.components.pluralizePl
import com.example.focusdesk.ui.theme.FdColors
import kotlinx.coroutines.delay

@Composable
fun FocusActiveScreen(
    state: FocusUiState,
    onToggleEmergencyPause: () -> Unit,
    onConfirmManualAbort: () -> Unit,
    isAodDimmed: Boolean,
    onAodDimmedChange: (Boolean) -> Unit
) {
    var showAbortConfirm by remember { mutableStateOf(false) }
    var shiftX by remember { mutableIntStateOf(0) }
    var shiftY by remember { mutableIntStateOf(0) }
    var wakeTrigger by remember { mutableIntStateOf(0) }

    val isPaused = state.isEmergencyPauseActive
    val ringColor = if (isPaused) {
        FdColors.Amber
        } else if (isAodDimmed) {
            FdColors.TextOledMuted
        } else {
            FdColors.TextPrimary
        }

    LaunchedEffect(Unit) {
        val offsets = listOf(0 to 0, 6 to 1, -6 to 1, 1 to -6, -1 to -6)
        var idx = 0
        while (true) {
            delay(45_000L)
            idx = (idx + 1) % offsets.size
            shiftX = offsets[idx].first
            shiftY = offsets[idx].second
        }
    }

    LaunchedEffect(wakeTrigger, isPaused, showAbortConfirm) {
        onAodDimmedChange(false)
        if(!isPaused && !showAbortConfirm) {
            delay(10_000L)
            onAodDimmedChange(true)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onAodDimmedChange(false)
        }
    }

    val rawProgress = if (state.totalDurationSeconds > 0L) {
        (state.remainingTimeSeconds.toFloat() / state.totalDurationSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val progress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 300, easing = LinearEasing),
        label = "ringProgress"
    )

    val dndText = if (state.dndMode == DndRuleMode.PRIORITY_ONLY) {
        "DND: Tylko priorytety"
    } else {
        "DND: Całkowita cisza"
    }
    val audioText = if (state.muteMedia) "Audio 0%" else "Audio bez zmian"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FdColors.OledBlack)
            .clickable(interactionSource = remember{ MutableInteractionSource() }, indication = null, enabled = isAodDimmed, onClick = { wakeTrigger += 1 })
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (isAodDimmed) {
                Arrangement.Center
            } else {
                Arrangement.SpaceBetween
            }
        ) {
            if (!isAodDimmed) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isPaused) FdColors.Amber else FdColors.Green)
                        )
                        Text(
                            text = if (isPaused) {
                                "Nagła przerwa aktywna • Licznik wstrzymany"
                            } else {
                                "Telefon na bazie NFC • Nie podnoś"
                            },
                            fontSize = 11.sp,
                            color = FdColors.TextOledMuted
                        )
                    }
                    Text(
                        text = "PIXEL SHIFT: ON • KeepScreenOn: ON",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = FdColors.TextOledMeta
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.offset(x = shiftX.dp, y = shiftY.dp)
            ) {
                Text(
                    text = state.profileName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = FdColors.TextOledTitle
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$dndText • $audioText",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = FdColors.TextOledMeta
                )

                Spacer(modifier = Modifier.height(28.dp))

                Box(
                    modifier = Modifier.size(252.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 2.dp.toPx()
                        drawCircle(
                            color = FdColors.RingTrack,
                            style = Stroke(width = strokeWidth)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (isPaused) {
                            Text(
                                text = "NAGŁA PRZERWA",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                letterSpacing = 1.6.sp,
                                color = FdColors.Amber
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatMMSS(state.emergencyRemainingSeconds),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 52.sp,
                                fontWeight = FontWeight.Medium,
                                color = FdColors.Amber,
                                letterSpacing = (-1).sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Sesja: ${formatMMSS(state.remainingTimeSeconds)}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = FdColors.TextOledMeta
                            )
                        } else {
                            Text(
                                text = formatMMSS(state.remainingTimeSeconds),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 54.sp,
                                fontWeight = FontWeight.Medium,
                                color = ringColor,
                                letterSpacing = (-1).sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Blok ${state.currentCycle} z ${state.maxCycles}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = ringColor
                            )
                            if (state.lastPenaltySeconds > 0L) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "+${formatMMSS(state.lastPenaltySeconds)} kara za spóźnienie",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = FdColors.Amber
                                )
                            }
                        }
                    }
                }
            }

            if (!isAodDimmed) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (isPaused) FdColors.Amber else Color(0xFF101317))
                            .clickable(onClick = onToggleEmergencyPause),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isPaused) {
                                "Wznów sesję (odłożono na bazę NFC)"
                            } else {
                                "Nagła przerwa (max 3 min)"
                            },
                            fontSize = 12.sp,
                            fontWeight = if (isPaused) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isPaused) FdColors.OledBlack else FdColors.TextMuted
                        )
                    }

                    OutlinedButton(
                        onClick = { showAbortConfirm = true },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, FdColors.Border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Text(
                            text = "Przerwij sesję",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = FdColors.TextOledMuted
                        )
                    }
                }
            }
        }

        if (showAbortConfirm) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .padding(16.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = FdColors.Surface,
                    border = BorderStroke(1.dp, FdColors.BorderStrong),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = FocusIcons.AlertOctagon,
                                contentDescription = null,
                                tint = FdColors.Red,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Czy na pewno chcesz przerwać skupienie?",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FdColors.TextPrimary
                                )
                                Text(
                                    text = "Sesja zostanie oznaczona jako przerwana ręcznie, a tryb DND oraz głośność mediów zostaną przywrócone.",
                                    fontSize = 12.sp,
                                    color = FdColors.TextMuted,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showAbortConfirm = false },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, FdColors.Border),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                            ) {
                                Text("Zostań w sesji", fontSize = 12.sp, color = FdColors.TextPrimary)
                            }
                            Button(
                                onClick = {
                                    showAbortConfirm = false
                                    onConfirmManualAbort()
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = FdColors.Red,
                                    contentColor = FdColors.Bg
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                            ) {
                                Text("Tak, przerwij", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BreakActiveScreen(
    state: FocusUiState,
    watchConnected: Boolean,
    onAddWater: () -> Unit,
    onToggleStepGateBypass: () -> Unit,
    onResumeNextBlock: () -> Unit
) {
    val isCriticalEnd = state.remainingTimeSeconds <= 10L
    val accent = if (isCriticalEnd) FdColors.Red else FdColors.Green
    val stepsGoal = 50
    val stepsProgress = if (state.stepGateBypassed) {
        1f
    } else {
        (state.stepsCount.toFloat() / stepsGoal.toFloat()).coerceIn(0f, 1f)
    }
    val stepsUnlocked = state.stepsCount >= stepsGoal || state.stepGateBypassed

    var activeStretchIdx by remember { mutableIntStateOf(0) }
    var stretch1Sec by remember { mutableIntStateOf(45) }
    var stretch1Running by remember { mutableStateOf(false) }
    var stretch2Sec by remember { mutableIntStateOf(45) }
    var stretch2Running by remember { mutableStateOf(false) }

    LaunchedEffect(stretch1Running, stretch1Sec) {
        if (!stretch1Running) return@LaunchedEffect
        if (stretch1Sec <= 0) {
            stretch1Running = false
            return@LaunchedEffect
        }
        delay(1000L)
        stretch1Sec = (stretch1Sec - 1).coerceAtLeast(0)
    }

    LaunchedEffect(stretch2Running, stretch2Sec) {
        if (!stretch2Running) return@LaunchedEffect
        if (stretch2Sec <= 0) {
            stretch2Running = false
            return@LaunchedEffect
        }
        delay(1000L)
        stretch2Sec = (stretch2Sec - 1).coerceAtLeast(0)
    }

    val currentStretchTitle: String
    val currentStretchCue: String
    val currentStretchSec: Int
    val currentStretchRunning: Boolean
    val onToggleStretch: () -> Unit
    val onResetStretch: () -> Unit

    if (activeStretchIdx == 0) {
        currentStretchTitle = "1. Rozciąganie zginaczy bioder (45s)"
        currentStretchCue = "Wykrok w przód, napnij pośladek, utrzymuj neutralny kręgosłup."
        currentStretchSec = stretch1Sec
        currentStretchRunning = stretch1Running
        onToggleStretch = {
            if (stretch1Sec == 0) stretch1Sec = 45
            stretch1Running = !stretch1Running
        }
        onResetStretch = {
            stretch1Running = false
            stretch1Sec = 45
        }
    } else {
        currentStretchTitle = "2. Retrakcja szyi i otwarcie klatki (45s)"
        currentStretchCue = "Cofnij brodę poziomo, ściągnij łopatki w dół i rozszerz mostek."
        currentStretchSec = stretch2Sec
        currentStretchRunning = stretch2Running
        onToggleStretch = {
            if (stretch2Sec == 0) stretch2Sec = 45
            stretch2Running = !stretch2Running
        }
        onResetStretch = {
            stretch2Running = false
            stretch2Sec = 45
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FdColors.Bg)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "PRZERWA PO BLOKU ${state.currentCycle} Z ${state.maxCycles}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                    color = FdColors.TextMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Czas na przerwę! Odpocznij.",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = FdColors.TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatMMSS(state.remainingTimeSeconds),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (isCriticalEnd) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = FdColors.Red.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, FdColors.Red)
                    ) {
                        Text(
                            text = "PORA WRACAĆ DO PRACY: ${formatMMSS(state.remainingTimeSeconds)}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp,
                            color = FdColors.Red,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Text(
                        text = "CZAS NA RELAKS",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                        color = FdColors.Green
                    )
                }
            }

            HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)

            if (state.inactivityAlertActive) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF19110D),
                    border = BorderStroke(1.dp, FdColors.Red),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "ALERT BEZRUCHU (>60 MIN)",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.5.sp,
                            letterSpacing = 1.sp,
                            color = FdColors.RedText
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = FocusIcons.AlertTriangle,
                                contentDescription = null,
                                tint = FdColors.Amber,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(14.dp)
                            )
                            Text(
                                text = "Siedzisz bez ruchu ponad 60 minut! Twoje lędźwie są przeciążone – wstań natychmiast!",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = FdColors.AmberText,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }

            val stepAccent = if (stepsUnlocked) FdColors.Green else FdColors.Amber
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = FdColors.Surface,
                border = BorderStroke(1.dp, FdColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = FocusIcons.Footprints,
                                contentDescription = null,
                                tint = stepAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Strażnik Ruchu",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FdColors.TextPrimary
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(stepAccent.copy(alpha = 0.15f))
                                    .border(1.dp, stepAccent.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = when {
                                        state.stepGateBypassed -> "Tryb bez zegarka"
                                        stepsUnlocked -> "Gotowy do powrotu"
                                        else -> "Wymagane 50 kroków"
                                    },
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.sp,
                                    color = stepAccent
                                )
                            }
                            Text(
                                text = "${state.stepsCount} / $stepsGoal",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FdColors.TextPrimary
                            )
                        }
                    }

                    Text(
                        text = "Źródło kroków: ${
                            if (watchConnected) "Zegarek Wear OS" else "Sensor telefonu (zegarek rozłączony)"
                        }",
                        fontSize = 12.sp,
                        color = FdColors.TextMuted,
                        lineHeight = 16.sp
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(FdColors.Elevated)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(stepsProgress)
                                .background(stepAccent)
                        )
                    }

                    Text(
                        text = when {
                            state.stepGateBypassed -> "Wymóg kroków pominięty — możesz wrócić do pracy w dowolnym momencie."
                            stepsUnlocked -> "Cel osiągnięty — powrót do pracy odblokowany."
                            else -> "Wykonaj min. 50 kroków, aby odblokować powrót do pracy"
                        },
                        fontSize = 11.sp,
                        color = FdColors.TextMuted,
                        lineHeight = 15.sp
                    )

                    HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Pomiń wymóg kroków / tryb bez zegarka",
                            fontSize = 11.sp,
                            color = FdColors.TextSubtle,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        Switch(
                            checked = state.stepGateBypassed,
                            onCheckedChange = { onToggleStepGateBypass() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = FdColors.Bg,
                                checkedTrackColor = FdColors.Sky,
                                uncheckedThumbColor = FdColors.TextMuted,
                                uncheckedTrackColor = FdColors.Elevated,
                                uncheckedBorderColor = FdColors.SwitchOffBorder
                            )
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = FdColors.Surface,
                border = BorderStroke(1.dp, FdColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = FocusIcons.Droplets,
                                contentDescription = null,
                                tint = FdColors.Sky,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Nawodnienie Dysków Kręgosłupa",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FdColors.TextPrimary
                            )
                        }
                        Text(
                            text = "${state.waterCountToday} / 8",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FdColors.Sky
                        )
                    }

                    Text(
                        text = "Wypij szklankę wody dla nawodnienia krążków międzykręgowych",
                        fontSize = 11.sp,
                        color = FdColors.TextMuted,
                        lineHeight = 15.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(8) { index ->
                                val filled = index < state.waterCountToday
                                Box(
                                    modifier = Modifier
                                        .size(width = 18.dp, height = 22.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            if (filled) FdColors.Sky.copy(alpha = 0.2f) else FdColors.Bg
                                        )
                                        .border(
                                            1.dp,
                                            if (filled) FdColors.Sky else FdColors.Border,
                                            RoundedCornerShape(3.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = FocusIcons.Droplets,
                                        contentDescription = null,
                                        tint = if (filled) FdColors.Sky else Color(0xFF374151),
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }

                        val canAddWater = state.waterCountToday < 8
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(FdColors.Elevated)
                                .border(1.dp, FdColors.BorderButton, RoundedCornerShape(6.dp))
                                .alpha(if (canAddWater) 1f else 0.4f)
                                .clickable(enabled = canAddWater, onClick = onAddWater)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+1 szklanka",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = FdColors.TextPrimary
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = FdColors.Surface,
                border = BorderStroke(1.dp, FdColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = FocusIcons.Timer,
                            contentDescription = null,
                            tint = FdColors.TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "MINI-FIZJOTERAPIA BIURKOWA",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.8.sp,
                            color = FdColors.TextMuted
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(FdColors.Bg)
                            .border(1.dp, FdColors.Border, RoundedCornerShape(6.dp))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        StretchTab(
                            label = "Ćwiczenie 1 z 2" + if (stretch1Sec == 0) " ✓" else "",
                            selected = activeStretchIdx == 0,
                            onClick = { activeStretchIdx = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        StretchTab(
                            label = "2 z 2" + if (stretch2Sec == 0) " ✓" else "",
                            selected = activeStretchIdx == 1,
                            onClick = { activeStretchIdx = 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = currentStretchTitle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = FdColors.TextPrimary,
                                lineHeight = 16.sp
                            )
                            Text(
                                text = currentStretchCue,
                                fontSize = 10.5.sp,
                                color = FdColors.TextSubtle,
                                lineHeight = 14.sp
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val timerAccent = when {
                                currentStretchSec == 0 -> FdColors.Green
                                currentStretchRunning -> FdColors.Sky
                                else -> FdColors.TextPrimary
                            }
                            val timerBg = when {
                                currentStretchSec == 0 -> FdColors.Green.copy(alpha = 0.15f)
                                currentStretchRunning -> FdColors.Sky.copy(alpha = 0.15f)
                                else -> FdColors.Elevated
                            }
                            val timerBorder = when {
                                currentStretchSec == 0 -> FdColors.Green
                                currentStretchRunning -> FdColors.Sky
                                else -> FdColors.BorderButton
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(timerBg)
                                    .border(1.dp, timerBorder, RoundedCornerShape(6.dp))
                                    .clickable(onClick = onToggleStretch)
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        currentStretchSec == 0 -> FocusIcons.CheckCircle
                                        currentStretchRunning -> FocusIcons.Pause
                                        else -> FocusIcons.Play
                                    },
                                    contentDescription = null,
                                    tint = timerAccent,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (currentStretchSec == 0) "OK" else "${currentStretchSec}s",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = timerAccent
                                )
                            }

                            if (currentStretchSec < 45) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(FdColors.Elevated)
                                        .border(1.dp, FdColors.Border, RoundedCornerShape(6.dp))
                                        .clickable(onClick = onResetStretch),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = FocusIcons.RotateCcw,
                                        contentDescription = "Resetuj timer",
                                        tint = FdColors.TextMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(FdColors.Bg)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Button(
                onClick = onResumeNextBlock,
                enabled = stepsUnlocked,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCriticalEnd) FdColors.Red else FdColors.Green,
                    contentColor = FdColors.Bg,
                    disabledContainerColor = FdColors.Elevated,
                    disabledContentColor = FdColors.TextSubtle
                ),
                border = if (stepsUnlocked) null else BorderStroke(1.dp, FdColors.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Icon(
                    imageVector = if (stepsUnlocked) FocusIcons.Nfc else FocusIcons.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (stepsUnlocked) {
                        "Wróć do pracy • Kolejny blok"
                    } else {
                        "Odblokuj po ${(stepsGoal - state.stepsCount).coerceAtLeast(0)} krokach"
                    },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun StretchTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) FdColors.Elevated else Color.Transparent)
            .border(
                1.dp,
                if (selected) FdColors.Sky else Color.Transparent,
                RoundedCornerShape(4.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            color = if (selected) FdColors.TextPrimary else FdColors.TextSubtle,
            maxLines = 1
        )
    }
}

@Composable
fun WaitingToResumeScreen(
    state: FocusUiState,
    onFinishCycle: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FdColors.Bg)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = FdColors.Red.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, FdColors.Red)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = FocusIcons.AlertTriangle,
                        contentDescription = null,
                        tint = FdColors.Red,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (state.overtimePenaltyEnabled) {
                            "PRZERWA ZAKOŃCZONA • KARA AKTYWNA"
                        } else {
                            "PRZERWA ZAKOŃCZONA"
                        },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FdColors.Red
                    )
                }
            }

            Text(
                text = "Przerwa minęła! Odłóż telefon na biurko, aby zacząć kolejny blok.",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = FdColors.TextPrimary,
                lineHeight = 25.sp
            )

            if (state.overtimePenaltyEnabled) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = FdColors.RedCardBg,
                    border = BorderStroke(1.dp, FdColors.Red),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Spóźniasz się o: ${formatMMSS(state.overtimeSeconds)}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = FdColors.Red
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = formatMMSS(state.overtimeSeconds),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 46.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FdColors.Red
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = FdColors.AmberDarkBg,
                    border = BorderStroke(1.dp, FdColors.Amber.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = FocusIcons.AlertTriangle,
                            contentDescription = null,
                            tint = FdColors.Amber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Kara czasowa zostanie dopisana do następnego bloku.",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = FdColors.AmberText
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = FdColors.Surface,
                border = BorderStroke(1.dp, FdColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = FocusIcons.Nfc,
                        contentDescription = null,
                        tint = FdColors.Sky,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Połóż telefon na naklejce „${state.profileName}”, aby rozpocząć blok ${state.currentCycle + 1} z ${state.maxCycles}.",
                        fontSize = 12.sp,
                        color = FdColors.TextMuted,
                        lineHeight = 17.sp
                    )
                }
            }
        }

        HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(FdColors.Bg)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            OutlinedButton(
                onClick = onFinishCycle,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, FdColors.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Text(
                    text = "Zakończ cykl bez kolejnego bloku",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = FdColors.TextSecondary
                )
            }
        }
    }
}

@Composable
fun AbortedScreen(
    state: FocusUiState,
    onReturnHome: () -> Unit
) {
    val (badge, headline, accent) = when (state.lastAbortReason) {
        SessionStatus.ABORTED_MANUAL -> Triple(
            "ABORTED_MANUAL",
            "SESJA PRZERWANA — Zakończono ręcznie.",
            FdColors.Amber
        )
        SessionStatus.ABORTED_EMERGENCY_TIMEOUT -> Triple(
            "ABORTED_EMERGENCY_TIMEOUT",
            "SESJA PRZERWANA — Przekroczono limit 3 min nagłej przerwy.",
            FdColors.Red
        )
        else -> Triple(
            "ABORTED_PHONE_LIFTED",
            "SESJA PRZERWANA — Telefon został podniesiony z biurka.",
            FdColors.Red
        )
    }
    val wholeMinutes = (state.lastActualSeconds / 60L).toInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FdColors.Bg)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = FdColors.Surface,
                border = BorderStroke(1.dp, accent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = accent.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, accent)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = FocusIcons.AlertOctagon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = badge,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                        }
                    }

                    Text(
                        text = headline,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FdColors.TextPrimary,
                        lineHeight = 22.sp
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = FdColors.Surface,
                border = BorderStroke(1.dp, FdColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    TelemetryRow("Profil NFC", state.profileName, isMono = false)
                    HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)
                    TelemetryRow("Planowany czas bloku", "${state.lastPlannedMinutes} min", isMono = true)
                    HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)
                    TelemetryRow("Zrealizowane skupienie", "${formatMMSS(state.lastActualSeconds)} ($wholeMinutes min)", isMono = true, highlight = true)
                    HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)
                    TelemetryRow("Przerwany blok", "Blok ${state.currentCycle} z ${state.maxCycles}", isMono = true)
                }
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = FdColors.GreenDarkBg,
                border = BorderStroke(1.dp, FdColors.Green.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = FocusIcons.ShieldCheck,
                        contentDescription = null,
                        tint = FdColors.Green,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Przywrócono poprzedni tryb DND i głośność mediów",
                        fontSize = 12.sp,
                        color = FdColors.TextSecondary
                    )
                }
            }
        }

        HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(FdColors.Bg)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Button(
                onClick = onReturnHome,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FdColors.TextPrimary,
                    contentColor = FdColors.Bg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text("Wróć do startu", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun CompletedAllCyclesScreen(
    state: FocusUiState,
    onReturnHome: () -> Unit
) {
    val blockWord = pluralizePl(state.maxCycles, "blok", "bloki", "bloków").substringAfter(' ')
    val breakCount = (state.completedBlocksCount - 1).coerceAtLeast(0)
    val breakWord = pluralizePl(breakCount, "przerwa", "przerwy", "przerw").substringAfter(' ')
    val deltaPrefix = if (state.sessionFocusRateDelta >= 0) "+" else ""

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FdColors.Bg)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = FdColors.Green.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, FdColors.Green)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = FocusIcons.CheckCircle,
                        contentDescription = null,
                        tint = FdColors.Green,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "CYKL UKOŃCZONY • 100%",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FdColors.Green
                    )
                }
            }

            Column {
                Text(
                    text = "Cykl skupienia ukończony!",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FdColors.TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${state.profileName} • ${state.completedBlocksCount} / ${state.maxCycles} $blockWord",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = FdColors.TextMuted
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                SummaryTile(
                    label = "Łączne skupienie",
                    value = "${state.completedFocusMinutes} min",
                    valueColor = FdColors.Green,
                    modifier = Modifier.weight(1f)
                )
                SummaryTile(
                    label = "Przerwy",
                    value = "$breakCount",
                    unit = breakWord,
                    valueColor = FdColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                SummaryTile(
                    label = "Nawodnienie",
                    value = "${state.waterCountToday} / 8",
                    unit = "szkl.",
                    valueColor = FdColors.Sky,
                    modifier = Modifier.weight(1f)
                )
                SummaryTile(
                    label = "Focus Rate",
                    value = "${state.sessionFocusRate}%",
                    unit = "($deltaPrefix${state.sessionFocusRateDelta}%)",
                    valueColor = FdColors.Green,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = FdColors.GreenDarkBg,
                border = BorderStroke(1.dp, FdColors.Green.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = FocusIcons.ShieldCheck,
                        contentDescription = null,
                        tint = FdColors.Green,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Przywrócono poprzedni tryb DND i głośność mediów",
                        fontSize = 12.sp,
                        color = FdColors.TextSecondary
                    )
                }
            }
        }

        HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(FdColors.Bg)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Button(
                onClick = onReturnHome,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FdColors.Green,
                    contentColor = FdColors.Bg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text("Wróć na Pulpit", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun TelemetryRow(
    label: String,
    value: String,
    isMono: Boolean,
    highlight: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, fontSize = 12.sp, color = FdColors.TextMuted)
        Text(
            text = value,
            fontFamily = if (isMono) FontFamily.Monospace else FontFamily.SansSerif,
            fontSize = 12.sp,
            fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Medium,
            color = if (highlight) FdColors.TextPrimary else FdColors.TextSecondary,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun SummaryTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    unit: String? = null
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = FdColors.Surface,
        border = BorderStroke(1.dp, FdColors.Border),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label.uppercase(),
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                letterSpacing = 0.8.sp,
                color = FdColors.TextSubtle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = value,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = valueColor,
                    maxLines = 1
                )
                if (unit != null) {
                    Text(
                        text = unit,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.5.sp,
                        color = FdColors.TextMuted,
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }
        }
    }
}
