package com.example.focusdesk.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusdesk.data.model.DndRuleMode
import com.example.focusdesk.data.model.TagProfile
import com.example.focusdesk.data.model.VibrationMode
import com.example.focusdesk.ui.components.FocusIcons
import com.example.focusdesk.ui.components.parseAccentColor
import com.example.focusdesk.ui.components.pluralizePl
import com.example.focusdesk.ui.theme.FdColors

@Composable
fun PulpitScreen(
    profiles: List<TagProfile>,
    missingPermissions: List<String>,
    watchConnected: Boolean,
    onFixPermissions: () -> Unit,
    onEditProfile: (TagProfile) -> Unit,
    onAddNewTag: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FdColors.Bg)
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = "FocusDesk",
                            style = MaterialTheme.typography.titleLarge,
                            color = FdColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "OFFLINE • ROOM DB",
                            style = MaterialTheme.typography.labelSmall,
                            color = FdColors.TextSubtle
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (watchConnected) FdColors.Surface else FdColors.Elevated,
                        border = BorderStroke(
                            1.dp,
                            if (watchConnected) FdColors.Border else FdColors.Red.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (watchConnected) FdColors.Green else FdColors.Red)
                            )
                            Icon(
                                imageVector = FocusIcons.Watch,
                                contentDescription = null,
                                tint = FdColors.TextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (watchConnected) "Zegarek: OK" else "Rozłączony",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (watchConnected) FdColors.TextSecondary else FdColors.RedText
                            )
                        }
                    }
                }
            }

            if (missingPermissions.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = FdColors.RedDarkBg,
                        border = BorderStroke(1.dp, FdColors.Red),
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
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = FocusIcons.AlertTriangle,
                                        contentDescription = null,
                                        tint = FdColors.Red,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Wymagane uprawnienia",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = FdColors.TextPrimary
                                    )
                                }
                                Button(
                                    onClick = onFixPermissions,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FdColors.Red,
                                        contentColor = FdColors.Bg
                                    ),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                        horizontal = 12.dp,
                                        vertical = 4.dp
                                    ),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text("Napraw", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Column(
                                modifier = Modifier.padding(start = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                missingPermissions.forEach { perm ->
                                    Text(
                                        text = "• $perm",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = FdColors.RedText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                NfcHeroCard()
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ZAPISANE PROFILE NFC • ${pluralizePl(profiles.size, "profil", "profile", "profili").uppercase()}",
                        style = MaterialTheme.typography.titleSmall,
                        color = FdColors.TextMuted
                    )
                    Text(
                        text = "NTAG215",
                        style = MaterialTheme.typography.labelSmall,
                        color = FdColors.TextSubtle
                    )
                }
            }

            if (profiles.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = FdColors.Surface,
                        border = BorderStroke(1.dp, FdColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Brak zapisanych profili. Kliknij poniżej, aby sparować pierwszą naklejkę NFC.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FdColors.TextMuted,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                itemsIndexed(profiles, key = { _, profile -> profile.tagUid }) { _, profile ->
                    val accent = parseAccentColor(profile.accentColorHex)
                    ProfileCard(
                        profile = profile,
                        accentColor = accent,
                        onEdit = { onEditProfile(profile) }
                    )
                }
            }
        }

        HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(FdColors.Bg)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Button(
                onClick = onAddNewTag,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FdColors.TextPrimary,
                    contentColor = FdColors.Bg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Text(
                    text = "+ Dodaj nową naklejkę",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun NfcHeroCard() {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = FdColors.Surface,
        border = BorderStroke(1.dp, FdColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke1 = Stroke(width = 1.dp.toPx())
                    val dashed = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                    drawRoundRect(
                        color = FdColors.Border,
                        topLeft = Offset(2f, 2f),
                        size = Size(size.width - 4f, size.height - 4f),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                        style = stroke1
                    )
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        color = FdColors.Border,
                        radius = size.minDimension * 0.37f,
                        center = center,
                        style = dashed
                    )
                    drawCircle(
                        color = FdColors.Sky.copy(alpha = 0.45f),
                        radius = size.minDimension * 0.28f,
                        center = center,
                        style = Stroke(width = 1.25.dp.toPx())
                    )
                    drawCircle(
                        color = FdColors.TextPrimary.copy(alpha = 0.85f),
                        radius = size.minDimension * 0.19f,
                        center = center,
                        style = Stroke(width = 1.25.dp.toPx())
                    )
                    val tick = 6.dp.toPx()
                    drawLine(FdColors.TextChartDim, Offset(center.x, 4f), Offset(center.x, 4f + tick), 1.dp.toPx())
                    drawLine(FdColors.TextChartDim, Offset(center.x, size.height - 4f), Offset(center.x, size.height - 4f - tick), 1.dp.toPx())
                    drawLine(FdColors.TextChartDim, Offset(4f, center.y), Offset(4f + tick, center.y), 1.dp.toPx())
                    drawLine(FdColors.TextChartDim, Offset(size.width - 4f, center.y), Offset(size.width - 4f - tick, center.y), 1.dp.toPx())
                }
                Icon(
                    imageVector = FocusIcons.Nfc,
                    contentDescription = null,
                    tint = FdColors.TextPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Połóż telefon na naklejce NFC na biurku, aby rozpocząć sesję",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = FdColors.TextPrimary,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Odczyt NTAG215 co 1000 ms • Bufor drgań 2000 ms",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = FdColors.TextSubtle,
                    lineHeight = 14.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileCard(
    profile: TagProfile,
    accentColor: Color,
    onEdit: () -> Unit
) {
    val dndLabel = if (profile.dndMode == DndRuleMode.PRIORITY_ONLY) {
        "DND: Tylko priorytety"
    } else {
        "DND: Całkowita cisza"
    }
    val vibLabel = when (profile.vibrationMode) {
        VibrationMode.OFF -> "Wibracje: Brak"
        VibrationMode.SCREEN_ON_ONLY -> "Wibracje: Ekran wł."
        VibrationMode.ALWAYS -> "Wibracje: Zawsze"
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = FdColors.Surface,
        border = BorderStroke(1.dp, FdColors.Border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(accentColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(FdColors.Elevated)
                                .border(1.dp, FdColors.Border, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = FocusIcons.locationIcon(profile.iconKey),
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FdColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "UID ${profile.tagUid}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = FdColors.TextSubtle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(FdColors.Elevated)
                            .border(1.dp, FdColors.Border, RoundedCornerShape(6.dp))
                    ) {
                        Icon(
                            imageVector = FocusIcons.Pencil,
                            contentDescription = "Edytuj profil ${profile.name}",
                            tint = FdColors.TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SpecPill("${profile.workDurationMinutes} min / ${profile.breakDurationMinutes} min", FdColors.TextSecondary)
                    SpecPill(pluralizePl(profile.totalCycles, "blok", "bloki", "bloków"), FdColors.TextSecondary)
                    SpecPill(dndLabel, FdColors.TextMuted)
                    SpecPill(vibLabel, FdColors.TextMuted)
                    if (profile.muteMedia) {
                        SpecPill("Multimedia: 0%", FdColors.TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecPill(text: String, textColor: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(FdColors.Elevated)
            .border(1.dp, FdColors.Border, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.5.sp,
            color = textColor
        )
    }
}
