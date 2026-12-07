package com.glucoguard.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class HealthAdvisorTest {

    private fun reading(mgDl: Int, trend: Trend = Trend.STEADY) = GlucoseReading(mgDl, trend, 0L)

    @Test fun statusThresholds() {
        assertEquals(GlucoseStatus.URGENT_LOW, GlucoseStatus.of(54))
        assertEquals(GlucoseStatus.LOW, GlucoseStatus.of(55))
        assertEquals(GlucoseStatus.LOW, GlucoseStatus.of(69))
        assertEquals(GlucoseStatus.IN_RANGE, GlucoseStatus.of(70))
        assertEquals(GlucoseStatus.IN_RANGE, GlucoseStatus.of(180))
        assertEquals(GlucoseStatus.HIGH, GlucoseStatus.of(181))
        assertEquals(GlucoseStatus.VERY_HIGH, GlucoseStatus.of(251))
    }

    @Test fun neverSuggestsExerciseWhenLowOrDropping() {
        for (mg in 40..99) {
            for (trend in Trend.entries) {
                assertFalse("exercise suggested at $mg $trend", HealthAdvisor.adviceFor(reading(mg, trend)).exerciseAllowed)
            }
        }
        assertFalse(HealthAdvisor.adviceFor(reading(300)).exerciseAllowed)
    }

    @Test fun suggestsWalkWhenSafe() {
        assertTrue(HealthAdvisor.adviceFor(reading(140)).exerciseAllowed)
        assertTrue(HealthAdvisor.adviceFor(reading(220)).exerciseAllowed)
    }

    @Test fun simulatorReachesLowInGoingLowScenario() {
        val sim = GlucoseSimulator(start = 120, random = kotlin.random.Random(1))
        sim.setScenario(Scenario.GOING_LOW)
        val last = (1..20).map { sim.next() }.last()
        assertTrue(last.status.isAlert)
    }

    @Test fun medReminderRoundTrip() {
        val r = MedReminder(7, "Metformin", "500 mg | after food")
        assertEquals(r, MedReminder.decode(r.encode()))
    }

    @Test fun sosMessageHasSugarAndMapLink() {
        val msg = Sos.buildMessage("Lakshmi", reading(58), 60, 13.0827, 80.2707)
        assertTrue(msg.contains("Lakshmi's sugar is LOW (58 mg/dL)"))
        assertTrue(msg.contains("https://maps.google.com/?q=13.08270,80.27070"))
        assertTrue(msg.contains("112"))
    }

    @Test fun sosMessageWithoutNameOrLocation() {
        val msg = Sos.buildMessage("  ", reading(50), 60, null, null)
        assertTrue(msg.contains("The patient's sugar"))
        assertTrue(msg.contains("Location: not available"))
    }

    @Test fun sosLevel() {
        assertTrue(Sos.isSosLevel(69))
        assertFalse(Sos.isSosLevel(70))
    }

    @Test fun nextMeal() {
        assertEquals("Lunch", DietPlan.nextMeal(English, LocalTime.of(12, 0)).name)
        assertEquals("Early morning", DietPlan.nextMeal(English, LocalTime.of(22, 0)).name)
        assertEquals("Lón", DietPlan.nextMeal(Irish, LocalTime.of(12, 0)).name)
    }

    @Test fun irishSosMessage() {
        val msg = Sos.buildMessage("Lakshmi", reading(58), 60, null, null, Irish)
        assertTrue(msg.contains("Tá siúcra Lakshmi ÍSEAL (58 mg/dL)"))
        assertTrue(msg.contains("Suíomh: níl sé ar fáil"))
    }

    @Test fun irishAdviceKeepsSafetyRule() {
        val advice = HealthAdvisor.adviceFor(reading(60), Irish)
        assertEquals("Siúcra íseal – ith anois", advice.title)
        assertFalse(advice.exerciseAllowed)
    }

    @Test fun everyLanguageHasFullDietPlan() {
        for (lang in Language.entries) {
            assertEquals(6, lang.strings.mealNames.size)
            assertEquals(6, lang.strings.mealItems.size)
            assertEquals(6, DietPlan.meals(lang.strings).size)
        }
    }

    @Test fun rejectsForgedLocations() {
        assertTrue(GeoFix(53.34, -6.26, 10f, 1L).isValid())
        assertFalse(GeoFix(91.0, 0.0, 10f, 1L).isValid())
        assertFalse(GeoFix(0.0, 200.0, 10f, 1L).isValid())
        assertFalse(GeoFix(Double.NaN, 0.0, 10f, 1L).isValid())
    }
}
