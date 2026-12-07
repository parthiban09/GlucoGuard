package com.glucoguard.shared

data class Advice(
    val title: String,
    val message: String,
    /** True only when it is safe to suggest physical activity. */
    val exerciseAllowed: Boolean,
)

/**
 * Turns a glucose reading into what the patient should do right now.
 *
 * SAFETY RULE: never suggest exercise when sugar is low or dropping towards low,
 * because exercise lowers sugar further and can cause fainting.
 */
object HealthAdvisor {

    fun adviceFor(
        reading: GlucoseReading,
        strings: Strings = English,
        fasting: FastingMode = FastingMode.OFF,
    ): Advice {
        // While fasting, the fasting safety rules come first (break the fast, recheck).
        Fasting.override(reading, fasting, strings)?.let { return it }
        // While fasting, no snacks and no walks unless sugar has plenty of margin.
        if (fasting != FastingMode.OFF && reading.mgDl < Fasting.WALK_FROM) {
            return Advice(strings.fastRest.first, strings.fastRest.second, exerciseAllowed = false)
        }
        val falling = reading.trend == Trend.FALLING || reading.trend == Trend.FALLING_FAST
        val (text, exercise) = when (reading.status) {
            GlucoseStatus.URGENT_LOW -> strings.adviceUrgentLow to false
            GlucoseStatus.LOW -> strings.adviceLow to false
            GlucoseStatus.IN_RANGE -> when {
                reading.mgDl < 100 && falling -> strings.adviceDropping to false
                reading.mgDl < 100 -> strings.adviceSnackFirst to false
                else -> strings.adviceWalk to true
            }
            GlucoseStatus.HIGH -> strings.adviceHigh to true
            GlucoseStatus.VERY_HIGH -> strings.adviceVeryHigh to false
        }
        return Advice(text.first, text.second, exercise)
    }
}
