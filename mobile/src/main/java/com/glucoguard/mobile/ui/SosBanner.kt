package com.glucoguard.mobile.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glucoguard.mobile.SosState
import kotlinx.coroutines.delay

/** Shown at the top of the Today screen while an SOS is in progress. */
@Composable
fun SosBanner(state: SosState, onImOk: () -> Unit) {
    val s = LocalStrings.current
    when (state) {
        SosState.Idle -> Unit
        is SosState.Countdown -> {
            var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
            LaunchedEffect(state.deadlineMillis) {
                while (true) {
                    now = System.currentTimeMillis()
                    delay(500)
                }
            }
            val secondsLeft = ((state.deadlineMillis - now) / 1000).coerceAtLeast(0)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFDC2626)),
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(s.areYouOk, color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text(
                        s.sosCountdown(state.reading.mgDl, secondsLeft),
                        color = Color.White,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onImOk,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFFDC2626)),
                    ) {
                        Text(s.imOk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        SosState.Acknowledged -> Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
        ) {
            Text(
                s.youSaidOk,
                modifier = Modifier.padding(16.dp),
                color = Color(0xFF1B5E20),
            )
        }
        is SosState.Sent -> Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    if (state.sentTo.isEmpty()) s.sosNotSent else s.familyAlerted,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFDC2626),
                )
                Text(
                    if (state.sentTo.isEmpty()) s.sosNotSentHelp
                    else s.smsSentTo(state.sentTo.joinToString(), state.withLocation),
                    color = Color(0xFF7F0000),
                )
            }
        }
    }
}
