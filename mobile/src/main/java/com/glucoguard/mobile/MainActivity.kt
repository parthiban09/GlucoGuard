package com.glucoguard.mobile

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.glucoguard.mobile.ui.GlucoGuardScreen
import com.glucoguard.mobile.ui.GlucoGuardTheme
import com.glucoguard.mobile.ui.LockScreen

/**
 * Security on the phone screen:
 * - App lock: fingerprint, face or the phone's PIN/pattern is needed to see any data.
 *   It locks again after [RELOCK_AFTER_MS] in the background.
 * - It also locks at once when the screen turns off, and after 5 minutes without a touch.
 * - Release builds block screenshots and screen recording (FLAG_SECURE). All builds hide
 *   the app's content in the recent-apps switcher.
 * - Other apps' overlays are hidden while GlucoGuard is open, and touches that arrive
 *   through an overlay are ignored (stops "tapjacking" and fake login screens).
 * - Accessibility services that are not real assistive tools (a common malware trick)
 *   cannot read the screen.
 */
class MainActivity : FragmentActivity() {

    private val permissions =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    private var unlocked by mutableStateOf(false)
    private var deviceSecure by mutableStateOf(true)
    private var authInProgress = false
    private var autoPrompted = false
    private var wentToBackgroundAt = 0L

    private var lastInteraction = SystemClock.elapsedRealtime()
    private val idleHandler = Handler(Looper.getMainLooper())
    private val idleCheck = object : Runnable {
        override fun run() {
            if (unlocked && SystemClock.elapsedRealtime() - lastInteraction > IDLE_LOCK_MS) lock()
            idleHandler.postDelayed(this, 15_000L)
        }
    }

    /** Lock the moment the screen goes off: a phone left on a table is not left open. */
    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = lock()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        hardenWindow()
        registerReceiver(screenOffReceiver, IntentFilter(Intent.ACTION_SCREEN_OFF))

        // Notifications for alerts, SMS + location for the family SOS, STATUS check-in and the map.
        val needed = buildList {
            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
            add(Manifest.permission.SEND_SMS)
            add(Manifest.permission.RECEIVE_SMS)
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (needed.isNotEmpty()) permissions.launch(needed.toTypedArray())

        val repository = (application as GlucoGuardApp).repository
        setContent {
            GlucoGuardTheme(repository) {
                if (unlocked) {
                    GlucoGuardScreen(repository, onLockNow = ::lock)
                } else {
                    LockScreen(
                        repository = repository,
                        deviceSecure = deviceSecure,
                        onUnlock = ::authenticate,
                        onOpenSecuritySettings = {
                            startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                        },
                    )
                }
            }
        }
    }

    private fun hardenWindow() {
        if (!BuildConfig.DEBUG) {
            window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        }
        if (Build.VERSION.SDK_INT >= 31) window.setHideOverlayWindows(true)
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false)
        window.decorView.filterTouchesWhenObscured = true
        if (Build.VERSION.SDK_INT >= 34) {
            window.decorView.setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_YES)
        }
    }

    private fun lock() {
        if (!unlocked) return
        unlocked = false
        autoPrompted = false
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        lastInteraction = SystemClock.elapsedRealtime()
    }

    override fun onDestroy() {
        unregisterReceiver(screenOffReceiver)
        super.onDestroy()
    }

    override fun onStart() {
        super.onStart()
        (application as GlucoGuardApp).repository.refreshSecurity()
        idleHandler.post(idleCheck)
        val away = SystemClock.elapsedRealtime() - wentToBackgroundAt
        if (unlocked && wentToBackgroundAt > 0 && away > RELOCK_AFTER_MS) {
            unlocked = false
            autoPrompted = false
        }
    }

    override fun onResume() {
        super.onResume()
        if (!unlocked && !authInProgress && !autoPrompted) {
            autoPrompted = true
            authenticate()
        }
    }

    override fun onStop() {
        super.onStop()
        idleHandler.removeCallbacks(idleCheck)
        // The PIN screen is a separate activity: don't count it as "leaving the app".
        if (!authInProgress) wentToBackgroundAt = SystemClock.elapsedRealtime()
    }

    private fun authenticate() {
        val canAuth = BiometricManager.from(this).canAuthenticate(AUTHENTICATORS)
        deviceSecure = canAuth == BiometricManager.BIOMETRIC_SUCCESS
        if (!deviceSecure) return

        val strings = (application as GlucoGuardApp).repository.strings
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    authInProgress = false
                    lastInteraction = SystemClock.elapsedRealtime()
                    unlocked = true
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    authInProgress = false
                }
            },
        )
        authInProgress = true
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(strings.unlock + " GlucoGuard")
                .setSubtitle(strings.unlockSubtitle)
                .setAllowedAuthenticators(AUTHENTICATORS)
                .build()
        )
    }

    private companion object {
        /** Fingerprint/face (strong class) or the phone's own PIN, pattern or password. */
        const val AUTHENTICATORS = BIOMETRIC_STRONG or DEVICE_CREDENTIAL
        const val RELOCK_AFTER_MS = 60_000L
        const val IDLE_LOCK_MS = 5 * 60_000L
    }
}
