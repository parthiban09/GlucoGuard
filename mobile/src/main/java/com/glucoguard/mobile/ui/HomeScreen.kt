package com.glucoguard.mobile.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glucoguard.mobile.GlucoseRepository
import com.glucoguard.shared.Advice
import com.glucoguard.shared.FastingMode
import com.glucoguard.shared.GlucoseReading
import com.glucoguard.shared.GlucoseStatus
import com.glucoguard.shared.HealthAdvisor
import com.glucoguard.shared.Language
import com.glucoguard.shared.Scenario
import com.glucoguard.shared.SecurityPolicy
import java.time.LocalTime

@Composable
fun HomeScreen(repository: GlucoseRepository, onOpenSecurity: () -> Unit) {
    val readings by repository.readings.collectAsStateWithLifecycle()
    val scenario by repository.scenario.collectAsStateWithLifecycle()
    val sosState by repository.sos.state.collectAsStateWithLifecycle()
    val language by repository.language.collectAsStateWithLifecycle()
    val patientName by repository.contacts.patientName.collectAsStateWithLifecycle()
    val checks by repository.security.collectAsStateWithLifecycle()
    val voice by repository.voice.collectAsStateWithLifecycle()
    val fasting by repository.fasting.collectAsStateWithLifecycle()
    val latest = readings.lastOrNull()
    val s = LocalStrings.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.greeting(LocalTime.now().hour).uppercase(), style = Overline, color = Brand.Teal)
                    Text(
                        patientName.ifBlank { "GlucoGuard" },
                        style = MaterialTheme.typography.headlineMedium,
                        color = Brand.Ink,
                        maxLines = 1,
                    )
                }
                IconButton(onClick = { repository.setVoice(!voice) }) {
                    Icon(
                        if (voice) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = s.spokenAlerts,
                        tint = if (voice) Brand.Teal else Brand.Muted,
                    )
                }
                Segmented(Language.entries, language, { if (it == Language.ENGLISH) "EN" else "GA" }, repository::setLanguage)
            }
            Spacer(Modifier.height(10.dp))
            val good = checks.isNotEmpty() && SecurityPolicy.isAllGood(checks)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(
                    text = if (good || checks.isEmpty()) s.protectedLabel else s.checkSecurity,
                    color = if (good || checks.isEmpty()) Brand.Teal else Brand.Red,
                    background = if (good || checks.isEmpty()) Brand.TealSoft else Brand.RedSoft,
                    icon = if (good || checks.isEmpty()) Icons.Rounded.VerifiedUser else Icons.Rounded.GppMaybe,
                    onClick = onOpenSecurity,
                )
                if (fasting != FastingMode.OFF) {
                    Pill(s.fastingPill(fasting), Brand.Violet, Brand.VioletSoft, icon = Icons.Rounded.NightsStay)
                }
            }
        }
        item { SosBanner(sosState, onImOk = { repository.sos.acknowledge("phone") }) }
        item { HeroCard(latest, readings) }
        if (latest != null) {
            item { AdviceCard(HealthAdvisor.adviceFor(latest, s, fasting)) }
        }
        item {
            GGCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.last4Hours, style = MaterialTheme.typography.titleMedium, color = Brand.Ink)
                        Text(s.target + " mg/dL", style = MaterialTheme.typography.bodySmall, color = Brand.InkSoft)
                    }
                    LiveDot(s.updatedNow)
                }
                Spacer(Modifier.height(14.dp))
                GlucoseChart(readings, Modifier.fillMaxWidth().height(170.dp))
            }
        }
        item { DemoControls(scenario, repository::setScenario) }
        item {
            Text(s.disclaimer, style = MaterialTheme.typography.bodySmall, color = Brand.Muted)
        }
    }
}

@Composable
private fun HeroCard(latest: GlucoseReading?, readings: List<GlucoseReading>) {
    val s = LocalStrings.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brand.heroGradient)
            .padding(20.dp),
    ) {
        Text(s.sugarNow.uppercase(), style = Overline, color = Color.White.copy(alpha = 0.6f))
        Spacer(Modifier.height(8.dp))
        if (latest == null) {
            Text(s.waitingForSensor, color = Color.White)
            return@Column
        }
        val accent = latest.status.accent()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
                GlucoseGauge(latest.mgDl, accent, Modifier.fillMaxSize())
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${latest.mgDl}", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1).sp)
                    Text("mg/dL", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                }
            }
            Spacer(Modifier.width(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.clip(CircleShape).background(accent.copy(alpha = 0.18f)).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
                    Spacer(Modifier.width(6.dp))
                    Text(s.status(latest.status), color = accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(latest.trend.arrow, color = Color.White, fontSize = 30.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(s.trend(latest.trend), color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.1f)))
        Spacer(Modifier.height(14.dp))
        val inRange = readings.count { it.status == GlucoseStatus.IN_RANGE }
        val tir = if (readings.isEmpty()) 0 else inRange * 100 / readings.size
        val avg = if (readings.isEmpty()) 0 else readings.sumOf { it.mgDl } / readings.size
        Row(Modifier.fillMaxWidth()) {
            StatTile(s.timeInRange, "$tir", "%", Modifier.weight(1f))
            StatTile(s.average, "$avg", "mg/dL", Modifier.weight(1f))
            StatTile(s.readingsLabel, "${readings.size}", null, Modifier.weight(0.8f))
        }
    }
}

