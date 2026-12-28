package com.example.focusdesk.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusdesk.data.model.FocusSession
import com.example.focusdesk.data.model.SessionStatus
import com.example.focusdesk.data.model.TagProfile
import com.example.focusdesk.ui.components.FocusIcons
import com.example.focusdesk.ui.components.formatFullDate
import com.example.focusdesk.ui.components.formatShortDate
import com.example.focusdesk.ui.components.formatTimeHHMM
import com.example.focusdesk.ui.components.parseAccentColor
import com.example.focusdesk.ui.components.pluralizePl
import com.example.focusdesk.ui.theme.FdColors
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.roundToInt

private enum class HistoryRange(val label: String) {
    TODAY("Dzisiaj"),
    YESTERDAY("Wczoraj"),
    THREE_DAYS("3 dni"),
    WEEK("Tydzień"),
    MONTH("Miesiąc"),
    YEAR("Rok"),
    CUSTOM("Własny zakres"),
    ALL("Cała historia")
}

private data class ChartBar(
    val label: String,
    val minutes: Int,
    val isCurrent: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatystykiScreen(
    sessions: List<FocusSession>,
    profiles: List<TagProfile> = emptyList(),
    modifier: Modifier = Modifier
) {
    var selectedRange by remember { mutableStateOf(HistoryRange.WEEK) }
    val todayStart = remember { startOfDayMillis(System.currentTimeMillis()) }
    var customFromMillis by remember { mutableLongStateOf(todayStart - 6L * DAY_MILLIS) }
    var customToMillis by remember { mutableLongStateOf(todayStart) }
    var pickingFrom by remember { mutableStateOf(false) }
    var pickingTo by remember { mutableStateOf(false) }
    var selectedBarIdx by remember { mutableIntStateOf(-1) }

    val chipsScrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    val todayEnd = todayStart + DAY_MILLIS - 1L
    val todaySessions = remember(sessions, todayStart) {
        sessions.filter { it.startTimeMillis in todayStart..todayEnd && it.status != SessionStatus.ACTIVE }
    }
    val todaySeconds = todaySessions.sumOf { it.actualDurationSeconds }
    val todayMinutes = (todaySeconds / 60f).roundToInt()
    val todayCompletedBlocks = todaySessions.count { it.status == SessionStatus.COMPLETED }
    val dailyGoalMin = 120
    val goalPct = ((todaySeconds.toFloat() / (dailyGoalMin * 60f)) * 100f).roundToInt().coerceIn(0, 100)
    val profileColors = remember(profiles) {
        profiles.associate { it.tagUid to parseAccentColor(it.accentColorHex) }
    }

    val filteredSessions = remember(sessions, selectedRange, customFromMillis, customToMillis, todayStart) {
        val finished = sessions.filter { it.status != SessionStatus.ACTIVE }
        when (selectedRange) {
            HistoryRange.TODAY -> finished.filter { it.startTimeMillis in todayStart..todayEnd }
            HistoryRange.YESTERDAY -> {
                val from = todayStart - DAY_MILLIS
                finished.filter { it.startTimeMillis in from until todayStart }
            }
            HistoryRange.THREE_DAYS -> finished.filter { it.startTimeMillis >= todayStart - 2L * DAY_MILLIS }
            HistoryRange.WEEK -> finished.filter { it.startTimeMillis >= todayStart - 6L * DAY_MILLIS }
            HistoryRange.MONTH -> finished.filter { it.startTimeMillis >= todayStart - 29L * DAY_MILLIS }
            HistoryRange.YEAR -> finished.filter { it.startTimeMillis >= todayStart - 364L * DAY_MILLIS }
            HistoryRange.CUSTOM -> {
                val from = minOf(customFromMillis, customToMillis)
                val to = maxOf(customFromMillis, customToMillis) + DAY_MILLIS - 1L
                finished.filter { it.startTimeMillis in from..to }
            }
            HistoryRange.ALL -> finished
        }
    }

    val (streakCurrent, streakRecord) = remember(sessions, todayStart) {
        calculateStreaks(sessions, todayStart)
    }

    val chartData = remember(filteredSessions, selectedRange, todayStart, customFromMillis, customToMillis) {
        buildChartBars(filteredSessions, selectedRange, todayStart, customFromMillis, customToMillis)
    }
    val safeSelectedIdx = if (chartData.isEmpty()) -1 else {
        if (selectedBarIdx in chartData.indices) selectedBarIdx
        else chartData.indexOfLast { it.isCurrent }.takeIf { it >= 0 } ?: chartData.lastIndex
    }

    val focusRate = remember(filteredSessions) {
        if (filteredSessions.isEmpty()) 0
        else ((filteredSessions.count { it.status == SessionStatus.COMPLETED }.toFloat() / filteredSessions.size) * 100f).roundToInt()
    }
    val avgSeconds = remember(filteredSessions) {
        if (filteredSessions.isEmpty()) 0
        else filteredSessions.sumOf { it.actualDurationSeconds } / filteredSessions.size
    }
    val avgSessionLabel = if (avgSeconds < 60) "${avgSeconds}s" else "${(avgSeconds / 60f).roundToInt()}m"
    val bestBar = chartData.maxByOrNull { it.minutes }?.takeIf { it.minutes > 0 }
    val maxBarMinutes = maxOf(60, chartData.maxOfOrNull { it.minutes } ?: 60)

    if (pickingFrom) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = customFromMillis)
        DatePickerDialog(
            onDismissRequest = { pickingFrom = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { customFromMillis = startOfDayMillis(it) }
                    pickingFrom = false
                }) { Text("OK", color = FdColors.Sky) }
            },
            dismissButton = {
                TextButton(onClick = { pickingFrom = false }) { Text("Anuluj", color = FdColors.TextMuted) }
            }
        ) { DatePicker(state = pickerState) }
    }

    if (pickingTo) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = customToMillis)
        DatePickerDialog(
            onDismissRequest = { pickingTo = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { customToMillis = startOfDayMillis(it) }
                    pickingTo = false
                }) { Text("OK", color = FdColors.Sky) }
            },
            dismissButton = {
                TextButton(onClick = { pickingTo = false }) { Text("Anuluj", color = FdColors.TextMuted) }
            }
        ) { DatePicker(state = pickerState) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(FdColors.Bg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "Statystyki",
                        style = MaterialTheme.typography.titleLarge,
                        color = FdColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "LOKALNA TELEMETRIA • SQLITE",
                        style = MaterialTheme.typography.labelSmall,
                        color = FdColors.TextSubtle
                    )
                }
                Text(
                    text = pluralizePl(filteredSessions.size, "sesja", "sesje", "sesji"),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = FdColors.TextMuted
                )
            }
        }

        // Daily goal card
        item {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = FdColors.Surface,
                border = BorderStroke(1.dp, FdColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = FocusIcons.Target,
                                contentDescription = null,
                                tint = FdColors.Sky,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "DZIENNY CEL",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                letterSpacing = 0.8.sp,
                                color = FdColors.TextMuted
                            )
                        }
                        Text(
                            text = "$todayCompletedBlocks / 4 bloki",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = FdColors.TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = "$todayMinutes",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FdColors.TextPrimary
                            )
                            Text(
                                text = " / $dailyGoalMin min",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                color = FdColors.TextSubtle
                            )
                        }
                        Text(
                            text = "$goalPct%",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = FdColors.Green
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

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
                                .fillMaxWidth(goalPct / 100f)
                                .background(FdColors.Green)
                        )
                    }
                }
            }
        }

        // Streak & Focus Rate
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = FdColors.Surface,
                    border = BorderStroke(1.dp, FdColors.Border),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = FocusIcons.Flame,
                                contentDescription = null,
                                tint = FdColors.Amber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "SERIA (STREAK)",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = FdColors.TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = when (streakCurrent) {
                                0 -> "0 dni"
                                1 -> "1 dzień"
                                else -> "$streakCurrent dni z rzędu"
                            },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FdColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Rekord: ${pluralizePl(streakRecord, "dzień", "dni", "dni")}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = FdColors.TextSubtle
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = FdColors.Surface,
                    border = BorderStroke(1.dp, FdColors.Border),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = FocusIcons.TrendingUp,
                                contentDescription = null,
                                tint = FdColors.Green,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "FOCUS RATE",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = FdColors.TextMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "$focusRate%",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FdColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Śr. sesja: $avgSessionLabel",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = FdColors.TextSubtle
                        )
                        Text(
                            text = "Najlepszy: ${bestBar?.let { "${it.label} ${it.minutes}m" } ?: "—"}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = FdColors.TextSubtle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Date range chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { scope.launch { chipsScrollState.animateScrollTo((chipsScrollState.value - 240).coerceAtLeast(0)) } },
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(FdColors.Surface)
                            .border(1.dp, FdColors.Border, RoundedCornerShape(6.dp))
                    ) {
                        Icon(FocusIcons.ChevronLeft, contentDescription = "Przewiń w lewo", tint = FdColors.TextMuted, modifier = Modifier.size(14.dp))
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(chipsScrollState),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HistoryRange.entries.forEach { range ->
                            val selected = selectedRange == range
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) FdColors.Elevated else FdColors.Surface)
                                    .border(1.dp, if (selected) FdColors.Sky else FdColors.Border, RoundedCornerShape(6.dp))
                                    .clickable {
                                        selectedRange = range
                                        selectedBarIdx = -1
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = range.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (selected) FdColors.TextPrimary else FdColors.TextMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { scope.launch { chipsScrollState.animateScrollTo((chipsScrollState.value + 240).coerceAtMost(chipsScrollState.maxValue)) } },
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(FdColors.Surface)
                            .border(1.dp, FdColors.Border, RoundedCornerShape(6.dp))
                    ) {
                        Icon(FocusIcons.ChevronRight, contentDescription = "Przewiń w prawo", tint = FdColors.TextMuted, modifier = Modifier.size(14.dp))
                    }
                }

                if (selectedRange == HistoryRange.CUSTOM) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = FdColors.Surface,
                        border = BorderStroke(1.dp, FdColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DateFieldButton("Od", formatFullDate(customFromMillis), { pickingFrom = true }, Modifier.weight(1f))
                            DateFieldButton("Do", formatFullDate(customToMillis), { pickingTo = true }, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Interactive bar chart
        item {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = FdColors.Surface,
                border = BorderStroke(1.dp, FdColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SKUPIENIE (${selectedRange.label.uppercase()})",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                            color = FdColors.TextMuted
                        )
                        if (safeSelectedIdx in chartData.indices) {
                            val bar = chartData[safeSelectedIdx]
                            Text(
                                text = "${bar.label}: ${bar.minutes} min",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = FdColors.Sky
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (chartData.isEmpty()) {
                        Text(
                            text = "Brak danych dla wybranego zakresu.",
                            fontSize = 12.sp,
                            color = FdColors.TextMuted
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            chartData.forEachIndexed { idx, bar ->
                                val active = idx == safeSelectedIdx
                                val ratio = if (bar.minutes <= 0) 0.04f else (bar.minutes.toFloat() / maxBarMinutes).coerceIn(0.08f, 1f)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable { selectedBarIdx = idx },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Text(
                                        text = "${bar.minutes}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.sp,
                                        color = if (active) FdColors.Sky else FdColors.TextMuted
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        contentAlignment = Alignment.BottomCenter
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(18.dp)
                                                .fillMaxHeight(ratio)
                                                .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                                .background(
                                                    when {
                                                        active -> FdColors.Sky
                                                        bar.isCurrent -> FdColors.TextPrimary
                                                        else -> FdColors.BarInactive
                                                    }
                                                )
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = bar.label,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.5.sp,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (active) FdColors.TextPrimary else FdColors.TextSubtle,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // History header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "HISTORIA SESJI (${selectedRange.label.uppercase()})",
                    style = MaterialTheme.typography.titleSmall,
                    color = FdColors.TextMuted
                )
                Text(
                    text = "CHRONOLOGICZNIE",
                    style = MaterialTheme.typography.labelSmall,
                    color = FdColors.TextSubtle
                )
            }
        }

        if (filteredSessions.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = FdColors.Surface,
                    border = BorderStroke(1.dp, FdColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Brak zarejestrowanych sesji dla wybranego zakresu.",
                        fontSize = 12.sp,
                        color = FdColors.TextMuted,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            item {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = FdColors.Surface,
                    border = BorderStroke(1.dp, FdColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        filteredSessions.forEachIndexed { index, session ->
                            if (index > 0) HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)
                            SessionHistoryRow(
                                session = session,
                                todayStart = todayStart,
                                profileColor = profileColors[session.tagUid]
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DateFieldButton(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(FocusIcons.Calendar, contentDescription = null, tint = FdColors.TextMuted, modifier = Modifier.size(12.dp))
            Text(label, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = FdColors.TextMuted)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(FdColors.Bg)
                .border(1.dp, FdColors.Border, RoundedCornerShape(6.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Text(value, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = FdColors.TextPrimary)
        }
    }
}

@Composable
private fun SessionHistoryRow(
    session: FocusSession,
    todayStart: Long,
    profileColor: Color?
) {
    val (statusLabel, statusColor) = when (session.status) {
        SessionStatus.COMPLETED -> "Ukończona" to FdColors.Green
        SessionStatus.ABORTED_PHONE_LIFTED -> "Podniesiono telefon" to FdColors.Red
        SessionStatus.ABORTED_EMERGENCY_TIMEOUT -> "Limit nagłej przerwy" to FdColors.Red
        SessionStatus.ABORTED_MANUAL -> "Przerwano ręcznie" to FdColors.Amber
        SessionStatus.ACTIVE -> "Aktywna" to FdColors.Sky
    }
    val barColor = profileColor ?: statusColor
    val dateLabel = when {
        session.startTimeMillis >= todayStart -> "Dzisiaj"
        session.startTimeMillis >= todayStart - DAY_MILLIS -> "Wczoraj"
        else -> formatShortDate(session.startTimeMillis)
    }
    val actualMin = session.actualDurationSeconds / 60
    val plannedMin = session.plannedDurationSeconds / 60
    val durationText = if (session.status == SessionStatus.COMPLETED) {
        "$actualMin min"
    } else {
        "$actualMin / $plannedMin min"
    }
    val timeText = "${formatTimeHHMM(session.startTimeMillis)} – ${formatTimeHHMM(session.endTimeMillis)}"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(barColor)
                )
                Text(
                    text = session.profileName,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = FdColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dateLabel,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = FdColors.TextSubtle
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(statusColor.copy(alpha = 0.1f))
                    .border(1.dp, statusColor.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = statusLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = statusColor
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(durationText, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = FdColors.TextMuted)
            Text(timeText, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = FdColors.TextSubtle)
        }
    }
}

private const val DAY_MILLIS = 86_400_000L

private fun startOfDayMillis(millis: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private fun calculateStreaks(sessions: List<FocusSession>, todayStart: Long): Pair<Int, Int> {
    val activeDays = sessions
        .filter { it.status == SessionStatus.COMPLETED }
        .map { startOfDayMillis(it.startTimeMillis) }
        .toSortedSet()
    if (activeDays.isEmpty()) return 0 to 0

    var record = 1
    var run = 1
    val daysList = activeDays.toList()
    for (i in 1 until daysList.size) {
        if (daysList[i] - daysList[i - 1] in 1L..(DAY_MILLIS + 3_600_000L)) {
            run++
            if (run > record) record = run
        } else {
            run = 1
        }
    }

    var current = 0
    var cursor = if (todayStart in activeDays) todayStart else todayStart - DAY_MILLIS
    while (cursor in activeDays) {
        current++
        cursor -= DAY_MILLIS
    }
    return current to record
}

private fun buildChartBars(
    sessions: List<FocusSession>,
    range: HistoryRange,
    todayStart: Long,
    customFromMillis: Long,
    customToMillis: Long
): List<ChartBar> {
    val dayNames = listOf("Ndz", "Pon", "Wt", "Śr", "Czw", "Pt", "Sob")
    return when (range) {
        HistoryRange.TODAY, HistoryRange.YESTERDAY -> {
            val base = if (range == HistoryRange.TODAY) todayStart else todayStart - DAY_MILLIS
            val buckets = listOf(0, 4, 8, 12, 16, 20)
            buckets.map { h ->
                val start = base + h * 3_600_000L
                val end = start + 4 * 3_600_000L
                val totalSeconds = sessions.filter { it.startTimeMillis in start until end }
                    .sumOf { it.actualDurationSeconds }
                val mins = (totalSeconds / 60f).roundToInt()
                ChartBar("$h-${h + 4}", mins, isCurrent = mins > 0)
            }
        }
        HistoryRange.THREE_DAYS -> {
            (2 downTo 0).map { daysAgo ->
                val start = todayStart - daysAgo * DAY_MILLIS
                val end = start + DAY_MILLIS
                val totalSeconds = sessions.filter { it.startTimeMillis in start until end }
                    .sumOf { it.actualDurationSeconds }
                val mins = (totalSeconds / 60f).roundToInt()
                val label = when (daysAgo) {
                    0 -> "Dziś"
                    1 -> "Wcz."
                    else -> formatShortDate(start)
                }
                ChartBar(label, mins, isCurrent = daysAgo == 0)
            }
        }
        HistoryRange.WEEK -> {
            (6 downTo 0).map { daysAgo ->
                val start = todayStart - daysAgo * DAY_MILLIS
                val end = start + DAY_MILLIS
                val cal = Calendar.getInstance().apply { timeInMillis = start }
                val label = dayNames[cal.get(Calendar.DAY_OF_WEEK) - 1]
                val totalSeconds = sessions.filter { it.startTimeMillis in start until end }
                    .sumOf { it.actualDurationSeconds }
                val mins = (totalSeconds / 60f).roundToInt()
                ChartBar(label, mins, isCurrent = daysAgo == 0)
            }
        }
        HistoryRange.MONTH -> {
            (3 downTo 0).map { weekAgo ->
                val end = todayStart + DAY_MILLIS - weekAgo * 7L * DAY_MILLIS
                val start = end - 7L * DAY_MILLIS
                val totalSeconds = sessions.filter { it.startTimeMillis in start until end }
                    .sumOf { it.actualDurationSeconds }
                val mins = (totalSeconds / 60f).roundToInt()
                ChartBar("Tydz ${4 - weekAgo}", mins, isCurrent = weekAgo == 0)
            }
        }
        HistoryRange.YEAR, HistoryRange.ALL -> {
            val cal = Calendar.getInstance().apply { timeInMillis = todayStart }
            val monthNames = listOf("Sty", "Lut", "Mar", "Kwi", "Maj", "Cze", "Lip", "Sie", "Wrz", "Paź", "Lis", "Gru")
            (5 downTo 0).map { monthsAgo ->
                val m = Calendar.getInstance().apply {
                    timeInMillis = cal.timeInMillis
                    add(Calendar.MONTH, -monthsAgo)
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val start = m.timeInMillis
                val next = Calendar.getInstance().apply {
                    timeInMillis = start
                    add(Calendar.MONTH, 1)
                }.timeInMillis
                val totalSeconds = sessions.filter { it.startTimeMillis in start until next }
                    .sumOf { it.actualDurationSeconds }
                val mins = (totalSeconds / 60f).roundToInt()
                ChartBar(monthNames[m.get(Calendar.MONTH)], mins, isCurrent = monthsAgo == 0)
            }
        }
        HistoryRange.CUSTOM -> {
            val from = minOf(customFromMillis, customToMillis)
            val to = maxOf(customFromMillis, customToMillis)
            val totalDays = (((to - from) / DAY_MILLIS) + 1L).coerceAtLeast(1L)
            val buckets = minOf(6L, totalDays).toInt()
            val step = (totalDays + buckets - 1) / buckets
            (0 until buckets).map { idx ->
                val start = from + idx * step * DAY_MILLIS
                val end = minOf(to + DAY_MILLIS, start + step * DAY_MILLIS)
                val totalSeconds = sessions.filter { it.startTimeMillis in start until end }
                    .sumOf { it.actualDurationSeconds }
                val mins = (totalSeconds / 60f).roundToInt()
                ChartBar(formatShortDate(start), mins, isCurrent = idx == buckets - 1)
            }
        }
    }
}
