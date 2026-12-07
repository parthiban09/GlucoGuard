package com.glucoguard.mobile

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.glucoguard.shared.GeoFix
import com.glucoguard.shared.GlucoseReading
import com.glucoguard.shared.Sos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

sealed interface SosState {
    /** Sugar is fine. */
    data object Idle : SosState

    /** Sugar is low; waiting for the patient to tap "I'm OK". */
    data class Countdown(val reading: GlucoseReading, val deadlineMillis: Long) : SosState

    /** The patient responded. No new prompt until sugar is back to 70+. */
    data object Acknowledged : SosState

    /** Nobody responded, so the family was alerted. */
    data class Sent(val atMillis: Long, val sentTo: List<String>, val withLocation: Boolean) : SosState
}

/**
 * The family SOS flow:
 * sugar < 70 → "Are you OK?" on phone + watch → no answer in [Sos.WAIT_SECONDS] → SMS to family.
 */
class SosManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val contacts: ContactsStore,
    private val wear: WearSync,
    private val notifier: Notifier,
    private val sms: SmsSender,
    /** The patient's watch location, preferred for the SOS because the patient wears the watch. */
    private val watchLocation: () -> GeoFix?,
    /** Called when "Are you OK?" starts, so the alert can also be spoken. */
    private val onPrompt: (GlucoseReading) -> Unit = {},
) {
    private val _state = MutableStateFlow<SosState>(SosState.Idle)
    val state: StateFlow<SosState> = _state.asStateFlow()

    private val _history = MutableStateFlow<List<String>>(emptyList())
    val history: StateFlow<List<String>> = _history.asStateFlow()

    private var timeoutJob: Job? = null

    fun onReading(reading: GlucoseReading) {
        val low = Sos.isSosLevel(reading.mgDl)
        when (val current = _state.value) {
            SosState.Idle -> if (low) startCountdown(reading)
            is SosState.Countdown -> if (low) {
                _state.value = current.copy(reading = reading)
            } else {
                finish("cancel", "Sugar recovered to ${reading.mgDl} mg/dL before the timer ended")
            }
            SosState.Acknowledged, is SosState.Sent -> if (!low) {
                _state.value = SosState.Idle
                log("Sugar back to ${reading.mgDl} mg/dL")
            }
        }
    }

    /** The patient tapped "I'm OK" on the phone, the notification, or the watch. */
    fun acknowledge(source: String) {
        if (_state.value !is SosState.Countdown) return
        finish("ok", "Patient tapped \"I'm OK\" on the $source")
        _state.value = SosState.Acknowledged
    }

    fun sendTestSms(): String {
        val list = contacts.contacts.value
        if (list.isEmpty()) return "Add a family contact first."
        if (!sms.allowed) return "Allow SMS permission first."
        val text = Sos.buildTestMessage(contacts.patientName.value, contacts.language.value.strings)
        val sent = list.filter { sms.send(it.phone, text) }
        log("Test SMS sent to ${sent.joinToString { it.name }.ifEmpty { "nobody (failed)" }}")
        return if (sent.size == list.size) "Test SMS sent." else "Some messages failed. Check the numbers."
    }

    private fun startCountdown(reading: GlucoseReading) {
        val deadline = System.currentTimeMillis() + Sos.WAIT_SECONDS * 1000L
        _state.value = SosState.Countdown(reading, deadline)
        log("Low sugar ${reading.mgDl} mg/dL: asked \"Are you OK?\"")
        notifier.sosPrompt(reading)
        onPrompt(reading)
        scope.launch { wear.sendSosStart(Sos.WAIT_SECONDS, reading.mgDl) }
        timeoutJob?.cancel()
        timeoutJob = scope.launch {
            delay(Sos.WAIT_SECONDS * 1000L)
            alertFamily()
        }
    }

    private fun alertFamily() {
        val countdown = _state.value as? SosState.Countdown ?: return
        val location = bestLocation()
        val text = Sos.buildMessage(
            patientName = contacts.patientName.value,
            reading = countdown.reading,
            waitedSeconds = Sos.WAIT_SECONDS,
            latitude = location?.latitude,
            longitude = location?.longitude,
            strings = contacts.language.value.strings,
        )
        val list = contacts.contacts.value
        val sentTo = when {
            list.isEmpty() -> {
                log("No response, but no family contacts are saved")
                emptyList()
            }
            !sms.allowed -> {
                log("No response, but SMS permission is not allowed")
                emptyList()
            }
            else -> list.filter { sms.send(it.phone, text) }.map { it.name }
        }
        if (sentTo.isNotEmpty()) {
            val where = when {
                location == null -> "without location (not available)"
                location.fromWatch -> "with the watch's location"
                else -> "with the phone's location"
            }
            log("No response: SOS SMS sent to ${sentTo.joinToString()} $where")
        }
        notifier.sosSent(sentTo)
        timeoutJob = null
        scope.launch { wear.sendSosEnd("sent") }
        _state.value = SosState.Sent(System.currentTimeMillis(), sentTo, withLocation = location != null)
    }

    private fun finish(watchResult: String, message: String) {
        timeoutJob?.cancel()
        timeoutJob = null
        notifier.cancelSos()
        log(message)
        scope.launch { wear.sendSosEnd(watchResult) }
        _state.value = SosState.Idle
    }

    data class SosLocation(val latitude: Double, val longitude: Double, val fromWatch: Boolean)

    /** The watch's location if it is recent, otherwise the phone's. */
    fun bestLocation(): SosLocation? {
        watchLocation()?.takeIf { it.isValid() && it.ageMillis() < GeoFix.FRESH_FOR_MILLIS }?.let {
            return SosLocation(it.latitude, it.longitude, fromWatch = true)
        }
        return lastKnownLocation()?.let { SosLocation(it.latitude, it.longitude, fromWatch = false) }
    }

    @SuppressLint("MissingPermission")
    private fun lastKnownLocation(): Location? {
        if (!hasPermission(Manifest.permission.ACCESS_FINE_LOCATION) &&
            !hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
        ) return null
        val lm = context.getSystemService(LocationManager::class.java) ?: return null
        return lm.getProviders(true)
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
    }

    private fun hasPermission(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    /** Adds a line to the alert history shown in the Family tab. Never includes phone numbers. */
    fun log(message: String) {
        val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())
        _history.update { (listOf("$time  $message") + it).take(30) }
        if (BuildConfig.DEBUG) Log.i(TAG, message)
    }

    private companion object {
        const val TAG = "GlucoGuardSOS"
    }
}