@Composable
private fun AdviceCard(advice: Advice) {
    val s = LocalStrings.current
    val alert = !advice.exerciseAllowed
    GGCard {
        Row(verticalAlignment = Alignment.Top) {
            IconBadge(
                Icons.Rounded.TipsAndUpdates,
                tint = if (alert) Brand.Amber else Brand.Teal,
                background = if (alert) Brand.AmberSoft else Brand.TealSoft,
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(s.healthAdvice.uppercase(), style = Overline, color = Brand.Muted)
                Text(advice.title, style = MaterialTheme.typography.titleLarge, color = Brand.Ink)
                Spacer(Modifier.height(4.dp))
                Text(advice.message, style = MaterialTheme.typography.bodyMedium, color = Brand.InkSoft)
            }
        }
        Spacer(Modifier.height(14.dp))
        Pill(
            text = if (advice.exerciseAllowed) s.activitySafe else s.activityRest,
            color = if (advice.exerciseAllowed) Brand.Green else Brand.Amber,
            background = if (advice.exerciseAllowed) Brand.GreenSoft else Brand.AmberSoft,
            icon = if (advice.exerciseAllowed) Icons.Rounded.DirectionsWalk else Icons.Rounded.Hotel,
        )
    }
}

@Composable
private fun LiveDot(label: String) {
    Row(
        Modifier.clip(CircleShape).background(Brand.GreenSoft).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(Brand.Green))
        Spacer(Modifier.width(6.dp))
        Text(label, color = Brand.Green, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DemoControls(current: Scenario, onSelect: (Scenario) -> Unit) {
    val s = LocalStrings.current
    GGCard(background = Color(0xFFFAFBFD)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.Science, Brand.Violet, Brand.VioletSoft, size = 36.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(s.demoTitle, style = MaterialTheme.typography.titleMedium, color = Brand.Ink)
                Text(s.demoSubtitle, style = MaterialTheme.typography.bodySmall, color = Brand.InkSoft)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Scenario.entries.forEach { scenario ->
                FilterChip(
                    selected = scenario == current,
                    onClick = { onSelect(scenario) },
                    label = { Text(s.scenario(scenario)) },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Brand.Ink,
                        selectedLabelColor = Color.White,
                    ),
                )
            }
        }
    }
}

@Composable
private fun GlucoseChart(readings: List<GlucoseReading>, modifier: Modifier = Modifier) {
    val line = Brand.Teal
    val labelColor = android.graphics.Color.parseColor("#94A3B8")
    Canvas(modifier) {
        val minY = 40f
        val maxY = 320f
        val left = 30.dp.toPx()
        val w = size.width - left
        fun y(value: Float) = size.height * (1f - (value.coerceIn(minY, maxY) - minY) / (maxY - minY))

        // Target band and guide lines.
        drawRoundRect(
            color = Color(0xFF16A34A).copy(alpha = 0.08f),
            topLeft = Offset(left, y(180f)),
            size = Size(w, y(70f) - y(180f)),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
        )
        val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 8f))
        val paint = android.graphics.Paint().apply {
            color = labelColor
            textSize = 10.sp.toPx()
            isAntiAlias = true
        }
        listOf(70f, 180f, 250f).forEach { v ->
            drawLine(Color(0xFFCBD5E1), Offset(left, y(v)), Offset(size.width, y(v)), 1.dp.toPx(), pathEffect = dash)
            drawContext.canvas.nativeCanvas.drawText(v.toInt().toString(), 0f, y(v) + 4.dp.toPx(), paint)
        }
        if (readings.size < 2) return@Canvas

        val stepX = w / (GlucoseRepository.MAX_POINTS - 1)
        val firstSlot = GlucoseRepository.MAX_POINTS - readings.size
        fun x(i: Int) = left + (firstSlot + i) * stepX
        val path = Path()
        readings.forEachIndexed { i, r ->
            val px = x(i)
            val py = y(r.mgDl.toFloat())
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        val fill = Path().apply {
            addPath(path)
            lineTo(x(readings.lastIndex), size.height)
            lineTo(x(0), size.height)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(line.copy(alpha = 0.22f), Color.Transparent)))
        drawPath(path, line, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        val last = readings.last()
        val c = Offset(x(readings.lastIndex), y(last.mgDl.toFloat()))
        drawCircle(Color(last.status.colorArgb).copy(alpha = 0.2f), 10.dp.toPx(), c)
        drawCircle(Color.White, 6.dp.toPx(), c)
        drawCircle(Color(last.status.colorArgb), 4.dp.toPx(), c)
    }
}
