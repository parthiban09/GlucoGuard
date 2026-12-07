package com.glucoguard.wear

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.glucoguard.shared.MedReminder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Handles the "Taken" button on the watch's medicine notification. */
class TakenReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_ID = "id"
        const val EXTRA_NAME = "name"
        const val EXTRA_DOSE = "dose"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val reminder = MedReminder(
            id = intent.getLongExtra(EXTRA_ID, -1),
            name = intent.getStringExtra(EXTRA_NAME).orEmpty(),
            dose = intent.getStringExtra(EXTRA_DOSE).orEmpty(),
        )
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                WatchState.markTaken(context.applicationContext, reminder)
            } finally {
                pending.finish()
            }
        }
    }
}
