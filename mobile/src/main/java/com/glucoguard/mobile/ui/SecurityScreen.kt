package com.glucoguard.mobile.ui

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.glucoguard.mobile.BuildConfig
import com.glucoguard.mobile.GlucoseRepository
import com.glucoguard.shared.CheckState
import com.glucoguard.shared.SecurityCheck

/** Security Centre: every protection, live, with a clear pass / warning / fail. */
@Composable
fun SecurityScreen(checks: List<SecurityCheck>, onBack: () -> Unit, onRecheck: () -> Unit, onLockNow: () -> Unit) {
    val s = LocalStrings.current
    val passed = checks.count { it.state == CheckState.PASS }
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Brand.Background).statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = s.back) }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onRecheck) { Icon(Icons.Rounded.Refresh, contentDescription = null) }
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Brand.heroGradient).padding(22.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(Brand.TealBright.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Shield, null, tint = Brand.TealBright, modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(s.securityTitle, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (checks.isEmpty()) "…" else "$passed / ${checks.size}",
                            color = Brand.TealBright,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(s.securityIntro, color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (BuildConfig.DEBUG) {
            item {
                GGCard(background = Brand.AmberSoft, border = Brand.AmberSoft) {
                    Text(s.debugBuildNote, color = Brand.Amber, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        items(checks) { check -> CheckRow(check) }
        item {
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onLockNow,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Brand.Ink),
            ) {
                Icon(Icons.Rounded.Lock, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(s.lockNow)
            }
        }
    }
}

@Composable
private fun CheckRow(check: SecurityCheck) {
    val s = LocalStrings.current
    val (icon, tint, soft) = when (check.state) {
        CheckState.PASS -> Triple(Icons.Rounded.CheckCircle, Brand.Green, Brand.GreenSoft)
        CheckState.WARN -> Triple(Icons.Rounded.Info, Brand.Amber, Brand.AmberSoft)
        CheckState.FAIL -> Triple(Icons.Rounded.Error, Brand.Red, Brand.RedSoft)
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brand.Surface).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, tint, soft, size = 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(s.check(check.kind), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = Brand.Ink)
            Text(s.checkDetail(check.kind, check.state), style = MaterialTheme.typography.bodySmall, color = Brand.InkSoft)
        }
    }
}

/** Shown instead of any health data when the app is being tampered with. SOS still works. */
@Composable
fun BlockedScreen(repository: GlucoseRepository, checks: List<SecurityCheck>) {
    val s = LocalStrings.current
    val sosState by repository.sos.state.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Brand.Background).statusBarsPadding(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item { SosBanner(sosState, onImOk = { repository.sos.acknowledge("blocked screen") }) }
        item {
            Box(Modifier.size(88.dp).clip(CircleShape).background(Brand.RedSoft), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.GppBad, null, tint = Brand.Red, modifier = Modifier.size(48.dp))
            }
        }
        item { Text(s.blockedTitle, style = MaterialTheme.typography.headlineSmall, color = Brand.Ink, textAlign = TextAlign.Center) }
        item { Text(s.blockedText, color = Brand.InkSoft, textAlign = TextAlign.Center) }
        items(checks.filter { it.state == CheckState.FAIL }) { CheckRow(it) }
        item {
            OutlinedButton(onClick = repository::refreshSecurity, shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Rounded.Refresh, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(s.securityTitle)
            }
        }
    }
}
