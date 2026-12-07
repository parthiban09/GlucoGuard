package com.glucoguard.wear

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.glucoguard.shared.GeoFix
import com.glucoguard.shared.WearPaths
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Shares the watch's GPS location with the paired phone, so the family/caregiver can
 * see where the patient is. It runs as a visible foreground service (a notification
 * shows while location is being shared), and sends only to this app on the paired
 * phone over the encrypted Data Layer. Nothing is stored on the watch.
 */
class LocationShareService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val listener = LocationListener { onLocation(it) }
    private var locationManager: LocationManager? = null

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("MissingPermission")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)

        val lm = getSystemService(LocationManager::class.java)
        locationManager = lm
        lm.getProviders(true)
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
            ?.let(::onLocation)
        lm.removeUpdates(listener)
        runCatching {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, UPDATE_MS, 10f, listener, Looper.getMainLooper())
        }
        return START_STICKY
    }

    private fun onLocation(location: Location) {
        val fix = GeoFix(location.latitude, location.longitude, location.accuracy, System.currentTimeMillis())
        if (!fix.isValid()) return
        WatchState.myLocation.value = fix
        scope.launch {
            val request = PutDataMapRequest.create(WearPaths.WATCH_LOCATION).apply {
                dataMap.putDouble(WearPaths.KEY_LAT, fix.latitude)
                dataMap.putDouble(WearPaths.KEY_LNG, fix.longitude)
                dataMap.putFloat(WearPaths.KEY_ACCURACY, fix.accuracyMeters)
                dataMap.putLong(WearPaths.KEY_TIME, fix.timeMillis)
            }.asPutDataRequest().setUrgent()
            runCatching { Wearable.getDataClient(this@LocationShareService).putDataItem(request).await() }
        }
    }

    private fun notification() = run {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Location sharing", NotificationManager.IMPORTANCE_LOW)
        )
        NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("GlucoGuard")
            .setContentText(WatchState.strings.sharingLocation)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        locationManager?.removeUpdates(listener)
        scope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val CHANNEL = "location_sharing"
        const val NOTIFICATION_ID = 10
        const val UPDATE_MS = 30_000L
    }
}
