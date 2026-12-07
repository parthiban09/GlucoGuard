package com.glucoguard.wear

import com.glucoguard.shared.FastingMode
import com.glucoguard.shared.GlucoseReading
import com.glucoguard.shared.Language
import com.glucoguard.shared.MedReminder
import com.glucoguard.shared.Trend
import com.glucoguard.shared.WearPaths
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService

/** Woken up by Google Play services whenever the phone sends something. */
class PhoneListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        dataEvents.forEach { event ->
            if (event.type != DataEvent.TYPE_CHANGED) return@forEach
            val path = event.dataItem.uri.path
            val map = DataMapItem.fromDataItem(event.dataItem).dataMap
            if (path == WearPaths.SETTINGS) {
                WatchState.language.value = Language.fromCode(map.getString(WearPaths.KEY_LANGUAGE))
                WatchState.voice.value = map.getBoolean(WearPaths.KEY_VOICE, true)
                WatchState.fasting.value = FastingMode.fromCode(map.getString(WearPaths.KEY_FASTING))
                return@forEach
            }
            if (path != WearPaths.GLUCOSE) return@forEach

            val trend = runCatching { Trend.valueOf(map.getString(WearPaths.KEY_TREND) ?: "") }
                .getOrDefault(Trend.STEADY)
            val mgDl = map.getInt(WearPaths.KEY_MGDL)
            if (mgDl !in WearPaths.VALID_MGDL) return@forEach // impossible value: ignore
            val reading = GlucoseReading(
                mgDl = mgDl,
                trend = trend,
                timestampMillis = map.getLong(WearPaths.KEY_TIME),
            )
            WatchState.demoMode.value = false
            WatchState.onReading(applicationContext, reading)
        }
    }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        when (messageEvent.path) {
            WearPaths.MED_REMINDER ->
                MedReminder.decode(messageEvent.data)?.let { WatchState.onMedReminder(applicationContext, it) }
            WearPaths.MED_TAKEN ->
                String(messageEvent.data).toLongOrNull()?.let { WatchState.onTakenElsewhere(applicationContext, it) }
            WearPaths.SOS_START -> {
                val parts = String(messageEvent.data).split("|")
                val seconds = parts.getOrNull(0)?.toIntOrNull() ?: return
                val mgDl = parts.getOrNull(1)?.toIntOrNull() ?: return
                if (seconds !in 1..3600 || mgDl !in WearPaths.VALID_MGDL) return
                WatchState.onSosStart(applicationContext, seconds, mgDl)
            }
            WearPaths.SOS_END -> WatchState.onSosEnd(applicationContext, String(messageEvent.data))
        }
    }
}
