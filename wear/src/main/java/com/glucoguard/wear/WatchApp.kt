package com.glucoguard.wear

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import android.os.SystemClock
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.viewinterop.AndroidView
import com.glucoguard.shared.GeoFix
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.TitleCard
import com.glucoguard.shared.DietPlan
import com.glucoguard.shared.FastingMode
import com.glucoguard.shared.GlucoseReading
import com.glucoguard.shared.HealthAdvisor
import com.glucoguard.shared.Language
import com.glucoguard.shared.MedReminder
import com.glucoguard.shared.Strings
import kotlinx.coroutines.delay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.wear.compose.material.CardDefaults
import androidx.wear.compose.material.Icon

private val Teal = Color(0xFF0F766E)
private val Slate = Color(0xFF162032)

@Composable
fun WatchApp(onTaken: (MedReminder) -> Unit, onImOk: () -> Unit, watchSecure: Boolean = true) {
    val reading by WatchState.reading.collectAsStateWithLifecycle()
    val sos by WatchState.sos.collectAsStateWithLifecycle()
    val pendingMed by WatchState.pendingMed.collectAsStateWithLifecycle()
    val demoMode by WatchState.demoMode.collectAsStateWithLifecycle()
    val language by WatchState.language.collectAsStateWithLifecycle()
    val myLocation by WatchState.myLocation.collectAsStateWithLifecycle()
    val fasting by WatchState.fasting.collectAsStateWithLifecycle()
    val s = language.strings

    MaterialTheme {
        val listState = rememberScalingLazyListState()
        Scaffold(timeText = { TimeText() }) {
            ScalingLazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
            ) {
                when (val state = sos) {
                    is WatchSos.Prompt -> item { SosPrompt(state, s, onImOk) }
                    WatchSos.FamilyAlerted -> item {
                        Text(
                            s.familyAlertedWatch,
                            color = Color(0xFFFF5252),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 20.dp),
                        )
                    }
                    null -> Unit
                }

                item { GlucoseHeader(reading, s) }

                if (fasting != FastingMode.OFF) {
                    item {
                        Chip(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {},
                            label = { Text(s.fastingPill(fasting), fontWeight = FontWeight.Bold) },
                            icon = { Icon(Icons.Rounded.NightsStay, null) },
                            colors = ChipDefaults.chipColors(backgroundColor = Color(0xFF4C1D95), contentColor = Color.White, iconColor = Color(0xFFC4B5FD)),
                        )
                    }
                }

                if (!watchSecure) {
                    item {
                        Chip(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {},
                            label = { Text(s.watchNoLock, fontSize = 12.sp, maxLines = 3) },
                            icon = { Icon(Icons.Rounded.LockOpen, null) },
                            colors = ChipDefaults.chipColors(backgroundColor = Color(0xFF7C2D12), contentColor = Color.White, iconColor = Color(0xFFFDBA74)),
                        )
                    }
                }

                pendingMed?.let { med ->
                    item {
                        Chip(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onTaken(med) },
                            label = { Text(s.takeMedicine(med.name), fontWeight = FontWeight.Bold) },
                            secondaryLabel = { Text("${med.dose} · ${s.tapWhenTaken}") },
                            icon = { Icon(Icons.Rounded.Medication, contentDescription = null) },
                            colors = ChipDefaults.chipColors(backgroundColor = Teal, contentColor = Color.White, secondaryContentColor = Color.White.copy(alpha = 0.8f), iconColor = Color.White),
                        )
                    }
                }

                reading?.let { r ->
                    val advice = HealthAdvisor.adviceFor(r, s, fasting)
                    item {
                        TitleCard(
                            onClick = {},
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.TipsAndUpdates, null, tint = Color(0xFF2DD4BF), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(advice.title, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            },
                            backgroundPainter = CardDefaults.cardBackgroundPainter(Slate, Slate),
                        ) {
                            Text(advice.message, fontSize = 13.sp, color = Color(0xFFCBD5E1))
                        }
                    }
                    if (advice.exerciseAllowed) {
                        item { WalkTimerChip(s) }
                    }
                }

                item {
                    val meal = DietPlan.nextMeal(s, fasting = fasting)
                    TitleCard(
                        onClick = {},
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Restaurant, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(meal.name, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        },
                        time = { Text(meal.timeLabel, color = Color(0xFF94A3B8)) },
                        backgroundPainter = CardDefaults.cardBackgroundPainter(Slate, Slate),
                    ) {
                        Column {
                            meal.items.take(3).forEach { Text("• $it", fontSize = 13.sp, color = Color(0xFFCBD5E1)) }
                        }
                    }
                }

                item { WatchMap(myLocation, s) }

                if (demoMode) {
                    // With a phone, the language follows the phone. In demo mode, switch it here.
                    item {
                        Chip(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                WatchState.language.value =
                                    if (language == Language.ENGLISH) Language.IRISH else Language.ENGLISH
                            },
                            label = { Text("${s.language}: ${language.displayName}") },
                            icon = { Icon(Icons.Rounded.Translate, null) },
                            colors = ChipDefaults.chipColors(backgroundColor = Slate, contentColor = Color.White, iconColor = Color(0xFF2DD4BF)),
                        )
                    }
                    item {
                        Text(
                            s.demoNoPhone,
                            fontSize = 11.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlucoseHeader(reading: GlucoseReading?, s: Strings) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (reading == null) {
            Text(s.waitingForSugar, textAlign = TextAlign.Center)
            return@Box
        }
        val color = Color(reading.status.brightArgb)
        Box(Modifier.size(150.dp), contentAlignment = Alignment.Center) {
            WatchGauge(reading.mgDl, color, Modifier.fillMaxSize())
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${reading.mgDl}", fontSize = 42.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(" ${reading.trend.arrow}", fontSize = 22.sp, color = color)
                }
                Text("mg/dL", fontSize = 11.sp, color = Color(0xFF94A3B8))
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier.clip(CircleShape).background(color.copy(alpha = 0.2f)).padding(horizontal = 10.dp, vertical = 3.dp),
                ) {
                    Text(s.status(reading.status), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
                }
            }
        }
    }
}

