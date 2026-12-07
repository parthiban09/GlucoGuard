package com.glucoguard.mobile

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Handles the "Taken" button on a medicine reminder notification. */
class TakenReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_MED_ID = "med_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_MED_ID, -1)
        if (id < 0) return
        (context.applicationContext as GlucoGuardApp).repository.markTaken(id)
    }
}
