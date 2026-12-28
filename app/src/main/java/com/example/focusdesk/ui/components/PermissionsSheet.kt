package com.example.focusdesk.ui.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusdesk.ui.screens.HealthCheckItem
import com.example.focusdesk.ui.theme.FdColors

@Composable
fun PermissionsSheet(
    items: List<HealthCheckItem>,
    onContinue: () -> Unit
) {
    val allOk = items.all { it.ok }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.84f)),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            color = FdColors.Surface,
            border = BorderStroke(1.dp, FdColors.BorderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(FdColors.SwitchOffBorder)
                        .align(Alignment.CenterHorizontally)
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "KONFIGURACJA UPRAWNIEŃ",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                        color = FdColors.Sky
                    )
                    Text(
                        text = "Wszystkie dostępy w jednym miejscu",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FdColors.TextPrimary
                    )
                    Text(
                        text = "Android wymaga osobnego zatwierdzenia części uprawnień systemowych. Włącz tylko to, czego potrzebujesz.",
                        fontSize = 12.sp,
                        color = FdColors.TextMuted,
                        lineHeight = 17.sp
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = FdColors.Bg,
                    border = BorderStroke(1.dp, FdColors.Border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        items.forEachIndexed { index, item ->
                            if (index > 0) HorizontalDivider(color = FdColors.Divider, thickness = 1.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = FdColors.TextPrimary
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
                                            containerColor = FdColors.Sky,
                                            contentColor = FdColors.Bg
                                        ),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text("Włącz", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                } else {
                                    Text(
                                        text = if (item.ok) "Gotowe" else item.status,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = if (item.ok) FdColors.Green else FdColors.TextMuted
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = onContinue,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (allOk) FdColors.Green else FdColors.TextPrimary,
                        contentColor = FdColors.Bg
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(
                        text = if (allOk) "Wszystko gotowe — otwórz aplikację" else "Kontynuuj do aplikacji",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
