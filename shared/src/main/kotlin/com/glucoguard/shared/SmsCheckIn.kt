package com.glucoguard.shared

import java.util.Locale

/**
 * Family SMS check-in: a saved family contact texts STATUS (or STÁDAS in Irish) to the
 * patient's phone and gets an automatic reply with the latest sugar level, today's
 * medicines and a map link. No app, account or internet is needed on the family's side.
 *
 * Security: only numbers saved in the Family tab get a reply, and each number gets at
 * most one reply every [MIN_SECONDS_BETWEEN_REPLIES], so nobody can use the patient's
 * phone to send a flood of texts.
 */
object SmsCheckIn {

    const val MIN_SECONDS_BETWEEN_REPLIES = 120

    /** Accepted keywords, after trimming, upper-casing and dropping punctuation. */
    private val KEYWORDS = setOf("STATUS", "STADAS", "STÁDAS")

    fun isStatusRequest(body: String): Boolean {
        val word = body.trim().uppercase(Locale.ROOT).trimEnd('.', '!', '?', ' ')
        return word in KEYWORDS
    }

    /**
     * True when two phone numbers are the same line, ignoring spaces, "+" and the
     * country or trunk prefix (+353 87 123 4567 matches 087 123 4567).
     */
    fun samePhone(a: String, b: String): Boolean {
        val da = a.filter(Char::isDigit)
        val db = b.filter(Char::isDigit)
        if (da.length < 6 || db.length < 6) return false
        val n = minOf(9, da.length, db.length)
        return da.takeLast(n) == db.takeLast(n)
    }

    fun buildReply(
        patientName: String,
        reading: GlucoseReading?,
        nowMillis: Long,
        medsTaken: Int,
        medsTotal: Int,
        latitude: Double?,
        longitude: Double?,
        strings: Strings = English,
    ): String {
        val name = patientName.trim().ifEmpty { null }
        val url = if (latitude != null && longitude != null) Sos.mapsUrl(latitude, longitude) else null
        val sugar = reading?.let {
            val minutes = ((nowMillis - it.timestampMillis) / 60_000L).coerceAtLeast(0L)
            strings.statusSugarLine(it.mgDl, strings.status(it.status), strings.trend(it.trend), minutes)
        } ?: strings.statusNoSugar
        return strings.statusSms(name, sugar, strings.medsProgress(medsTaken, medsTotal), strings.locationLine(url))
    }
}
