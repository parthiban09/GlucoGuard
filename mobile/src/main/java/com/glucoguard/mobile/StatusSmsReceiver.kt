package com.glucoguard.mobile

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

/**
 * Receives incoming texts so a family member can text STATUS and get an automatic reply.
 * Only the system can send this broadcast (the manifest requires BROADCAST_SMS), and the
 * repository replies only to numbers saved in the Family tab.
 */
class StatusSmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val sender = parts.firstOrNull()?.originatingAddress ?: return
        val body = parts.joinToString("") { it.messageBody.orEmpty() }
        (context.applicationContext as GlucoGuardApp).repository.onIncomingSms(sender, body)
    }
}
