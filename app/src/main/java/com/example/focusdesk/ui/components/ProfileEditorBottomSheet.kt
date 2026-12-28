package com.example.focusdesk.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusdesk.data.model.DndRuleMode
import com.example.focusdesk.data.model.TagProfile
import com.example.focusdesk.data.model.VibrationMode
import com.example.focusdesk.data.model.VibrationPattern
import com.example.focusdesk.ui.theme.FdColors
import kotlin.math.roundToInt

private data class TimePreset(
    val label: String,
    val workMinutes: Int,
    val breakMinutes: Int,
    val blocksCount: Int? = null
)

private val PROD_PRESETS = listOf(
    TimePreset("Szybki 15/3", 15, 3, 2),
    TimePreset("Pomodoro 25/5", 25, 5),
    TimePreset("Ultradian 50/10", 50, 10),
    TimePreset("Maraton 90/15", 90, 15)
)

private val ICON_KEYS = listOf("biurko", "biblioteka", "biuro", "dom")
private val ACCENT_COLORS = listOf(
    "#38BDF8" to "Stalowy",
    "#22C55E" to "Szmaragd",
    "#F59E0B" to "Bursztyn",
    "#F4F6F8" to "Biel"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditorBottomSheet(
    tagUid: String,
    existingProfile: TagProfile?,
    onDismiss: () -> Unit,
    onSave: (TagProfile) -> Unit,
    onDelete: ((TagProfile) -> Unit)? = null,
    statusMessage: String? = null,
    isWarning: Boolean = false
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    var name by remember(tagUid, existingProfile) { mutableStateOf(existingProfile?.name ?: "") }
    var nameError by remember(tagUid, existingProfile) { mutableStateOf<String?>(null) }
    var iconKey by remember(tagUid, existingProfile) { mutableStateOf(existingProfile?.iconKey ?: "biurko") }
    var accentColorHex by remember(tagUid, existingProfile) { mutableStateOf(existingProfile?.accentColorHex ?: "#38BDF8") }

    val workSliderState = remember(tagUid, existingProfile) {
        SliderState(
            value = (existingProfile?.workDurationMinutes ?: 25).toFloat(),
            trackRange = 1f..120f
        )
    }
    val breakSliderState = remember(tagUid, existingProfile) {
        SliderState(
            value = (existingProfile?.breakDurationMinutes ?: 5).toFloat(),
            trackRange = 1f..30f
        )
    }
    var blocksCount by remember(tagUid, existingProfile) {
        mutableIntStateOf((existingProfile?.totalCycles ?: 4).coerceIn(1, 8))
    }
    var dndMode by remember(tagUid, existingProfile) {
        mutableStateOf(existingProfile?.dndMode ?: DndRuleMode.PRIORITY_ONLY)
    }
    var muteMedia by remember(tagUid, existingProfile) {
        mutableStateOf(existingProfile?.muteMedia ?: true)
    }
    var vibrationMode by remember(tagUid, existingProfile) {
        mutableStateOf(existingProfile?.vibrationMode ?: VibrationMode.ALWAYS)
    }
    var vibrationPattern by remember(tagUid, existingProfile) {
        mutableStateOf(existingProfile?.vibrationPattern ?: VibrationPattern.STANDARD)
    }
    var breakWarningSeconds by remember(tagUid, existingProfile) {
        mutableIntStateOf(existingProfile?.breakWarningSeconds ?: 10)
    }
    var enableNotifications by remember(tagUid, existingProfile) {
        mutableStateOf(existingProfile?.enableNotifications ?: true)
    }
    var overtimePenaltyEnabled by remember(tagUid, existingProfile) {
        mutableStateOf(existingProfile?.overtimePenaltyEnabled ?: true)
    }
    var showAdvanced by remember(tagUid, existingProfile) { mutableStateOf(false) }
    var confirmDelete by remember(tagUid, existingProfile) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FdColors.Surface,
        contentColor = FdColors.TextPrimary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(FdColors.SwitchOffBorder)
            )
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (existingProfile == null) "Nowy profil NFC" else "Edytor profilu NFC",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FdColors.TextPrimary
                    )
                    Text(
                        text = "UID: $tagUid • ISO 14443-3A",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = FdColors.TextSubtle
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(FdColors.Elevated)
                        .border(1.dp, FdColors.Border, RoundedCornerShape(6.dp))
                ) {
                    Icon(
                        imageVector = FocusIcons.Close,
                        contentDescription = "Zamknij",
                        tint = FdColors.TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            HorizontalDivider(color = FdColors.Border, thickness = 1.dp)

            // Body
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (statusMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isWarning) FdColors.AmberDarkBg else FdColors.GreenDarkBg,
                        border = BorderStroke(
                            1.dp,
                            (if (isWarning) FdColors.Amber else FdColors.Green).copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = if (isWarning) FocusIcons.AlertTriangle else FocusIcons.CheckCircle,
                                contentDescription = null,
                                tint = if (isWarning) FdColors.Amber else FdColors.Green,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = statusMessage,
                                fontSize = 11.5.sp,
                                color = if (isWarning) FdColors.AmberText else FdColors.TextPrimary,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                // Name field
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Nazwa profilu",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = FdColors.TextSecondary
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (nameError != null && it.isNotBlank()) nameError = null
                        },
                        placeholder = { Text("np. Biurko Domowe", color = FdColors.TextSubtle, fontSize = 13.sp) },
                        singleLine = true,
                        isError = nameError != null,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FdColors.Sky,
                            unfocusedBorderColor = FdColors.Border,
                            errorBorderColor = FdColors.Red,
                            focusedContainerColor = FdColors.Bg,
                            unfocusedContainerColor = FdColors.Bg,
                            focusedTextColor = FdColors.TextPrimary,
                            unfocusedTextColor = FdColors.TextPrimary,
                            cursorColor = FdColors.Sky
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (nameError != null) {
                        Text(
                            text = nameError!!,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = FdColors.Red
                        )
                    }
                }

                // Compact icon & accent color selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Ikona",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = FdColors.TextMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ICON_KEYS.forEach { key ->
                                val active = iconKey == key
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (active) FdColors.Elevated else FdColors.Bg)
                                        .border(
                                            1.dp,
                                            if (active) FdColors.Sky else FdColors.Border,
                                            RoundedCornerShape(6.dp)
                                        )
                                        .clickable { iconKey = key },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = FocusIcons.locationIcon(key),
                                        contentDescription = key,
                                        tint = if (active) parseAccentColor(accentColorHex) else FdColors.TextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Kolor wskaźnika",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = FdColors.TextMuted
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ACCENT_COLORS.forEach { (hex, label) ->
                                val active = accentColorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (active) FdColors.Elevated else FdColors.Bg)
                                        .border(
                                            1.dp,
                                            if (active) FdColors.TextPrimary else FdColors.Border,
                                            RoundedCornerShape(6.dp)
                                        )
                                        .clickable { accentColorHex = hex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(parseAccentColor(hex))
                                    )
                                }
                            }
                        }
                    }
                }

                // Presets + sliders card
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = FdColors.Bg,
                    border = BorderStroke(1.dp, FdColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "PRESETY CZASOWE",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            color = FdColors.TextMuted
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            PROD_PRESETS.chunked(2).forEach { rowPresets ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowPresets.forEach { preset ->
                                        val selected = workSliderState.value.roundToInt() == preset.workMinutes &&
                                            breakSliderState.value.roundToInt() == preset.breakMinutes &&
                                            (preset.blocksCount == null || blocksCount == preset.blocksCount)
                                        SelectableSegment(
                                            label = preset.label,
                                            selected = selected,
                                            onClick = {
                                                workSliderState.value = preset.workMinutes.toFloat()
                                                breakSliderState.value = preset.breakMinutes.toFloat()
                                                preset.blocksCount?.let { blocksCount = it }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)

                        // Work duration slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Czas pracy", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = FdColors.TextSecondary)
                                Text(
                                    "${workSliderState.value.roundToInt()} min",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FdColors.Sky
                                )
                            }
                            Slider(
                                state = workSliderState,
                                onValueChange = { workSliderState.value = it },
                                colors = SliderDefaults.colors(
                                    thumbColor = FdColors.Sky,
                                    activeTrackColor = FdColors.Sky,
                                    inactiveTrackColor = FdColors.Border
                                )
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("1 min", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = FdColors.TextSubtle)
                                Text("60 min", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = FdColors.TextSubtle)
                                Text("120 min", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = FdColors.TextSubtle)
                            }
                        }

                        HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)

                        // Break duration slider
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Czas przerwy", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = FdColors.TextSecondary)
                                Text(
                                    "${breakSliderState.value.roundToInt()} min",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FdColors.Sky
                                )
                            }
                            Slider(
                                state = breakSliderState,
                                onValueChange = { breakSliderState.value = it },
                                colors = SliderDefaults.colors(
                                    thumbColor = FdColors.Sky,
                                    activeTrackColor = FdColors.Sky,
                                    inactiveTrackColor = FdColors.Border
                                )
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("1 min", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = FdColors.TextSubtle)
                                Text("15 min", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = FdColors.TextSubtle)
                                Text("30 min", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = FdColors.TextSubtle)
                            }
                        }
                    }
                }

                // Blocks stepper (1–8)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = FdColors.Bg,
                    border = BorderStroke(1.dp, FdColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Liczba bloków w cyklu (1–8)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = FdColors.TextSecondary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = { if (blocksCount > 1) blocksCount-- },
                                enabled = blocksCount > 1,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(FdColors.Elevated)
                                    .border(1.dp, FdColors.Border, RoundedCornerShape(6.dp))
                            ) {
                                Icon(
                                    imageVector = FocusIcons.Minus,
                                    contentDescription = "Zmniejsz",
                                    tint = if (blocksCount > 1) FdColors.TextPrimary else FdColors.TextSubtle,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = "$blocksCount",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FdColors.TextPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(24.dp)
                            )
                            IconButton(
                                onClick = { if (blocksCount < 8) blocksCount++ },
                                enabled = blocksCount < 8,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(FdColors.Elevated)
                                    .border(1.dp, FdColors.Border, RoundedCornerShape(6.dp))
                            ) {
                                Icon(
                                    imageVector = FocusIcons.Plus,
                                    contentDescription = "Zwiększ",
                                    tint = if (blocksCount < 8) FdColors.TextPrimary else FdColors.TextSubtle,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                // DND segmented control
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Tryb Nie przeszkadzać (DND)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = FdColors.TextSecondary
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = FdColors.Bg,
                        border = BorderStroke(1.dp, FdColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SelectableSegment(
                                label = "Tylko priorytety",
                                selected = dndMode == DndRuleMode.PRIORITY_ONLY,
                                onClick = { dndMode = DndRuleMode.PRIORITY_ONLY },
                                modifier = Modifier.weight(1f)
                            )
                            SelectableSegment(
                                label = "Całkowita cisza",
                                selected = dndMode == DndRuleMode.TOTAL_SILENCE,
                                onClick = { dndMode = DndRuleMode.TOTAL_SILENCE },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Mute media
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = FdColors.Bg,
                    border = BorderStroke(1.dp, FdColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    EditorToggleRow(
                        label = "Wycisz multimedia (audio do 0)",
                        checked = muteMedia,
                        onCheckedChange = { muteMedia = it }
                    )
                }

                // Collapsible advanced settings (real Room v4 settings)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = FdColors.Bg,
                    border = BorderStroke(1.dp, FdColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAdvanced = !showAdvanced }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = FocusIcons.Sliders,
                                    contentDescription = null,
                                    tint = FdColors.TextMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Opcje zaawansowane",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = FdColors.TextSecondary
                                )
                            }
                            Icon(
                                imageVector = if (showAdvanced) FocusIcons.ChevronUp else FocusIcons.ChevronDown,
                                contentDescription = null,
                                tint = FdColors.TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        if (showAdvanced) {
                            HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Wibracje alarmu", fontSize = 11.sp, color = FdColors.TextMuted)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        SelectableSegment("Brak", vibrationMode == VibrationMode.OFF, { vibrationMode = VibrationMode.OFF }, Modifier.weight(1f))
                                        SelectableSegment("Ekran wł.", vibrationMode == VibrationMode.SCREEN_ON_ONLY, { vibrationMode = VibrationMode.SCREEN_ON_ONLY }, Modifier.weight(1f))
                                        SelectableSegment("Zawsze", vibrationMode == VibrationMode.ALWAYS, { vibrationMode = VibrationMode.ALWAYS }, Modifier.weight(1f))
                                    }
                                }

                                if (vibrationMode != VibrationMode.OFF) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Wzorzec wibracji", fontSize = 11.sp, color = FdColors.TextMuted)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                            SelectableSegment("Krótki", vibrationPattern == VibrationPattern.SHORT, { vibrationPattern = VibrationPattern.SHORT }, Modifier.weight(1f))
                                            SelectableSegment("Standard", vibrationPattern == VibrationPattern.STANDARD, { vibrationPattern = VibrationPattern.STANDARD }, Modifier.weight(1f))
                                            SelectableSegment("Mocny", vibrationPattern == VibrationPattern.STRONG, { vibrationPattern = VibrationPattern.STRONG }, Modifier.weight(1f))
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Ostrzeżenie przed końcem przerwy", fontSize = 11.sp, color = FdColors.TextMuted)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        listOf(0, 10, 30, 60).forEach { seconds ->
                                            SelectableSegment(
                                                label = if (seconds == 0) "Koniec" else "${seconds}s",
                                                selected = breakWarningSeconds == seconds,
                                                onClick = { breakWarningSeconds = seconds },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)
                            EditorToggleRow(
                                label = "Powiadomienia alarmowe",
                                checked = enableNotifications,
                                onCheckedChange = { enableNotifications = it }
                            )
                            HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)
                            EditorToggleRow(
                                label = "Kara czasowa za spóźnienie",
                                checked = overtimePenaltyEnabled,
                                onCheckedChange = { overtimePenaltyEnabled = it }
                            )
                        }
                    }
                }
            }

            // Footer
            HorizontalDivider(color = FdColors.Border, thickness = 1.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FdColors.SheetBg)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (confirmDelete && existingProfile != null && onDelete != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = FdColors.RedDarkBg,
                        border = BorderStroke(1.dp, FdColors.Red.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Usunąć profil „${existingProfile.name}”? Tej operacji nie można cofnąć.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = FdColors.TextPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { confirmDelete = false },
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, FdColors.Border),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Anuluj", color = FdColors.TextSecondary, fontSize = 12.sp)
                                }
                                Button(
                                    onClick = {
                                        onDelete(existingProfile)
                                        confirmDelete = false
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = FdColors.Red, contentColor = FdColors.Bg),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Tak, usuń", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (existingProfile != null && onDelete != null) {
                            OutlinedButton(
                                onClick = { confirmDelete = true },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, FdColors.Red.copy(alpha = 0.5f)),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Icon(
                                    imageVector = FocusIcons.Trash,
                                    contentDescription = null,
                                    tint = FdColors.Red,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Usuń", color = FdColors.Red, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        Button(
                            onClick = {
                                val cleanName = name.trim()
                                if (cleanName.isBlank()) {
                                    nameError = "Wpisz nazwę profilu"
                                    return@Button
                                }
                                val now = System.currentTimeMillis()
                                onSave(
                                    TagProfile(
                                        tagUid = tagUid,
                                        name = cleanName,
                                        workDurationMinutes = workSliderState.value.roundToInt(),
                                        breakDurationMinutes = breakSliderState.value.roundToInt(),
                                        dndMode = dndMode,
                                        muteMedia = muteMedia,
                                        totalCycles = blocksCount,
                                        vibrationMode = vibrationMode,
                                        vibrationPattern = vibrationPattern,
                                        breakWarningSeconds = breakWarningSeconds,
                                        enableNotifications = enableNotifications,
                                        overtimePenaltyEnabled = overtimePenaltyEnabled,
                                        iconKey = iconKey,
                                        accentColorHex = accentColorHex,
                                        createdAt = existingProfile?.createdAt ?: now,
                                        updatedAt = now
                                    )
                                )
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FdColors.TextPrimary,
                                contentColor = FdColors.Bg
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Text("Zapisz profil", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectableSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) FdColors.Elevated else FdColors.Surface)
            .border(1.dp, if (selected) FdColors.Sky else FdColors.Border, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) FdColors.TextPrimary else FdColors.TextMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun EditorToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = FdColors.TextSecondary,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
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
