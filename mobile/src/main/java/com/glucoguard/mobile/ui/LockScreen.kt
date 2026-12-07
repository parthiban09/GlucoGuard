package com.glucoguard.mobile.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glucoguard.mobile.GlucoseRepository

/**
 * Shown until the user unlocks with fingerprint/face/PIN. It reveals no health data,
 * EXCEPT the "Are you OK?" SOS card: a patient with low sugar must be able to answer
 * it without unlocking.
 */
@Composable
fun LockScreen(
    repository: GlucoseRepository,
    deviceSecure: Boolean,
    onUnlock: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
) {
    val s = LocalStrings.current
    val sosState by repository.sos.state.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize().background(Brand.heroGradient)) {
        Column(
            modifier = Modifier.fillMaxSize().systemBarsPadding().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SosBanner(sosState, onImOk = { repository.sos.acknowledge("phone lock screen") })
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(96.dp).clip(RoundedCornerShape(30.dp)).background(Brand.TealBright.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Shield, null, tint = Brand.TealBright, modifier = Modifier.size(56.dp))
                Icon(Icons.Rounded.Lock, null, tint = Brand.Navy, modifier = Modifier.size(22.dp).padding(top = 2.dp))
            }
            Spacer(Modifier.height(24.dp))
            Text("GlucoGuard", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(s.lockedTitle, color = Color.White.copy(alpha = 0.85f), fontSize = 16.sp)
            Text(s.unlockSubtitle, color = Color.White.copy(alpha = 0.6f), textAlign = TextAlign.Center, fontSize = 14.sp)
            Spacer(Modifier.weight(1f))
            if (deviceSecure) {
                Button(
                    onClick = onUnlock,
                    modifier = Modifier.fillMaxWidth().height(58.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.TealBright, contentColor = Brand.Navy),
                ) {
                    Icon(Icons.Rounded.Fingerprint, null, Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(s.unlock, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Text(s.needScreenLock, color = Color.White, textAlign = TextAlign.Center)
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onOpenSecuritySettings,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Brand.Navy),
                ) { Text(s.openSecuritySettings, fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Text("AES-256 · Android Keystore", color = Color.White.copy(alpha = 0.4f), fontSize = 11.sp)
            }
        }
    }
}
