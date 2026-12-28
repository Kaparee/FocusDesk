package com.example.focusdesk.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.focusdesk.ui.theme.FdColors

@Composable
fun PairingWaitSheet(
    onCancel: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "nfcPulse")
    val outerScale by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Restart),
        label = "scale"
    )
    val outerAlpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Restart),
        label = "alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.8f)),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            color = FdColors.Surface,
            border = BorderStroke(1.dp, FdColors.BorderStrong),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(FdColors.SwitchOffBorder)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "KROK 1 Z 2 • PAROWANIE NFC",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            letterSpacing = 1.2.sp,
                            color = FdColors.Sky
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Przyłóż NOWĄ naklejkę NFC do plecków telefonu",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FdColors.TextPrimary,
                            lineHeight = 22.sp
                        )
                    }
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(FdColors.Elevated)
                            .border(1.dp, FdColors.Border, RoundedCornerShape(6.dp))
                    ) {
                        Icon(
                            imageVector = FocusIcons.Close,
                            contentDescription = "Anuluj parowanie",
                            tint = FdColors.TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .padding(vertical = 12.dp)
                        .size(116.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .scale(outerScale)
                            .alpha(outerAlpha)
                            .border(1.5.dp, FdColors.Sky, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .border(1.dp, FdColors.Sky.copy(alpha = 0.45f), CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(FdColors.Elevated)
                            .border(1.dp, FdColors.Sky, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = FocusIcons.Nfc,
                            contentDescription = null,
                            tint = FdColors.TextPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Text(
                    text = "Nasłuch NTAG215 (ISO 14443-3A) • Automatyczny odczyt NDEF",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = FdColors.TextMuted,
                    textAlign = TextAlign.Center
                )

                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, FdColors.Border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(
                        text = "Anuluj parowanie",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = FdColors.TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}
