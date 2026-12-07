package com.glucoguard.shared

/** One location reading from the watch or phone. Never written to disk. */
data class GeoFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val timeMillis: Long,
) {
    /** Rejects impossible values, so a corrupted or forged message can't put junk on the map. */
    fun isValid(): Boolean =
        latitude in -90.0..90.0 && longitude in -180.0..180.0 &&
            !latitude.isNaN() && !longitude.isNaN() && accuracyMeters >= 0f && timeMillis > 0

    fun ageMillis(now: Long = System.currentTimeMillis()) = now - timeMillis

    companion object {
        /** A watch location older than this is not used in the SOS message. */
        const val FRESH_FOR_MILLIS = 10 * 60 * 1000L
    }
}
