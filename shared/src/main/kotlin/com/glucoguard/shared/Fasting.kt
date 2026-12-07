package com.glucoguard.shared

import java.util.Locale

/** Religious and festival fasts that are common among GlucoGuard's patients. */
enum class FastingMode(val code: String) {
    OFF("off"),
    /** Hindu fast on the 11th day of each lunar fortnight: fruit, milk and non-grain foods. */
    EKADASHI("ekadashi"),
    /** Nine-day Hindu festival fast: sabudana, kuttu, samak rice, fruit and dairy. */
    NAVRATRI("navratri"),
    /** Muslim month of fasting from dawn to sunset: pre-dawn Sehri and sunset Iftar. */
    RAMADAN("ramadan");

    companion object {
        fun fromCode(code: String?): FastingMode = entries.firstOrNull { it.code == code } ?: OFF
    }
}

/**
 * Safety rules while fasting, following the IDF-DAR "Diabetes and Ramadan" practical
 * guidelines, which apply to any day-long fast:
 * - break the fast at once if sugar is below 70 mg/dL or above 300 mg/dL;
 * - recheck within an hour if it is 70–90 mg/dL;
 * - medicines that push sugar down on their own (sulfonylureas, insulin) are the main
 *   cause of lows while fasting, so the patient is told to ask the doctor about the dose.
 */
object Fasting {

    const val BREAK_BELOW = 70
    const val RECHECK_BELOW = 90
    const val BREAK_ABOVE = 300

    /** While fasting, a walk is suggested only when there is plenty of margin above a low. */
    const val WALK_FROM = 120

    /** Medicines that can cause low sugar while fasting (matched in the medicine name). */
    private val LOW_RISK_MEDICINES = listOf(
        "glimepiride", "gliclazide", "glibenclamide", "glyburide", "glipizide", "insulin",
    )

    fun causesLowsWhileFasting(medicineName: String): Boolean {
        val name = medicineName.lowercase(Locale.ROOT)
        return LOW_RISK_MEDICINES.any { it in name }
    }

    /** Fasting advice that must replace the normal advice, or null if the normal advice applies. */
    fun override(reading: GlucoseReading, mode: FastingMode, strings: Strings): Advice? {
        if (mode == FastingMode.OFF) return null
        val falling = reading.trend == Trend.FALLING || reading.trend == Trend.FALLING_FAST
        val text = when {
            reading.mgDl < BREAK_BELOW -> strings.fastBreakLow
            reading.mgDl > BREAK_ABOVE -> strings.fastBreakHigh
            reading.mgDl < RECHECK_BELOW -> strings.fastRecheck
            reading.mgDl < WALK_FROM && falling -> strings.fastRecheck
            else -> return null
        }
        return Advice(text.first, text.second, exerciseAllowed = false)
    }

    /** True when sugar is close enough to a low that a fasting patient should be warned early. */
    fun isEarlyWarning(mgDl: Int, mode: FastingMode): Boolean =
        mode != FastingMode.OFF && mgDl in BREAK_BELOW until RECHECK_BELOW

    private val times = mapOf(
        FastingMode.EKADASHI to listOf(7 to 0, 12 to 30, 16 to 30, 19 to 30),
        FastingMode.NAVRATRI to listOf(8 to 0, 12 to 30, 16 to 30, 19 to 30),
        // Sehri before dawn, Iftar at sunset, then a light dinner. Real times follow the local sun.
        FastingMode.RAMADAN to listOf(4 to 30, 18 to 30, 21 to 0),
    )

    fun meals(mode: FastingMode, strings: Strings): List<Meal> {
        val slots = times[mode] ?: return emptyList()
        val names = strings.fastMealNames(mode)
        val items = strings.fastMealItems(mode)
        return slots.indices.map { i -> Meal(names[i], slots[i].first, slots[i].second, items[i]) }
    }
}
