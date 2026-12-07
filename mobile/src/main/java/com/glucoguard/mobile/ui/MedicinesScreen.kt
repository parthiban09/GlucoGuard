package com.glucoguard.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glucoguard.mobile.GlucoseRepository
import com.glucoguard.shared.DoseStep
import com.glucoguard.shared.Fasting
import com.glucoguard.shared.FastingMode
import com.glucoguard.shared.MissedDoseTracker

@Composable
fun MedicinesScreen(repository: GlucoseRepository) {
    val medications by repository.medications.collectAsStateWithLifecycle()
    val fasting by repository.fasting.collectAsStateWithLifecycle()
    val s = LocalStrings.current
    val taken = medications.count { it.takenToday }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader(s.todaysMedicines, subtitle = s.tabMedicines) }
        item {
            GGCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { if (medications.isEmpty()) 0f else taken / medications.size.toFloat() },
                            modifier = Modifier.fillMaxSize(),
                            color = Brand.Teal,
                            trackColor = Brand.TealSoft,
                            strokeWidth = 6.dp,
                            strokeCap = StrokeCap.Round,
                        )
                        Text("$taken/${medications.size}", fontWeight = FontWeight.Bold, color = Brand.Ink, fontSize = 14.sp)
                    }
                    Spacer(Modifier.width(16.dp))
                    Text(
                        if (medications.isNotEmpty() && taken == medications.size) s.allTaken else s.medsProgress(taken, medications.size),
                        style = MaterialTheme.typography.titleMedium,
                        color = Brand.Ink,
                    )
                }
            }
        }
        items(medications, key = { it.id }) { med ->
            GGCard(border = if (med.takenToday) Brand.Outline else Brand.Outline) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(
                        if (med.takenToday) Icons.Rounded.CheckCircle else Icons.Rounded.Medication,
                        tint = if (med.takenToday) Brand.Green else Brand.Blue,
                        background = if (med.takenToday) Brand.GreenSoft else Brand.BlueSoft,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(med.name, style = MaterialTheme.typography.titleMedium, color = Brand.Ink)
                        Text(med.dose, style = MaterialTheme.typography.bodyMedium, color = Brand.InkSoft)
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                            Icon(Icons.Rounded.Schedule, null, tint = Brand.Muted, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(med.timeLabel, style = MaterialTheme.typography.labelMedium, color = Brand.Muted)
                        }
                    }
                    when {
                        med.takenToday -> Pill(s.takenToday, Brand.Green, Brand.GreenSoft)
                        med.missed == DoseStep.FAMILY_ALERTED -> Pill(s.familyTold, Brand.Red, Brand.RedSoft)
                        med.missed == DoseStep.NUDGED -> Pill(s.remindedAgain, Brand.Amber, Brand.AmberSoft)
                    }
                }
                if (fasting != FastingMode.OFF && Fasting.causesLowsWhileFasting(med.name)) {
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.WarningAmber, null, tint = Brand.Amber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.fastMedWarning(med.name), style = MaterialTheme.typography.bodySmall, color = Brand.Ink)
                    }
                }
                if (!med.takenToday) {
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { repository.remindNow(med) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Rounded.Watch, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.remind)
                        }
                        Button(
                            onClick = { repository.markTaken(med.id) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Brand.Teal),
                        ) {
                            Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.taken)
                        }
                    }
                }
            }
        }
        item {
            Text(s.medsFootnote, style = MaterialTheme.typography.bodySmall, color = Brand.Muted)
            Spacer(Modifier.height(6.dp))
            Text(
                s.missedInfo(MissedDoseTracker.NUDGE_AFTER_SECONDS, MissedDoseTracker.FAMILY_AFTER_SECONDS),
                style = MaterialTheme.typography.bodySmall,
                color = Brand.Muted,
            )
        }
    }
}

@Composable
fun AddMedicineDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, dose: String, hour: Int, minute: Int) -> Unit,
) {
    val s = LocalStrings.current
    var name by remember { mutableStateOf("") }
    var dose by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("08:00") }

    val parsedTime = Regex("""^(\d{1,2}):(\d{2})$""").matchEntire(time.trim())?.let {
        val h = it.groupValues[1].toInt()
        val m = it.groupValues[2].toInt()
        if (h in 0..23 && m in 0..59) h to m else null
    }
    val valid = name.isNotBlank() && parsedTime != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.addMedicine) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(s.medName) }, singleLine = true)
                OutlinedTextField(dose, { dose = it }, label = { Text(s.medDose) }, singleLine = true)
                OutlinedTextField(
                    time,
                    { time = it },
                    label = { Text(s.medTime) },
                    singleLine = true,
                    isError = parsedTime == null,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = { parsedTime?.let { (h, m) -> onAdd(name.trim(), dose.trim(), h, m) } },
            ) { Text(s.add) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } },
    )
}
