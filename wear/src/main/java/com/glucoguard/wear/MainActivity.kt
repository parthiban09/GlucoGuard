package com.glucoguard.wear

import android.Manifest
import android.app.KeyguardManager
import androidx.compose.runtime.mutableStateOf
import android.content.pm.PackageManager
import android.os.Build
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.result.contract.ActivityResultContracts
import org.osmdroid.config.Configuration
import java.io.File
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.glucoguard.shared.GlucoseSimulator
import com.glucoguard.shared.MedReminder
import com.glucoguard.shared.Scenario
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {

    /** The watch shows sugar levels on the wrist: warn if it has no screen lock. */
    private val watchSecure = mutableStateOf(true)

    private val permissions =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { startLocationSharing() }

    private fun startLocationSharing() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            startForegroundService(Intent(this, LocationShareService::class.java))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Release builds: no screenshots/screen recording of health data.
        if (!BuildConfig.DEBUG) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        }
        if (Build.VERSION.SDK_INT >= 31) window.setHideOverlayWindows(true)
        window.decorView.filterTouchesWhenObscured = true
        // Map tiles cached privately inside the app.
        Configuration.getInstance().apply {
            userAgentValue = packageName
            osmdroidBasePath = File(cacheDir, "osmdroid")
            osmdroidTileCache = File(cacheDir, "osmdroid/tiles")
        }

        val needed = buildList {
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (needed.isEmpty()) startLocationSharing() else permissions.launch(needed.toTypedArray())

        setContent {
            WatchApp(
                onTaken = { reminder ->
                    lifecycleScope.launch { WatchState.markTaken(applicationContext, reminder) }
                },
                onImOk = { lifecycleScope.launch { WatchState.sosOk(applicationContext) } },
                watchSecure = watchSecure.value,
            )
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { runDemoIfNoPhone() }
        }
    }

    override fun onResume() {
        super.onResume()
        watchSecure.value = getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
    }

    /**
     * With a paired phone, data comes from [PhoneListenerService].
     * Without one, the watch simulates a day on its own so it can still be demoed.
     */
    private suspend fun runDemoIfNoPhone() {
        val phones = runCatching { Wearable.getNodeClient(this).connectedNodes.await() }
            .getOrDefault(emptyList())
        if (phones.isNotEmpty()) {
            WatchState.demoMode.value = false
            return
        }

        WatchState.demoMode.value = true
        val simulator = GlucoseSimulator()
        var tick = 0
        while (true) {
            // A 3-minute loop: normal → meal spike → normal → going low → normal.
            when (tick % 36) {
                0 -> simulator.setScenario(Scenario.NORMAL)
                8 -> simulator.setScenario(Scenario.AFTER_MEAL)
                16 -> simulator.setScenario(Scenario.NORMAL)
                22 -> simulator.setScenario(Scenario.GOING_LOW)
                30 -> simulator.setScenario(Scenario.NORMAL)
            }
            if (tick == 3) {
                WatchState.onMedReminder(applicationContext, MedReminder(-1, "Metformin", "500 mg · after food"))
            }
            WatchState.onReading(applicationContext, simulator.next())
            WatchState.checkDemoSosTimeout(applicationContext)
            tick++
            delay(5_000)
        }
    }
}
