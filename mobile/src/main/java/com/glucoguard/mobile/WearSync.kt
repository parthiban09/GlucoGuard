package com.glucoguard.mobile

import android.content.Context
import com.glucoguard.shared.FastingMode
import com.glucoguard.shared.GeoFix
import com.glucoguard.shared.GlucoseReading
import com.glucoguard.shared.Language
import com.glucoguard.shared.MedReminder
import com.glucoguard.shared.WearPaths
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Node
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await

/**
 * Phone ⇄ watch sync over Google's Wearable Data Layer.
 *
 * Security: the Data Layer only delivers data between apps with the SAME package name
 * AND the SAME signing certificate, over an encrypted link. A different app on either
 * device cannot read or inject GlucoGuard data. Everything received is still validated.
 */
class WearSync(context: Context) {

    private val dataClient = Wearable.getDataClient(context)
    private val messageClient = Wearable.getMessageClient(context)
    private val nodeClient = Wearable.getNodeClient(context)

    suspend fun sendReading(reading: GlucoseReading) {
        val request = PutDataMapRequest.create(WearPaths.GLUCOSE).apply {
            dataMap.putInt(WearPaths.KEY_MGDL, reading.mgDl)
            dataMap.putString(WearPaths.KEY_TREND, reading.trend.name)
            dataMap.putLong(WearPaths.KEY_TIME, reading.timestampMillis)
        }.asPutDataRequest().setUrgent()
        runCatching { dataClient.putDataItem(request).await() }
    }

    /** Language, spoken alerts and fasting mode, so the watch behaves like the phone. */
    suspend fun sendSettings(language: Language, voice: Boolean, fasting: FastingMode) {
        val request = PutDataMapRequest.create(WearPaths.SETTINGS).apply {
            dataMap.putString(WearPaths.KEY_LANGUAGE, language.code)
            dataMap.putBoolean(WearPaths.KEY_VOICE, voice)
            dataMap.putString(WearPaths.KEY_FASTING, fasting.code)
        }.asPutDataRequest().setUrgent()
        runCatching { dataClient.putDataItem(request).await() }
    }

    /** True when a watch is connected right now (then the watch speaks the alerts). */
    suspend fun hasWatch(): Boolean =
        runCatching { nodeClient.connectedNodes.await().isNotEmpty() }.getOrDefault(false)

    suspend fun sendMedReminder(reminder: MedReminder) =
        sendToWatches(WearPaths.MED_REMINDER, reminder.encode())

    suspend fun sendTaken(id: Long) =
        sendToWatches(WearPaths.MED_TAKEN, id.toString().toByteArray())

    suspend fun sendSosStart(seconds: Int, mgDl: Int) =
        sendToWatches(WearPaths.SOS_START, "$seconds|$mgDl".toByteArray())

    suspend fun sendSosEnd(result: String) =
        sendToWatches(WearPaths.SOS_END, result.toByteArray())

    /** Listens for the watch's taps and its location updates. */
    fun listen(onTaken: (Long) -> Unit, onSosOk: () -> Unit, onWatchLocation: (GeoFix) -> Unit) {
        runCatching {
            messageClient.addListener { event ->
                when (event.path) {
                    WearPaths.MED_TAKEN -> String(event.data).toLongOrNull()?.let(onTaken)
                    WearPaths.SOS_OK -> onSosOk()
                }
            }
        }
        runCatching {
            dataClient.addListener { events ->
                events.forEach { event ->
                    if (event.type != DataEvent.TYPE_CHANGED) return@forEach
                    if (event.dataItem.uri.path != WearPaths.WATCH_LOCATION) return@forEach
                    val map = DataMapItem.fromDataItem(event.dataItem).dataMap
                    val fix = GeoFix(
                        latitude = map.getDouble(WearPaths.KEY_LAT),
                        longitude = map.getDouble(WearPaths.KEY_LNG),
                        accuracyMeters = map.getFloat(WearPaths.KEY_ACCURACY),
                        timeMillis = map.getLong(WearPaths.KEY_TIME),
                    )
                    if (fix.isValid()) onWatchLocation(fix)
                }
            }
        }
    }

    private suspend fun sendToWatches(path: String, payload: ByteArray) {
        val nodes: List<Node> = runCatching { nodeClient.connectedNodes.await() }.getOrDefault(emptyList())
        nodes.forEach { node ->
            runCatching { messageClient.sendMessage(node.id, path, payload).await() }
        }
    }
}
