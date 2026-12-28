package com.example.focusdesk.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusdesk.ui.components.FocusIcons
import com.example.focusdesk.ui.theme.FdColors

data class HealthCheckItem(
    val label: String,
    val sublabel: String? = null,
    val status: String,
    val ok: Boolean,
    val onFix: (() -> Unit)? = null
)

@Composable
fun DiagnostykaScreen(
    healthItems: List<HealthCheckItem>,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onClearHistory: () -> Unit,
    statusMessage: String?,
    modifier: Modifier = Modifier
) {
    var confirmClear by remember { mutableStateOf(false) }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = FdColors.Surface,
            titleContentColor = FdColors.TextPrimary,
            textContentColor = FdColors.TextSecondary,
            title = { Text("Potwierdzenie usunięcia", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) },
            text = { Text("Usunąć historię sesji? Profile tagów NFC zostaną zachowane.", fontSize = 13.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClear = false
                        onClearHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FdColors.Red, contentColor = FdColors.Bg),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text("Wyczyść", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("Anuluj", color = FdColors.TextMuted, fontSize = 12.sp)
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(FdColors.Bg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "Diagnostyka",
                        style = MaterialTheme.typography.titleLarge,
                        color = FdColors.TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "SPRZĘT • UPRAWNIENIA • ROOM SQLITE",
                        style = MaterialTheme.typography.labelSmall,
                        color = FdColors.TextSubtle
                    )
                }
                Text(
                    text = "OFFLINE v1.0",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = FdColors.TextSubtle
                )
            }
        }

        // System health panel
        item {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = FdColors.Surface,
                border = BorderStroke(1.dp, FdColors.Border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PANEL ZDROWIA SYSTEMU",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            letterSpacing = 0.8.sp,
                            color = FdColors.TextMuted
                        )
                    }
                    HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)

                    healthItems.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (item.ok) FdColors.Green else FdColors.Red)
                                )
                                Column {
                                    Text(
                                        text = item.label,
                                        fontSize = 12.sp,
                                        color = FdColors.TextSecondary
                                    )
                                    if (item.sublabel != null) {
                                        Text(
                                            text = item.sublabel,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            color = FdColors.TextSubtle
                                        )
                                    }
                                }
                            }

                            if (!item.ok && item.onFix != null) {
                                Button(
                                    onClick = item.onFix,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FdColors.Red,
                                        contentColor = FdColors.Bg
                                    ),
                                    shape = RoundedCornerShape(5.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text("Napraw", fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                Text(
                                    text = item.status,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = if (item.ok) FdColors.Green else FdColors.Red
                                )
                            }
                        }
                    }
                }
            }
        }

        // Data & Backup section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DANE I KOPIA ZAPASOWA (ROOM SQLITE)",
                        style = MaterialTheme.typography.titleSmall,
                        color = FdColors.TextMuted
                    )
                    Icon(
                        imageVector = FocusIcons.Database,
                        contentDescription = null,
                        tint = FdColors.TextSubtle,
                        modifier = Modifier.size(14.dp)
                    )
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
                        OutlinedButton(
                            onClick = onExportCsv,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, FdColors.BorderButton),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = FdColors.Elevated),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(FocusIcons.FileSpreadsheet, contentDescription = null, tint = FdColors.Green, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Eksportuj historię do CSV", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = FdColors.TextPrimary)
                            }
                        }

                        OutlinedButton(
                            onClick = onExportJson,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, FdColors.BorderButton),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = FdColors.Elevated),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(FocusIcons.Download, contentDescription = null, tint = FdColors.Sky, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Eksportuj pełny backup JSON", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = FdColors.TextPrimary)
                            }
                        }

                        OutlinedButton(
                            onClick = { confirmClear = true },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, FdColors.Red.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(FocusIcons.Trash, contentDescription = null, tint = FdColors.Red, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Wyczyść historię sesji", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = FdColors.Red)
                            }
                        }
                    }
                }
            }
        }

        if (statusMessage != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = FdColors.Elevated,
                    border = BorderStroke(1.dp, FdColors.Sky),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statusMessage,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = FdColors.TextPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}
