package com.glucoguard.shared

data class Medication(
    val id: Long,
    val name: String,
    val dose: String,
    val hour: Int,
    val minute: Int,
    val takenToday: Boolean = false,
    /** How far today's dose has gone without being marked taken (missed-medicine alert). */
    val missed: DoseStep = DoseStep.NONE,
) {
    val timeLabel: String get() = formatTime(hour, minute)
    fun toReminder() = MedReminder(id, name, dose)
}

/** What the phone sends to the watch when a dose is due. */
data class MedReminder(val id: Long, val name: String, val dose: String) {
    fun encode(): ByteArray = "$id|$name|$dose".toByteArray(Charsets.UTF_8)

    companion object {
        fun decode(bytes: ByteArray): MedReminder? {
            val parts = String(bytes, Charsets.UTF_8).split("|", limit = 3)
            if (parts.size != 3) return null
            val id = parts[0].toLongOrNull() ?: return null
            return MedReminder(id, parts[1], parts[2])
        }
    }
}

fun formatTime(hour: Int, minute: Int): String {
    val h12 = if (hour % 12 == 0) 12 else hour % 12
    val amPm = if (hour < 12) "AM" else "PM"
    return "$h12:${minute.toString().padStart(2, '0')} $amPm"
}

/** Paths used to talk between phone and watch over the Wearable Data Layer. */
object WearPaths {
    const val PREFIX = "/glucoguard"
    const val GLUCOSE = "$PREFIX/glucose"
    const val MED_REMINDER = "$PREFIX/med_reminder"
    const val MED_TAKEN = "$PREFIX/med_taken"

    /** Phone → watch: "Are you OK?" countdown started. Payload "seconds|mgdl". */
    const val SOS_START = "$PREFIX/sos_start"
    /** Phone → watch: countdown over. Payload "ok", "sent" or "cancel". */
    const val SOS_END = "$PREFIX/sos_end"
    /** Watch → phone: patient tapped "I'm OK". */
    const val SOS_OK = "$PREFIX/sos_ok"

    /** Phone → watch: app settings (language). */
    const val SETTINGS = "$PREFIX/settings"
    /** Watch → phone: where the watch (the patient) is. */
    const val WATCH_LOCATION = "$PREFIX/watch_location"

    const val KEY_LANGUAGE = "lang"
    const val KEY_VOICE = "voice"
    const val KEY_FASTING = "fasting"
    const val KEY_LAT = "lat"
    const val KEY_LNG = "lng"
    const val KEY_ACCURACY = "acc"

    /** Readings outside this range can't come from a real sensor; drop them. */
    val VALID_MGDL = 20..600

    const val KEY_MGDL = "mgdl"
    const val KEY_TREND = "trend"
    const val KEY_TIME = "time"
}
