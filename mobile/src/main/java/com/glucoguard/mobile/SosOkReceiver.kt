package com.glucoguard.mobile

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Handles the "I'm OK" button on the phone's SOS notification. */
class SosOkReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        (context.applicationContext as GlucoGuardApp).repository.sos.acknowledge("phone notification")
    }
}
