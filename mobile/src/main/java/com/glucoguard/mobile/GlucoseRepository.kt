package com.glucoguard.mobile

import android.content.Context
import com.glucoguard.shared.DoseStep
import com.glucoguard.shared.Fasting
import com.glucoguard.shared.FastingMode
import com.glucoguard.shared.GeoFix
import com.glucoguard.shared.GlucoseReading
import com.glucoguard.shared.GlucoseSimulator
import com.glucoguard.shared.GlucoseStatus
import com.glucoguard.shared.HealthAdvisor
import com.glucoguard.shared.Language
import com.glucoguard.shared.Medication
import com.glucoguard.shared.MissedDoseTracker
import com.glucoguard.shared.Scenario
import com.glucoguard.shared.SecurityCheck
import com.glucoguard.shared.SmsCheckIn
import com.glucoguard.shared.Strings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime

/**
 * The phone is the "brain": it reads the sensor, decides on alerts, keeps the
 * medicine schedule, answers family check-ins and pushes everything to the watch.
 */
class GlucoseRepository(
    context: Context,
    private val scope: CoroutineScope,
) {
    companion object {
        /** 48 readings x 5 min = the last 4 hours. */
        const val MAX_POINTS = 48

        /** Demo speed: one 5-minute sensor reading every 5 real seconds. */
        private const val TICK_MS = 5_000L

        /** How long after the scheduled time a reminder may still fire. */
        private const val REMINDER_WINDOW_MIN = 30L
    }

    private val simulator = GlucoseSimulator()
    private val wear = WearSync(context)
    private val sms = SmsSender(context)
    private val speaker = Speaker(context)

    val contacts = ContactsStore(context)
    val language: StateFlow<Language> get() = contacts.language
    val strings: Strings get() = contacts.language.value.strings

    /** Spoken alerts on or off. */
    val voice: StateFlow<Boolean> get() = contacts.voice

    /** Fasting / festival mode: changes the diet plan, the advice and the low-sugar warnings. */
    val fasting: StateFlow<FastingMode> get() = contacts.fasting

    private val notifier = Notifier(context) { strings }

    /** Latest location from the patient's watch (memory only, never saved to disk). */
    private val _watchLocation = MutableStateFlow<GeoFix?>(null)
    val watchLocation: StateFlow<GeoFix?> = _watchLocation.asStateFlow()

    val sos = SosManager(
        context, scope, contacts, wear, notifier, sms,
        watchLocation = { _watchLocation.value },
        onPrompt = { speak { s -> s.spokenSos(com.glucoguard.shared.Sos.WAIT_SECONDS) } },
    )

    private val integrity = DeviceIntegrity(context, contacts.store)
    private val _security = MutableStateFlow<List<SecurityCheck>>(emptyList())
    /** Results of the Security Centre checks (empty until the first run finishes). */
    val security: StateFlow<List<SecurityCheck>> = _security.asStateFlow()

    /** Re-runs the device and app integrity checks in the background. */
    fun refreshSecurity() {
        scope.launch { _security.value = withContext(Dispatchers.IO) { integrity.runAll() } }
    }

    private val _readings = MutableStateFlow<List<GlucoseReading>>(emptyList())
    val readings: StateFlow<List<GlucoseReading>> = _readings.asStateFlow()

    private val _scenario = MutableStateFlow(Scenario.NORMAL)
    val scenario: StateFlow<Scenario> = _scenario.asStateFlow()

    private val _medications = MutableStateFlow(
        listOf(
            Medication(1, "Metformin", "500 mg · after breakfast", 8, 30),
            Medication(2, "Metformin", "500 mg · after dinner", 20, 30),
        )
    )
    val medications: StateFlow<List<Medication>> = _medications.asStateFlow()

    private var nextId = 100L
    private var lastAlertKey: String? = null
    private var reminderDate: LocalDate = LocalDate.now()
    private val remindedToday = mutableSetOf<Long>()
    private val missedDoses = MissedDoseTracker()

    /** Last STATUS reply per family number, to stop anyone using the phone to flood texts. */
    private val lastCheckInReply = mutableMapOf<String, Long>()

    fun start() {
        wear.listen(
            onTaken = { id -> markTaken(id, fromWatch = true) },
            onSosOk = { sos.acknowledge("watch") },
            onWatchLocation = { fix -> _watchLocation.value = fix },
        )
        syncSettings()
        scope.launch {
            while (isActive) {
                val reading = simulator.next()
                _readings.update { (it + reading).takeLast(MAX_POINTS) }
                maybeAlert(reading)
                sos.onReading(reading)
                checkMedicationReminders()
                checkMissedDoses()
                wear.sendReading(reading)
                delay(TICK_MS)
            }
        }
    }

    fun setLanguage(language: Language) {
        contacts.setLanguage(language)
        syncSettings()
    }

    fun setVoice(on: Boolean) {
        contacts.setVoice(on)
        syncSettings()
    }

    fun setFasting(mode: FastingMode) {
        contacts.setFasting(mode)
        lastAlertKey = null
        syncSettings()
    }

    private fun syncSettings() {
        scope.launch { wear.sendSettings(contacts.language.value, contacts.voice.value, contacts.fasting.value) }
    }

    fun setScenario(scenario: Scenario) {
        simulator.setScenario(scenario)
        _scenario.value = scenario
    }

    fun addMedication(name: String, dose: String, hour: Int, minute: Int) {
        _medications.update { it + Medication(nextId++, name, dose, hour, minute) }
    }

    fun markTaken(id: Long, fromWatch: Boolean = false) {
        missedDoses.onTaken(id)
        _medications.update { list ->
            list.map { if (it.id == id) it.copy(takenToday = true, missed = DoseStep.NONE) else it }
        }
        notifier.cancelMedReminder(id)
        if (!fromWatch) scope.launch { wear.sendTaken(id) }
    }

    fun remindNow(med: Medication) {
        notifier.medReminder(med)
        scope.launch { wear.sendMedReminder(med.toReminder()) }
        missedDoses.onReminded(med.id, System.currentTimeMillis())
        updateMissed(med.id, missedDoses.stepOf(med.id))
        speak { s -> s.spokenMed(med.name, med.dose.replace("·", ",")) }
    }

    /** Advice for the latest reading, including the fasting rules when a fast is on. */
    fun adviceFor(reading: GlucoseReading) = HealthAdvisor.adviceFor(reading, strings, fasting.value)

    // ---- Family SMS check-in ----

    /** A text arrived. Reply only to STATUS from a saved family number, at most once every 2 minutes. */
    fun onIncomingSms(sender: String, body: String) {
        if (!SmsCheckIn.isStatusRequest(body)) return
        val contact = contacts.contacts.value.firstOrNull { SmsCheckIn.samePhone(it.phone, sender) }
        if (contact == null) {
            sos.log("STATUS request from an unknown number was ignored")
            return
        }
        val now = System.currentTimeMillis()
        val last = lastCheckInReply[contact.phone]
        if (last != null && now - last < SmsCheckIn.MIN_SECONDS_BETWEEN_REPLIES * 1000L) {
            sos.log("STATUS from ${contact.name} ignored: already answered in the last 2 minutes")
            return
        }
        val meds = _medications.value
        val location = sos.bestLocation()
        val reply = SmsCheckIn.buildReply(
            patientName = contacts.patientName.value,
            reading = _readings.value.lastOrNull(),
            nowMillis = now,
            medsTaken = meds.count { it.takenToday },
            medsTotal = meds.size,
            latitude = location?.latitude,
            longitude = location?.longitude,
            strings = strings,
        )
        if (sms.send(contact.phone, reply)) {
            lastCheckInReply[contact.phone] = now
            sos.log("STATUS reply sent to ${contact.name}")
        } else {
            sos.log("STATUS from ${contact.name}: reply failed (allow SMS)")
        }
    }

    // ---- Alerts ----

    private fun maybeAlert(reading: GlucoseReading) {
        val fastingMode = fasting.value
        val key = when {
            reading.status.isAlert -> reading.status.name
            Fasting.isEarlyWarning(reading.mgDl, fastingMode) -> "FASTING_EARLY"
            else -> null
        }
        if (key != null && key != lastAlertKey) {
            val advice = adviceFor(reading)
            notifier.glucoseAlert(reading, advice)
            // Below 70 the SOS prompt speaks instead, so the patient hears one clear message.
            if (reading.status != GlucoseStatus.LOW && reading.status != GlucoseStatus.URGENT_LOW) {
                speak { s -> s.spokenGlucose(reading.mgDl, s.status(reading.status), HealthAdvisor.adviceFor(reading, s, fastingMode).title) }
            }
        }
        lastAlertKey = key
    }

    /**
     * Speaks an alert when spoken alerts are on. If a watch is connected, the watch on the
     * patient's wrist speaks instead, so the same words are not heard twice.
     */
    private fun speak(text: (Strings) -> String) {
        if (!voice.value) return
        scope.launch { if (!wear.hasWatch()) speaker.say(language.value, text) }
    }

    // ---- Medicines ----

    private fun checkMedicationReminders() {
        val today = LocalDate.now()
        if (today != reminderDate) {
            reminderDate = today
            remindedToday.clear()
            missedDoses.clear()
            _medications.update { list -> list.map { it.copy(takenToday = false, missed = DoseStep.NONE) } }
        }
        val now = LocalTime.now()
        _medications.value
            .filter { !it.takenToday && it.id !in remindedToday }
            .forEach { med ->
                val due = LocalTime.of(med.hour, med.minute)
                if (!now.isBefore(due) && now.isBefore(due.plusMinutes(REMINDER_WINDOW_MIN))) {
                    remindedToday += med.id
                    remindNow(med)
                }
            }
    }

    /** Second reminder, then an SMS to the family if a dose is still not marked taken. */
    private fun checkMissedDoses() {
        missedDoses.advance(System.currentTimeMillis()).forEach { (id, step) ->
            val med = _medications.value.firstOrNull { it.id == id } ?: return@forEach
            if (med.takenToday) return@forEach
            updateMissed(id, step)
            when (step) {
                DoseStep.NUDGED -> {
                    notifier.medReminder(med, title = strings.missedNudge(med.name))
                    scope.launch { wear.sendMedReminder(med.toReminder()) }
                    speak { s -> s.spokenMissed(med.name) }
                    sos.log("${med.name} not taken yet: reminded again")
                }
                DoseStep.FAMILY_ALERTED -> alertFamilyMissed(med)
                else -> Unit
            }
        }
    }

    private fun alertFamilyMissed(med: Medication) {
        val list = contacts.contacts.value
        if (list.isEmpty() || !sms.allowed) {
            sos.log("${med.name} still not taken, but no family contact or SMS permission")
            return
        }
        val text = strings.missedDoseSms(
            contacts.patientName.value.trim().ifEmpty { null }, med.name, med.dose.replace(" · ", ", "), med.timeLabel,
        )
        val sentTo = list.filter { sms.send(it.phone, text) }.map { it.name }
        sos.log("${med.name} still not taken: family told by SMS (${sentTo.joinToString().ifEmpty { "failed" }})")
    }

    private fun updateMissed(id: Long, step: DoseStep) {
        _medications.update { list -> list.map { if (it.id == id) it.copy(missed = step) else it } }
    }
}
