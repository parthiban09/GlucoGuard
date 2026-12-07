package com.glucoguard.shared

/** Direction the sugar level is moving, like the arrow on a real CGM. */
enum class Trend(val arrow: String) {
    RISING_FAST("⇈"),
    RISING("↑"),
    STEADY("→"),
    FALLING("↓"),
    FALLING_FAST("⇊");

    companion object {
        /** [ratePerMinute] is the change in mg/dL per minute. */
        fun fromRate(ratePerMinute: Double): Trend = when {
            ratePerMinute >= 2.0 -> RISING_FAST
            ratePerMinute >= 1.0 -> RISING
            ratePerMinute <= -2.0 -> FALLING_FAST
            ratePerMinute <= -1.0 -> FALLING
            else -> STEADY
        }
    }
}

/**
 * Glucose ranges (mg/dL) based on the commonly used international consensus
 * targets for CGM users: 70–180 is "in range".
 *
 * [colorArgb] is for light backgrounds (phone), [brightArgb] for dark ones (watch).
 */
enum class GlucoseStatus(
    val isAlert: Boolean,
    val colorArgb: Long,
    val brightArgb: Long,
) {
    URGENT_LOW(true, 0xFFB71C1C, 0xFFFF1744),
    LOW(true, 0xFFE53935, 0xFFFF5252),
    IN_RANGE(false, 0xFF2E7D32, 0xFF66BB6A),
    HIGH(false, 0xFFF57C00, 0xFFFFB74D),
    VERY_HIGH(true, 0xFFD84315, 0xFFFF7043);

    companion object {
        fun of(mgDl: Int): GlucoseStatus = when {
            mgDl < 55 -> URGENT_LOW
            mgDl < 70 -> LOW
            mgDl <= 180 -> IN_RANGE
            mgDl <= 250 -> HIGH
            else -> VERY_HIGH
        }
    }
}

data class GlucoseReading(
    val mgDl: Int,
    val trend: Trend,
    val timestampMillis: Long,
) {
    val status: GlucoseStatus get() = GlucoseStatus.of(mgDl)
}
