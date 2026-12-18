package com.example.focusdesk.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.focusdesk.data.model.DndRuleMode
import com.example.focusdesk.data.model.TagProfile
import kotlin.math.roundToInt


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditorBottomSheet(tagUid: String, existingProfile: TagProfile?, onDismiss: () -> Unit, onSave: (TagProfile) ->Unit, statusMessage: String? = null, isWarning: Boolean = false) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    var name by remember(tagUid, existingProfile) { mutableStateOf(existingProfile?.name ?: "") }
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
    val cyclesSliderState = remember(tagUid, existingProfile) {
        SliderState(
            value = (existingProfile?.totalCycles ?: 4).toFloat(),
            steps = 6,
            trackRange = 1f..8f
        )
    }
    var dndMode by remember(tagUid, existingProfile) { mutableStateOf(existingProfile?.dndMode ?: DndRuleMode.PRIORITY_ONLY) }
    var muteMedia by remember(tagUid, existingProfile) { mutableStateOf(existingProfile?.muteMedia ?: true) }

    fun applyPreset(work: Int, breakMin: Int, cycles: Int) {
        workSliderState.value = work.toFloat()
        breakSliderState.value = breakMin.toFloat()
        cyclesSliderState.value = cycles.toFloat()
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        )
        {
            if (existingProfile == null) Text("Nowy profil NFC", style = MaterialTheme.typography.titleLarge)
            else Text("Edytuj profil", style = MaterialTheme.typography.titleLarge)
            Text("Tag UID: $tagUid")
            if (statusMessage != null) {
                Text(text = statusMessage, color = if (isWarning) Color(0xFFFFB300) else Color(0xFF4CAF50))
            }

            OutlinedTextField(value = name, onValueChange = {name = it}, label = { Text("Nazwa profilu")}, singleLine = true, modifier = Modifier.fillMaxWidth())

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            )
            {
                AssistChip(onClick = { applyPreset(1, 1, 2) }, label = {Text("1/1")})
                AssistChip(onClick = { applyPreset(25, 5, 4) }, label = {Text("25/5")})
                AssistChip(onClick = { applyPreset(50, 10, 2) }, label = {Text("50/10")})
                AssistChip(onClick = { applyPreset(90, 15, 2) }, label = {Text("90/15")})
            }

            Text("Czas pracy: ${workSliderState.value.roundToInt()} min")
            Slider(
                state = workSliderState,
                onValueChange = { workSliderState.value = it }
            )

            Text("Czas przerwy: ${breakSliderState.value.roundToInt()} min")
            Slider(
                state = breakSliderState,
                onValueChange = { breakSliderState.value = it }
            )

            Text("Liczba bloków: ${cyclesSliderState.value.roundToInt()}")
            Slider(
                state = cyclesSliderState,
                onValueChange = { cyclesSliderState.value = it }
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = dndMode == DndRuleMode.PRIORITY_ONLY,
                    onClick = { dndMode = DndRuleMode.PRIORITY_ONLY },
                    label = { Text("Priorytetowe") }
                )
                FilterChip(
                    selected = dndMode == DndRuleMode.TOTAL_SILENCE,
                    onClick = { dndMode = DndRuleMode.TOTAL_SILENCE },
                    label = { Text("Całkowita cisza") }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Wycisz multimedia")
                Switch(
                    checked = muteMedia,
                    onCheckedChange = { muteMedia = it }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Anuluj")
                }
                Button(
                    onClick = {
                        val now = System.currentTimeMillis()
                        val profile = TagProfile(
                            tagUid = tagUid,
                            name = name.trim().ifBlank { "Biurko" },
                            workDurationMinutes = workSliderState.value.roundToInt(),
                            breakDurationMinutes = breakSliderState.value.roundToInt(),
                            dndMode = dndMode,
                            muteMedia = muteMedia,
                            totalCycles = cyclesSliderState.value.roundToInt(),
                            createdAt = existingProfile?.createdAt ?: now,
                            updatedAt = now
                        )
                        onSave(profile)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Zapisz")
                }
            }
        }
    }
}
