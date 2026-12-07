package com.glucoguard.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glucoguard.mobile.GlucoseRepository
import com.glucoguard.shared.Fasting
import com.glucoguard.shared.FastingMode
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DinnerDining
import androidx.compose.material.icons.rounded.EmojiFoodBeverage
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.RiceBowl
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.glucoguard.shared.DietPlan

@Composable
fun DietScreen(repository: GlucoseRepository) {
    val s = LocalStrings.current
    val fasting by repository.fasting.collectAsStateWithLifecycle()
    val medications by repository.medications.collectAsStateWithLifecycle()
    val meals = remember(s, fasting) { DietPlan.meals(s, fasting) }
    val next = remember(s, fasting) { DietPlan.nextMeal(s, fasting = fasting) }
    val icons = listOf(
        Icons.Rounded.LocalCafe, Icons.Rounded.BakeryDining, Icons.Rounded.Spa,
        Icons.Rounded.RiceBowl, Icons.Rounded.EmojiFoodBeverage, Icons.Rounded.DinnerDining,
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenHeader(if (fasting == FastingMode.OFF) s.dietTitle else s.fastingPill(fasting), subtitle = s.tabDiet) }
        item {
            FastingCard(
                mode = fasting,
                riskyMedicines = medications.map { it.name }.distinct().filter(Fasting::causesLowsWhileFasting),
                onSelect = repository::setFasting,
            )
        }
        itemsIndexed(meals) { index, meal ->
            val isNext = meal == next
            GGCard(
                background = if (isNext) Brand.TealSoft else Brand.Surface,
                border = if (isNext) Brand.TealBright.copy(alpha = 0.5f) else Brand.Outline,
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    IconBadge(
                        icons[index % icons.size],
                        tint = if (isNext) Color.White else Brand.Teal,
                        background = if (isNext) Brand.Teal else Brand.TealSoft,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(meal.name, style = MaterialTheme.typography.titleMedium, color = Brand.Ink, modifier = Modifier.weight(1f))
                            Text(meal.timeLabel, style = MaterialTheme.typography.labelLarge, color = Brand.InkSoft)
                        }
                        if (isNext) {
                            Text(s.nextPrefix.trim().trimEnd(':', '·', '-').uppercase(), style = Overline, color = Brand.Teal)
                        }
                        Spacer(Modifier.height(6.dp))
                        meal.items.forEach {
                            Row(Modifier.padding(vertical = 2.dp)) {
                                Text("•", color = Brand.TealBright, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(8.dp))
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = Brand.InkSoft)
                            }
                        }
                    }
                }
            }
        }
        item { ListCard(s.avoidTitle, s.avoidItems, Icons.Rounded.Block, Brand.Red, Brand.RedSoft) }
        item { ListCard(s.lowRescueTitle, s.rescueItems, Icons.Rounded.LocalHospital, Brand.Amber, Brand.AmberSoft) }
        item {
            Text(s.dietDisclaimer, style = MaterialTheme.typography.bodySmall, color = Brand.Muted)
        }
    }
}

/** Fasting / festival mode: pick a fast to change the meal plan, the advice and the low-sugar warnings. */
@Composable
private fun FastingCard(mode: FastingMode, riskyMedicines: List<String>, onSelect: (FastingMode) -> Unit) {
    val s = LocalStrings.current
    val on = mode != FastingMode.OFF
    GGCard(
        background = if (on) Brand.VioletSoft else Brand.Surface,
        border = if (on) Brand.VioletSoft else Brand.Outline,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.NightsStay, tint = if (on) Color.White else Brand.Violet, background = if (on) Brand.Violet else Brand.VioletSoft)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(s.fastingTitle, style = MaterialTheme.typography.titleMedium, color = Brand.Ink)
                Text(s.fastingIntro, style = MaterialTheme.typography.bodySmall, color = Brand.InkSoft)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FastingMode.entries.forEach { option ->
                FilterChip(
                    selected = option == mode,
                    onClick = { onSelect(option) },
                    label = { Text(s.fastingName(option)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Brand.Violet,
                        selectedLabelColor = Color.White,
                    ),
                )
            }
        }
        if (on) {
            Spacer(Modifier.height(8.dp))
            s.fastingRules.forEach {
                Row(Modifier.padding(vertical = 2.dp)) {
                    Text("•", color = Brand.Violet, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = Brand.InkSoft)
                }
            }
            Spacer(Modifier.height(8.dp))
            val warnings = riskyMedicines.map(s::fastMedWarning).ifEmpty { listOf(s.fastMedGeneral) }
            warnings.forEach {
                Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(vertical = 2.dp)) {
                    Icon(Icons.Rounded.WarningAmber, null, tint = Brand.Amber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = Brand.Ink, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun ListCard(title: String, lines: List<String>, icon: ImageVector, tint: Color, soft: Color) {
    GGCard(background = soft, border = soft) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, tint, Color.White, size = 36.dp)
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = Brand.Ink)
        }
        Spacer(Modifier.height(10.dp))
        lines.forEach {
            Row(Modifier.padding(vertical = 2.dp)) {
                Text("•", color = tint, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, color = Brand.InkSoft)
            }
        }
    }
}
