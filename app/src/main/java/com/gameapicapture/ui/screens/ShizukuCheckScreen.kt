package com.gameapicapture.ui.screens

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gameapicapture.ui.theme.*

@Composable
fun ShizukuCheckScreen(
    shizukuAvailable: Boolean,
    permissionGranted: Boolean,
    onRequestPermission: () -> Unit,
    onRetryCheck: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val scale by pulse.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1000)),
        label = "scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceDark),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Pulsing icon
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .scale(scale)
                    .clip(CircleShape)
                    .background(ErrorRed.copy(alpha = 0.15f))
                    .border(2.dp, ErrorRed.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Shizuku Missing",
                    tint = ErrorRed,
                    modifier = Modifier.size(48.dp)
                )
            }

            // Title
            Text(
                text = "Shizuku Missing",
                color = ErrorRed,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )

            Text(
                text = "This app requires Shizuku to access\nrestricted Android directories.",
                color = TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )

            // Status cards
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceCard)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatusRow(
                    label = "Shizuku Running",
                    ok = shizukuAvailable,
                    note = if (!shizukuAvailable) "Open Shizuku app and start the service" else "Running"
                )
                Divider(color = DividerColor)
                StatusRow(
                    label = "Permission Granted",
                    ok = permissionGranted,
                    note = if (!permissionGranted) "Grant permission via the button below" else "Granted"
                )
            }

            // Instructions
            if (!shizukuAvailable) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SurfaceElevated),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Setup Instructions", color = ProxyBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("1. Install Shizuku from Play Store", color = TextSecondary, fontSize = 12.sp)
                        Text("2. Open Shizuku and tap 'Start via ADB'", color = TextSecondary, fontSize = 12.sp)
                        Text("3. Or pair with a PC via: adb shell sh /sdcard/Android/data/moe.shizuku.privileged.api/start.sh", color = TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        Text("4. Return here and grant permission", color = TextSecondary, fontSize = 12.sp)
                    }
                }
            }

            // Action buttons
            if (shizukuAvailable && !permissionGranted) {
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ProxyGreen),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Grant Shizuku Permission", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = onRetryCheck,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
            ) {
                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Re-check Status")
            }
        }
    }
}

@Composable
private fun StatusRow(label: String, ok: Boolean, note: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(note, color = if (ok) SuccessGreen else TextMuted, fontSize = 11.sp)
        }
        Icon(
            imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = null,
            tint = if (ok) SuccessGreen else ErrorRed,
            modifier = Modifier.size(22.dp)
        )
    }
}