/** 270° arc gauge from 40 to 400 mg/dL with the 70–180 target zone shaded. */
@Composable
private fun WatchGauge(mgDl: Int, accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val start = 135f
        val total = 270f
        fun angle(v: Float) = total * ((v.coerceIn(40f, 400f) - 40f) / 360f)
        val stroke = 10.dp.toPx()
        val inset = stroke / 2 + 2.dp.toPx()
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        val tl = Offset(inset, inset)
        drawArc(Color(0xFF1E293B), start, total, false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        drawArc(Color(0xFF34D399).copy(alpha = 0.3f), start + angle(70f), angle(180f) - angle(70f), false, tl, arcSize, style = Stroke(stroke))
        drawArc(accent, start, angle(mgDl.toFloat()).coerceAtLeast(4f), false, tl, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        val a = Math.toRadians((start + angle(mgDl.toFloat())).toDouble())
        val r = arcSize.width / 2
        val knob = Offset(size.width / 2 + (r * kotlin.math.cos(a)).toFloat(), size.height / 2 + (r * kotlin.math.sin(a)).toFloat())
        drawCircle(Color.White, stroke * 0.7f, knob)
        drawCircle(accent, stroke * 0.4f, knob)
    }
}

/** Big, easy-to-hit button: elderly patients must be able to tap it while unwell. */
@Composable
private fun SosPrompt(prompt: WatchSos.Prompt, s: Strings, onImOk: () -> Unit) {
    var secondsLeft by remember(prompt) { mutableIntStateOf(0) }
    LaunchedEffect(prompt) {
        while (true) {
            secondsLeft = ((prompt.deadlineElapsed - SystemClock.elapsedRealtime()) / 1000).toInt().coerceAtLeast(0)
            delay(500)
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(s.areYouOk, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF5252))
        Chip(
            modifier = Modifier.fillMaxWidth().height(64.dp).padding(top = 4.dp),
            onClick = onImOk,
            label = { Text(s.imOk, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White) },
            secondaryLabel = { Text(s.familyAlertedIn(secondsLeft), color = Color.White) },
            colors = ChipDefaults.chipColors(backgroundColor = Color(0xFFC62828)),
        )
    }
}

/** "Command to do physical activity": a 10-minute walk countdown. */
@Composable
private fun WalkTimerChip(s: Strings) {
    var secondsLeft by remember { mutableIntStateOf(0) }

    LaunchedEffect(secondsLeft > 0) {
        while (secondsLeft > 0) {
            delay(1_000)
            secondsLeft--
        }
    }

    Chip(
        modifier = Modifier.fillMaxWidth(),
        onClick = { secondsLeft = if (secondsLeft > 0) 0 else 10 * 60 },
        label = {
            Text(
                if (secondsLeft > 0) s.walking("${secondsLeft / 60}:${(secondsLeft % 60).toString().padStart(2, '0')}")
                else s.startWalk,
                fontWeight = FontWeight.Bold
            )
        },
        secondaryLabel = { Text(if (secondsLeft > 0) s.tapToStop else s.goodForSugar) },
        icon = { Icon(Icons.Rounded.DirectionsWalk, null) },
        colors = ChipDefaults.chipColors(
            backgroundColor = Color(0xFF14532D),
            contentColor = Color.White,
            secondaryContentColor = Color(0xFFBBF7D0),
            iconColor = Color(0xFF4ADE80),
        ),
    )
}

/** Small map showing where the watch (the patient) is right now. */
@Composable
private fun WatchMap(fix: GeoFix?, s: Strings) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.LocationOn, null, tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(s.yourLocation, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        if (fix == null) {
            Text(s.waitingForWatchLocation, fontSize = 11.sp, color = Color.Gray, textAlign = TextAlign.Center)
            return@Column
        }
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(20.dp)),
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(false)
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    controller.setZoom(16.0)
                    onResume()
                }
            },
            update = { map ->
                val point = GeoPoint(fix.latitude, fix.longitude)
                map.overlays.removeAll { it is Marker }
                map.overlays.add(Marker(map).apply { position = point; setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM) })
                map.controller.setCenter(point)
                map.invalidate()
            },
            onRelease = { it.onDetach() },
        )
        Text("%.4f, %.4f".format(fix.latitude, fix.longitude), fontSize = 11.sp, color = Color.Gray)
    }
}
