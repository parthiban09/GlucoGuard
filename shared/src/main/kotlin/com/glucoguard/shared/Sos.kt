package com.glucoguard.shared

import java.util.Locale

/**
 * Family SOS: when sugar goes low, the patient must confirm "I'm OK".
 * If nobody responds within [WAIT_SECONDS], the family gets an SMS.
 */
object Sos {

    /** 60 s keeps the demo short. A real product would use about 5 minutes. */
    const val WAIT_SECONDS = 60

    /** Sugar below 70 mg/dL starts the "Are you OK?" countdown. */
    fun isSosLevel(mgDl: Int): Boolean = mgDl < 70

    fun mapsUrl(latitude: Double, longitude: Double): String =
        "https://maps.google.com/?q=" + String.format(Locale.US, "%.5f,%.5f", latitude, longitude)

    fun buildMessage(
        patientName: String,
        reading: GlucoseReading,
        waitedSeconds: Int,
        latitude: Double?,
        longitude: Double?,
        strings: Strings = English,
    ): String {
        val name = patientName.trim().ifEmpty { null }
        val url = if (latitude != null && longitude != null) mapsUrl(latitude, longitude) else null
        return strings.sosSms(name, reading.mgDl, waitedSeconds, strings.locationLine(url))
    }

    fun buildTestMessage(patientName: String, strings: Strings = English): String =
        strings.testSms(patientName.trim().ifEmpty { null })
}
