package com.glucoguard.mobile

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.ContextCompat
import java.text.Normalizer

/** Sends texts for the family SOS, the STATUS check-in and missed-medicine alerts. */
class SmsSender(private val context: Context) {

    val allowed: Boolean
        get() = ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Sends [text] as written. Some phones refuse texts that need Unicode (for example Irish
     * letters such as á or í) unless the app may read phone state. An SOS must always arrive,
     * so in that case the same message is sent again with the accents removed (á → a).
     */
    fun send(phone: String, text: String): Boolean {
        if (!allowed) return false
        if (trySend(phone, text)) return true
        val plain = gsmSafe(text)
        return plain != text && trySend(phone, plain)
    }

    private fun trySend(phone: String, text: String): Boolean = runCatching {
        val sms: SmsManager = if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }
        sms.sendMultipartTextMessage(phone, null, sms.divideMessage(text), null, null)
        true
    }.getOrElse {
        // Never log the phone number or message: logs can be read by other tools on the device.
        // The exception's own reason is safe to log: Android never puts the number or text in it.
        Log.w("GlucoGuardSMS", "SMS refused: ${it.javaClass.simpleName}: ${it.message?.take(160)}")
        false
    }

    companion object {
        /** Removes accents and replaces the few symbols that force Unicode SMS encoding. */
        fun gsmSafe(text: String): String =
            Normalizer.normalize(text, Normalizer.Form.NFD)
                .replace(Regex("\\p{Mn}+"), "")
                .replace("·", ",")
                .replace("–", "-")
                .replace("’", "'")
    }
}
