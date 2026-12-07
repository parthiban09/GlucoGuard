package com.glucoguard.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

/** Tests for the four features added to make GlucoGuard unique. */
class NewFeaturesTest {

    private fun reading(mgDl: Int, trend: Trend = Trend.STEADY, time: Long = 0L) = GlucoseReading(mgDl, trend, time)

    // ---- Family SMS check-in ----

    @Test fun recognisesStatusKeywordInEnglishAndIrish() {
        assertTrue(SmsCheckIn.isStatusRequest("STATUS"))
        assertTrue(SmsCheckIn.isStatusRequest("  status? "))
        assertTrue(SmsCheckIn.isStatusRequest("Stádas"))
        assertTrue(SmsCheckIn.isStatusRequest("stadas!"))
        assertFalse(SmsCheckIn.isStatusRequest("what is the status"))
        assertFalse(SmsCheckIn.isStatusRequest("GlucoGuard status for Lakshmi"))
    }

    @Test fun matchesPhoneNumbersAcrossFormats() {
        assertTrue(SmsCheckIn.samePhone("+353 87 123 4567", "0871234567"))
        assertTrue(SmsCheckIn.samePhone("+91 98450 12345", "9845012345"))
        assertFalse(SmsCheckIn.samePhone("0871234567", "0871234568"))
        assertFalse(SmsCheckIn.samePhone("12345", "12345")) // too short to trust
    }

    @Test fun statusReplyHasSugarMedicinesAndLocation() {
        val now = 10 * 60_000L
        val reply = SmsCheckIn.buildReply("Lakshmi", reading(112, time = now - 5 * 60_000L), now, 1, 2, 53.344, -6.257)
        assertTrue(reply.contains("Lakshmi"))
        assertTrue(reply.contains("112 mg/dL"))
        assertTrue(reply.contains("5 min ago"))
        assertTrue(reply.contains("1 of 2 taken today"))
        assertTrue(reply.contains("https://maps.google.com/?q=53.34400,-6.25700"))
        val irish = SmsCheckIn.buildReply("", null, now, 0, 2, null, null, Irish)
        assertTrue(irish.contains("Stádas GlucoGuard"))
        assertTrue(irish.contains("níl aon léamh"))
    }

    // ---- Missed-medicine alert ----

    @Test fun missedDoseNudgesThenAlertsFamilyOnce() {
        val t = MissedDoseTracker()
        t.onReminded(1, 0)
        assertTrue(t.advance(30_000).isEmpty())
        assertEquals(listOf(1L to DoseStep.NUDGED), t.advance(MissedDoseTracker.NUDGE_AFTER_SECONDS * 1000L))
        assertEquals(listOf(1L to DoseStep.FAMILY_ALERTED), t.advance(MissedDoseTracker.FAMILY_AFTER_SECONDS * 1000L))
        assertTrue("family is told only once", t.advance(999_000).isEmpty())
    }

    @Test fun takenDoseNeverAlertsFamily() {
        val t = MissedDoseTracker()
        t.onReminded(1, 0)
        t.onReminded(1, 50_000) // pressing Remind again does not restart the clock
        t.onTaken(1)
        assertTrue(t.advance(999_000).isEmpty())
        assertEquals(DoseStep.NONE, t.stepOf(1))
    }

    // ---- Fasting / festival mode ----

    @Test fun fastingBreaksFastBelow70AndAbove300() {
        for (mode in FastingMode.entries.filter { it != FastingMode.OFF }) {
            assertEquals(English.fastBreakLow.first, HealthAdvisor.adviceFor(reading(65), English, mode).title)
            assertEquals(English.fastBreakHigh.first, HealthAdvisor.adviceFor(reading(320), English, mode).title)
            assertEquals(English.fastRecheck.first, HealthAdvisor.adviceFor(reading(85), English, mode).title)
        }
    }

    @Test fun fastingNeverSuggestsWalkBelow120() {
        for (mg in 40..119) for (trend in Trend.entries) {
            assertFalse(HealthAdvisor.adviceFor(reading(mg, trend), English, FastingMode.RAMADAN).exerciseAllowed)
        }
        assertTrue(HealthAdvisor.adviceFor(reading(140), English, FastingMode.RAMADAN).exerciseAllowed)
    }

    @Test fun fastingFlagsMedicinesThatCauseLows() {
        assertTrue(Fasting.causesLowsWhileFasting("Glimepiride 2 mg"))
        assertTrue(Fasting.causesLowsWhileFasting("Insulin glargine"))
        assertFalse(Fasting.causesLowsWhileFasting("Metformin"))
    }

    @Test fun fastingMealPlansExistInBothLanguages() {
        for (mode in FastingMode.entries.filter { it != FastingMode.OFF }) {
            for (strings in listOf(English, Irish)) {
                val meals = DietPlan.meals(strings, mode)
                assertTrue(meals.isNotEmpty())
                assertTrue(meals.all { it.items.isNotEmpty() })
            }
        }
        assertEquals("Iftar (sunset)", DietPlan.nextMeal(English, LocalTime.of(17, 0), FastingMode.RAMADAN).name)
        assertEquals(6, DietPlan.meals(English).size) // normal plan unchanged
    }

    @Test fun earlyWarningOnlyWhileFasting() {
        assertTrue(Fasting.isEarlyWarning(80, FastingMode.EKADASHI))
        assertFalse(Fasting.isEarlyWarning(80, FastingMode.OFF))
        assertFalse(Fasting.isEarlyWarning(95, FastingMode.EKADASHI))
    }
}
