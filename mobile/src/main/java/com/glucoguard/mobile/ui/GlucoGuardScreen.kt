package com.glucoguard.mobile.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SpaceDashboard
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glucoguard.mobile.GlucoseRepository
import com.glucoguard.shared.English
import com.glucoguard.shared.SecurityPolicy
import com.glucoguard.shared.Strings

/** The text of the currently chosen language (English or Gaeilge). */
val LocalStrings = staticCompositionLocalOf<Strings> { English }

@Composable
fun GlucoGuardTheme(repository: GlucoseRepository, content: @Composable () -> Unit) {
    val language by repository.language.collectAsStateWithLifecycle()
    MaterialTheme(colorScheme = BrandColors, typography = BrandTypography) {
        CompositionLocalProvider(LocalStrings provides language.strings, content = content)
    }
}

@Composable
fun GlucoGuardScreen(repository: GlucoseRepository, onLockNow: () -> Unit) {
    val s = LocalStrings.current
    val checks by repository.security.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var showSecurity by rememberSaveable { mutableStateOf(false) }
    var showAddMedicine by remember { mutableStateOf(false) }

    // The app itself is under attack: show no health data at all.
    if (SecurityPolicy.isBlocked(checks)) {
        BlockedScreen(repository, checks)
        return
    }

    if (showSecurity) {
        BackHandler { showSecurity = false }
        SecurityScreen(checks, onBack = { showSecurity = false }, onRecheck = repository::refreshSecurity, onLockNow = onLockNow)
        return
    }

    val tabs = listOf(
        s.tabToday to Icons.Outlined.SpaceDashboard,
        s.tabMedicines to Icons.Outlined.Medication,
        s.tabDiet to Icons.Outlined.Restaurant,
        s.tabMap to Icons.Outlined.Map,
        s.tabFamily to Icons.Outlined.Groups,
    )

    Scaffold(
        containerColor = Brand.Background,
        bottomBar = {
            Box {
                NavigationBar(containerColor = Brand.Surface, tonalElevation = 0.dp) {
                    tabs.forEachIndexed { index, (label, icon) ->
                        NavigationBarItem(
                            selected = selected == index,
                            onClick = { selected = index },
                            icon = { Icon(icon, contentDescription = null) },
                            label = {
                                Text(
                                    label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected == index) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Brand.Teal,
                                selectedTextColor = Brand.Teal,
                                indicatorColor = Brand.TealSoft,
                                unselectedIconColor = Brand.Muted,
                                unselectedTextColor = Brand.Muted,
                            ),
                        )
                    }
                }
                HorizontalDivider(color = Brand.Outline)
            }
        },
        floatingActionButton = {
            if (selected == 1) {
                ExtendedFloatingActionButton(
                    onClick = { showAddMedicine = true },
                    containerColor = Brand.Teal,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(s.addMedicine) },
                )
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (selected) {
                0 -> HomeScreen(repository, onOpenSecurity = { showSecurity = true })
                1 -> MedicinesScreen(repository)
                2 -> DietScreen(repository)
                3 -> MapScreen(repository)
                else -> FamilyScreen(repository)
            }
        }
    }

    if (showAddMedicine) {
        AddMedicineDialog(
            onDismiss = { showAddMedicine = false },
            onAdd = { name, dose, hour, minute ->
                repository.addMedication(name, dose, hour, minute)
                showAddMedicine = false
            },
        )
    }
}
