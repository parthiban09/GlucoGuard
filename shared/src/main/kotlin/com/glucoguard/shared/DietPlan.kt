package com.glucoguard.shared

import java.time.LocalTime

data class Meal(
    val name: String,
    val hour: Int,
    val minute: Int,
    val items: List<String>,
) {
    val timeLabel: String get() = formatTime(hour, minute)
}

/**
 * A general South-Indian diabetes-friendly day plan: low-GI grains (ragi, millets,
 * brown rice), plenty of vegetables and protein, small frequent meals.
 */
object DietPlan {

    private val times = listOf(6 to 30, 8 to 0, 11 to 0, 13 to 0, 16 to 30, 19 to 30)

    fun meals(strings: Strings = English, fasting: FastingMode = FastingMode.OFF): List<Meal> =
        if (fasting != FastingMode.OFF) {
            Fasting.meals(fasting, strings)
        } else {
            times.indices.map { i ->
                Meal(strings.mealNames[i], times[i].first, times[i].second, strings.mealItems[i])
            }
        }

    fun nextMeal(
        strings: Strings = English,
        now: LocalTime = LocalTime.now(),
        fasting: FastingMode = FastingMode.OFF,
    ): Meal {
        val all = meals(strings, fasting)
        return all.firstOrNull { !LocalTime.of(it.hour, it.minute).isBefore(now) } ?: all.first()
    }
}
