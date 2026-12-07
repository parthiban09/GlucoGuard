package com.glucoguard.wear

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
import com.glucoguard.shared.GlucoseReading
import com.glucoguard.shared.HealthAdvisor
import com.glucoguard.shared.MedReminder

/** Vibrating watch notifications for sugar alerts and medicine reminders. */
object WatchAlerts {

    private const val CHANNEL_GLUCOSE = "glucose_alerts"
    private const val CHANNEL_MEDS = "med_reminders"
    private const val GLUCOSE_ID = 1
    private const val MED_ID = 2

    fun glucose(context: Context, reading: GlucoseReading) {
        ensureChannels(context)
        val s = WatchState.strings
        val advice = HealthAdvisor.adviceFor(reading, s, WatchState.fasting.value)
        notify(
            context,
            GLUCOSE_ID,
            NotificationCompat.Builder(context, CHANNEL_GLUCOSE)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("${reading.mgDl} ${reading.trend.arrow} ${s.status(reading.status)}")
                .setContentText(advice.title)
                .setStyle(NotificationCompat.BigTextStyle().bigText(advice.message))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setContentIntent(openApp(context))
                .setAutoCancel(true),
        )
    }

    fun medicine(context: Context, reminder: MedReminder) {
        ensureChannels(context)
        val taken = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, TakenReceiver::class.java)
                .putExtra(TakenReceiver.EXTRA_ID, reminder.id)
                .putExtra(TakenReceiver.EXTRA_NAME, reminder.name)
                .putExtra(TakenReceiver.EXTRA_DOSE, reminder.dose),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        notify(
            context,
            MED_ID,
            NotificationCompat.Builder(context, CHANNEL_MEDS)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(WatchState.strings.takeMedicine(reminder.name))
                .setContentText(reminder.dose)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(openApp(context))
                .addAction(0, WatchState.strings.taken, taken),
        )
    }

    fun sosPrompt(context: Context, mgDl: Int, seconds: Int) {
        ensureChannels(context)
        val ok = PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, SosOkReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        notify(
            context,
            GLUCOSE_ID,
            NotificationCompat.Builder(context, CHANNEL_GLUCOSE)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("$mgDl mg/dL · ${WatchState.strings.areYouOk}")
                .setContentText(WatchState.strings.sosNotificationText(seconds))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setContentIntent(openApp(context))
                .addAction(0, WatchState.strings.imOk, ok)
                .setOngoing(true),
        )
    }

    fun familyAlerted(context: Context) {
        ensureChannels(context)
        notify(
            context,
            GLUCOSE_ID,
            NotificationCompat.Builder(context, CHANNEL_GLUCOSE)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(WatchState.strings.familyAlerted)
                .setContentText(WatchState.strings.familyAlertedWatch)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setContentIntent(openApp(context))
                .setAutoCancel(true),
        )
    }

    fun cancelGlucose(context: Context) = NotificationManagerCompat.from(context).cancel(GLUCOSE_ID)

    fun cancelMedicine(context: Context) = NotificationManagerCompat.from(context).cancel(MED_ID)

    private fun notify(context: Context, id: Int, builder: NotificationCompat.Builder) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        NotificationManagerCompat.from(context).notify(id, builder.build())
    }

    private fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_GLUCOSE, "Sugar alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 700, 300, 700, 300, 700)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_MEDS, "Medicine reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400)
            }
        )
    }

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE,
    )
}
