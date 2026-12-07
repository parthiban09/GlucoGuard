package com.glucoguard.mobile

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.glucoguard.shared.Advice
import com.glucoguard.shared.GlucoseReading
import com.glucoguard.shared.Medication
import com.glucoguard.shared.Sos
import com.glucoguard.shared.Strings

class Notifier(private val context: Context, private val strings: () -> Strings) {

    companion object {
        private const val CHANNEL_GLUCOSE = "glucose_alerts"
        private const val CHANNEL_MEDS = "med_reminders"
        private const val GLUCOSE_NOTIFICATION_ID = 1
        private const val MED_NOTIFICATION_BASE = 1000

        fun medNotificationId(medId: Long) = MED_NOTIFICATION_BASE + medId.toInt()
    }

    private val manager = NotificationManagerCompat.from(context)

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_GLUCOSE, "Sugar alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Low and high sugar warnings"
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 600, 300, 600, 300, 600)
                }
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_MEDS, "Medicine reminders", NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }

    fun glucoseAlert(reading: GlucoseReading, advice: Advice) {
        notify(
            GLUCOSE_NOTIFICATION_ID,
            NotificationCompat.Builder(context, CHANNEL_GLUCOSE)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("${strings().status(reading.status)}: ${reading.mgDl} mg/dL ${reading.trend.arrow}")
                .setContentText(advice.title)
                .setStyle(NotificationCompat.BigTextStyle().bigText(advice.message))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setContentIntent(openAppIntent())
                // The watch app shows its own alert, so don't mirror this one to the watch.
                .setLocalOnly(true)
                .setAutoCancel(true)
        )
    }

    /** [title] replaces "Time for …", e.g. for the second reminder of a missed dose. */
    fun medReminder(med: Medication, title: String? = null) {
        val takenIntent = PendingIntent.getBroadcast(
            context,
            med.id.toInt(),
            Intent(context, TakenReceiver::class.java).putExtra(TakenReceiver.EXTRA_MED_ID, med.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        notify(
            medNotificationId(med.id),
            NotificationCompat.Builder(context, CHANNEL_MEDS)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title ?: strings().timeFor(med.name))
                .setContentText("${med.dose} · ${med.timeLabel}")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setContentIntent(openAppIntent())
                .addAction(0, strings().taken, takenIntent)
                .setLocalOnly(true)
        )
    }

    fun sosPrompt(reading: GlucoseReading) {
        val ok = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, SosOkReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        notify(
            GLUCOSE_NOTIFICATION_ID,
            NotificationCompat.Builder(context, CHANNEL_GLUCOSE)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(strings().sosNotificationTitle(reading.mgDl))
                .setContentText(strings().sosNotificationText(Sos.WAIT_SECONDS))
                .setStyle(NotificationCompat.BigTextStyle().bigText(strings().sosNotificationText(Sos.WAIT_SECONDS)))
                // On the lock screen, show only "Are you OK?" + the button, never the sugar value.
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(
                    NotificationCompat.Builder(context, CHANNEL_GLUCOSE)
                        .setSmallIcon(android.R.drawable.ic_dialog_alert)
                        .setContentTitle("GlucoGuard: ${strings().areYouOk}")
                        .addAction(0, strings().imOk, ok)
                        .build()
                )
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setContentIntent(openAppIntent())
                .addAction(0, strings().imOk, ok)
                .setOngoing(true)
                .setLocalOnly(true)
        )
    }

    fun sosSent(sentTo: List<String>) {
        notify(
            GLUCOSE_NOTIFICATION_ID,
            NotificationCompat.Builder(context, CHANNEL_GLUCOSE)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(if (sentTo.isEmpty()) strings().sosNotSent else strings().familyAlerted)
                .setContentText(
                    if (sentTo.isEmpty()) strings().sosNotSentHelp else strings().smsSentTo(sentTo.joinToString(), false)
                )
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setContentIntent(openAppIntent())
                .setLocalOnly(true)
                .setAutoCancel(true)
        )
    }

    fun cancelSos() = manager.cancel(GLUCOSE_NOTIFICATION_ID)

    fun cancelMedReminder(medId: Long) = manager.cancel(medNotificationId(medId))

    private fun notify(id: Int, builder: NotificationCompat.Builder) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        manager.notify(id, builder.build())
    }

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE,
    )
}
