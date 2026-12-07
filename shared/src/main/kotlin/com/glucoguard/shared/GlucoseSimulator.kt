package com.glucoguard.shared

import kotlin.math.roundToInt
import kotlin.random.Random

/** Situations the demo can simulate, so every alert can be shown on the emulator. */
enum class Scenario(private val target: Double) {
    NORMAL(115.0),
    AFTER_MEAL(205.0),
    GOING_LOW(52.0),
    GOING_HIGH(290.0);

    internal fun targetMgDl() = target
}

/**
 * Stands in for a real CGM sensor (FreeStyle Libre / Dexcom) until one is connected.
 * Each call to [next] is one sensor reading, 5 simulated minutes apart.
 */
class GlucoseSimulator(
    start: Int = 115,
    private val random: Random = Random.Default,
) {
    private var value = start.toDouble()
    var scenario: Scenario = Scenario.NORMAL
        private set

    fun setScenario(scenario: Scenario) {
        this.scenario = scenario
    }

    fun next(
        minutes: Int = 5,
        nowMillis: Long = System.currentTimeMillis(),
    ): GlucoseReading {
        val before = value
        val wobble = if (scenario == Scenario.NORMAL) random.nextDouble(-12.0, 12.0) else 0.0
        val target = scenario.targetMgDl() + wobble
        value = (value + (target - value) * 0.25 + random.nextDouble(-2.5, 2.5))
            .coerceIn(40.0, 400.0)
        val rate = (value - before) / minutes
        return GlucoseReading(value.roundToInt(), Trend.fromRate(rate), nowMillis)
    }
}
