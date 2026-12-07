package com.glucoguard.shared

/** How far a reminded dose has gone without being marked as taken. */
enum class DoseStep {
    /** Not reminded yet, or taken. */
    NONE,
    /** Reminder shown; waiting for "Taken". */
    REMINDED,
    /** Still not taken: the patient was reminded a second time. */
    NUDGED,
    /** Still not taken: the family was told by SMS. */
    FAMILY_ALERTED,
}

/**
 * Missed-medicine alert: reminder → second reminder after [NUDGE_AFTER_SECONDS] →
 * SMS to the family after [FAMILY_AFTER_SECONDS] if the dose is still not marked taken.
 *
 * Demo timings are short so the whole flow can be shown in two minutes.
 * A real product would use about 30 minutes and 60 minutes.
 */
class MissedDoseTracker {

    companion object {
        const val NUDGE_AFTER_SECONDS = 60
        const val FAMILY_AFTER_SECONDS = 120
    }

    private class Pending(val remindedAt: Long, var step: DoseStep)

    private val pending = mutableMapOf<Long, Pending>()

    /** A reminder was shown. A second tap on "Remind" does not restart the clock. */
    fun onReminded(id: Long, nowMillis: Long) {
        if (id !in pending) pending[id] = Pending(nowMillis, DoseStep.REMINDED)
    }

    fun onTaken(id: Long) {
        pending.remove(id)
    }

    /** New day: every dose starts again. */
    fun clear() = pending.clear()

    fun stepOf(id: Long): DoseStep = pending[id]?.step ?: DoseStep.NONE

    /**
     * Moves every pending dose forward and returns the ones that changed step now,
     * each exactly once: first to [DoseStep.NUDGED], then to [DoseStep.FAMILY_ALERTED].
     */
    fun advance(nowMillis: Long): List<Pair<Long, DoseStep>> {
        val changed = mutableListOf<Pair<Long, DoseStep>>()
        pending.forEach { (id, p) ->
            val seconds = (nowMillis - p.remindedAt) / 1000
            val next = when {
                seconds >= FAMILY_AFTER_SECONDS -> DoseStep.FAMILY_ALERTED
                seconds >= NUDGE_AFTER_SECONDS -> DoseStep.NUDGED
                else -> DoseStep.REMINDED
            }
            if (next.ordinal > p.step.ordinal) {
                p.step = next
                changed += id to next
            }
        }
        return changed
    }
}
