package com.glucoguard.wear

import android.content.Context
import android.os.SystemClock
import com.glucoguard.shared.FastingMode
import com.glucoguard.shared.GeoFix
import com.glucoguard.shared.HealthAdvisor
import com.glucoguard.shared.GlucoseReading
import com.glucoguard.shared.Language
import com.glucoguard.shared.Strings
import com.glucoguard.shared.GlucoseStatus
import com.glucoguard.shared.MedReminder
import com.glucoguard.shared.Sos
import com.glucoguard.shared.WearPaths
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

sealed interface WatchSos {
    /** "Are you OK?" is showing. [deadlineElapsed] uses SystemClock.elapsedRealtime(). */
    data class Prompt(val deadlineElapsed: Long, val mgDl: Int) : WatchSos

    data object FamilyAlerted : WatchSos
}

/** Everything the watch knows right now. Shared by the UI and the background listener. */
object WatchState {

    private val _reading = MutableStateFlow<GlucoseReading?>(null)
    val reading: StateFlow<GlucoseReading?> = _reading.asStateFlow()

    private val _pendingMed = MutableStateFlow<MedReminder?>(null)
    val pendingMed: StateFlow<MedReminder?> = _pendingMed.asStateFlow()

    /** True when no phone is connected and the watch simulates data itself. */
    val demoMode = MutableStateFlow(false)

    /** Language chosen on the phone (or on the watch in demo mode). */
    val language = MutableStateFlow(Language.ENGLISH)
    val strings: Strings get() = language.value.strings

    /** Spoken alerts, set on the phone (on by default). */
    val voice = MutableStateFlow(true)

    /** Fasting / festival mode, set on the phone. */
    val fasting = MutableStateFlow(FastingMode.OFF)

    /** This watch's latest location. Memory only. */
    val myLocation = MutableStateFlow<GeoFix?>(null)

    private val _sos = MutableStateFlow<WatchSos?>(null)
    val sos: StateFlow<WatchSos?> = _sos.asStateFlow()

    private var lastAlertStatus: GlucoseStatus? = null
    private var demoSosAcknowledged = false

    fun onReading(context: Context, reading: GlucoseReading) {
        _reading.value = reading
        val status = reading.status
        if (status.isAlert && status != lastAlertStatus) {
            WatchAlerts.glucose(context, reading)
            // Below 70 the "Are you OK?" prompt speaks instead.
            if (!Sos.isSosLevel(reading.mgDl)) {
                WatchSpeaker.say(context) { s ->
                    s.spokenGlucose(reading.mgDl, s.status(reading.status), HealthAdvisor.adviceFor(reading, s, fasting.value).title)
                }
            }
        }
        lastAlertStatus = if (status.isAlert) status else null

        val low = Sos.isSosLevel(reading.mgDl)
        if (!low) {
            demoSosAcknowledged = false
            if (_sos.value is WatchSos.FamilyAlerted) _sos.value = null
        }
        // With a phone, the phone runs the SOS. In demo mode the watch runs it itself.
        if (demoMode.value && low && _sos.value == null && !demoSosAcknowledged) {
            onSosStart(context, Sos.WAIT_SECONDS, reading.mgDl)
        }
    }

    fun onSosStart(context: Context, seconds: Int, mgDl: Int) {
        _sos.value = WatchSos.Prompt(SystemClock.elapsedRealtime() + seconds * 1000L, mgDl)
        WatchAlerts.sosPrompt(context, mgDl, seconds)
        WatchSpeaker.say(context) { s -> s.spokenSos(seconds) }
    }

    /** [result] is "ok", "sent" or "cancel". */
    fun onSosEnd(context: Context, result: String) {
        if (result == "sent") {
            _sos.value = WatchSos.FamilyAlerted
            WatchAlerts.familyAlerted(context)
        } else {
            _sos.value = null
            WatchAlerts.cancelGlucose(context)
        }
    }

    /** Demo mode only: the watch's own countdown ran out. */
    fun checkDemoSosTimeout(context: Context) {
        val prompt = _sos.value as? WatchSos.Prompt ?: return
        if (SystemClock.elapsedRealtime() >= prompt.deadlineElapsed) onSosEnd(context, "sent")
    }

    /** The patient tapped "I'm OK" on the watch. */
    suspend fun sosOk(context: Context) {
        if (_sos.value !is WatchSos.Prompt) return
        _sos.value = null
        WatchAlerts.cancelGlucose(context)
        if (demoMode.value) {
            demoSosAcknowledged = true
            return
        }
        sendToPhone(context, WearPaths.SOS_OK, ByteArray(0))
    }

    fun onMedReminder(context: Context, reminder: MedReminder) {
        _pendingMed.value = reminder
        WatchAlerts.medicine(context, reminder)
        WatchSpeaker.say(context) { s -> s.spokenMed(reminder.name, reminder.dose.replace("·", ",")) }
    }

    /** Called when the phone says a dose was already marked as taken there. */
    fun onTakenElsewhere(context: Context, id: Long) {
        if (_pendingMed.value?.id == id) _pendingMed.value = null
        WatchAlerts.cancelMedicine(context)
    }

    /** The patient tapped "Taken" on the watch: clear it and tell the phone. */
    suspend fun markTaken(context: Context, reminder: MedReminder) {
        if (_pendingMed.value?.id == reminder.id) _pendingMed.value = null
        WatchAlerts.cancelMedicine(context)
        if (reminder.id < 0) return // demo-mode reminder, no phone to tell
        sendToPhone(context, WearPaths.MED_TAKEN, reminder.id.toString().toByteArray())
    }

    private suspend fun sendToPhone(context: Context, path: String, payload: ByteArray) {
        val messageClient = Wearable.getMessageClient(context)
        val nodes = runCatching { Wearable.getNodeClient(context).connectedNodes.await() }
            .getOrDefault(emptyList())
        nodes.forEach { node ->
            runCatching { messageClient.sendMessage(node.id, path, payload).await() }
        }
    }
}
