package com.glucoguard.mobile.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import org.osmdroid.views.CustomZoomButtonsController
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glucoguard.mobile.GlucoseRepository
import com.glucoguard.shared.GeoFix
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.text.DateFormat
import java.util.Date

/** Shows where the patient's watch is, and where this phone is. */
@Composable
fun MapScreen(repository: GlucoseRepository) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val watch by repository.watchLocation.collectAsStateWithLifecycle()
    val phone = rememberPhoneLocation(context)
    val hasPermission = hasLocationPermission(context)

    Column(Modifier.fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp)) {
        ScreenHeader(s.mapTitle, subtitle = s.tabMap)
        Spacer(Modifier.height(10.dp))
        LocationRow(
            icon = Icons.Rounded.Watch,
            tint = Brand.Red,
            soft = Brand.RedSoft,
            title = s.patientWatch,
            detail = watch?.let { describe(it) } ?: s.waitingForWatchLocation,
        )
        Spacer(Modifier.height(8.dp))
        LocationRow(
            icon = Icons.Rounded.PhoneAndroid,
            tint = Brand.Blue,
            soft = Brand.BlueSoft,
            title = s.thisPhone,
            detail = phone?.let { describe(it.toFix()) } ?: if (hasPermission) "…" else s.allowLocation,
        )
        Spacer(Modifier.height(12.dp))
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, Brand.Outline, RoundedCornerShape(24.dp)),
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    controller.setZoom(16.0)
                    onResume()
                }
            },
            update = { map -> showMarkers(map, watch, phone?.toFix(), s.patientWatch, s.thisPhone) },
            onRelease = { it.onDetach() },
        )
    }
}

@Composable
private fun LocationRow(icon: ImageVector, tint: Color, soft: Color, title: String, detail: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brand.Surface)
            .border(1.dp, Brand.Outline, RoundedCornerShape(18.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconBadge(icon, tint, soft, size = 38.dp)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = Brand.Ink)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = Brand.InkSoft)
        }
    }
}

private fun showMarkers(map: MapView, watch: GeoFix?, phone: GeoFix?, watchLabel: String, phoneLabel: String) {
    map.overlays.removeAll { it is Marker }
    phone?.let {
        map.overlays.add(
            Marker(map).apply {
                position = GeoPoint(it.latitude, it.longitude)
                title = phoneLabel
                icon = ContextCompat.getDrawable(map.context, android.R.drawable.ic_menu_mylocation)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            }
        )
    }
    watch?.let {
        map.overlays.add(
            Marker(map).apply {
                position = GeoPoint(it.latitude, it.longitude)
                title = watchLabel
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
        )
    }
    // Centre on the patient's watch when we know it, otherwise on the phone.
    (watch ?: phone)?.let { map.controller.setCenter(GeoPoint(it.latitude, it.longitude)) }
    map.invalidate()
}

private fun describe(fix: GeoFix): String {
    val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(fix.timeMillis))
    return "%.5f, %.5f (±%d m) · %s".format(fix.latitude, fix.longitude, fix.accuracyMeters.toInt(), time)
}

private fun Location.toFix() = GeoFix(latitude, longitude, accuracy, time)

private fun hasLocationPermission(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

/** Listens to the phone's GPS only while the Map tab is open. */
@SuppressLint("MissingPermission")
@Composable
private fun rememberPhoneLocation(context: Context): Location? {
    var location by remember { mutableStateOf<Location?>(null) }
    DisposableEffect(Unit) {
        val lm = context.getSystemService(LocationManager::class.java)
        val listener = LocationListener { location = it }
        if (lm != null && hasLocationPermission(context)) {
            location = lm.getProviders(true)
                .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
                .maxByOrNull { it.time }
            runCatching {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 10_000L, 5f, listener, Looper.getMainLooper())
            }
        }
        onDispose { lm?.removeUpdates(listener) }
    }
    return location
}
