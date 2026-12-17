package com.garudkavach.shared.guards.presentation

import android.content.Context
import android.graphics.drawable.GradientDrawable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garudkavach.core.designsystem.component.GkCard
import com.garudkavach.core.designsystem.theme.StatusGeofenceBreach
import com.garudkavach.core.designsystem.theme.StatusOffDuty
import com.garudkavach.core.designsystem.theme.StatusOnDuty
import com.garudkavach.core.designsystem.theme.StatusSos
import com.garudkavach.core.network.model.GuardLocation
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

/**
 * Same map service as the web dashboards (`Garud-Kavach/src/Screens/dashboards/
 * LiveMapDashboard.jsx` — react-leaflet + the public OpenStreetMap tile server) rather than
 * the Google Maps SDK, which needed a billed API key this project never provisioned and
 * degraded to a "not configured" placeholder. osmdroid is the native-Android equivalent of
 * react-leaflet — same OSM tiles, no key required.
 */
private val INDIA_CENTER = GeoPoint(20.5937, 78.9629)
private val osmdroidInitLock = Any()

@Volatile
private var osmdroidConfigured = false

private fun ensureOsmdroidConfigured(context: Context) {
    if (osmdroidConfigured) return
    synchronized(osmdroidInitLock) {
        if (osmdroidConfigured) return
        val prefs = context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
        Configuration.getInstance().load(context, prefs)
        // The OSM tile usage policy requires a distinctive User-Agent identifying the app,
        // not the OkHttp/library default — otherwise tile requests can get throttled or blocked.
        Configuration.getInstance().userAgentValue = context.packageName
        osmdroidConfigured = true
    }
}

@Composable
fun LiveMapRoute(
    modifier: Modifier = Modifier,
    viewModel: GuardTrackingViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    ensureOsmdroidConfigured(context)

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val positioned = state.guards.values.filter { it.lat != 0.0 || it.lng != 0.0 }

    val sosColor = StatusSos.toArgb()
    val geofenceColor = StatusGeofenceBreach.toArgb()
    val onDutyColor = StatusOnDuty.toArgb()
    val offDutyColor = StatusOffDuty.toArgb()

    val mapViewRef = remember { mutableStateOf<MapView?>(null) }
    // Frame the guards once; after that, live updates only move markers so the camera stays
    // where the user put it (re-animating the camera on every update also janks the UI).
    val hasFramedGuards = remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            mapViewRef.value?.onDetach()
        }
    }

    Box(modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    minZoomLevel = 3.0
                    controller.setZoom(4.2)
                    controller.setCenter(INDIA_CENTER)
                    mapViewRef.value = this
                }
            },
            update = { mapView ->
                mapView.overlays.clear()
                positioned.forEach { guard ->
                    val color = markerColor(guard, sosColor, geofenceColor, onDutyColor, offDutyColor)
                    val marker = Marker(mapView).apply {
                        position = GeoPoint(guard.lat, guard.lng)
                        title = guard.guardName.ifBlank { "Guard #${guard.guardId}" }
                        snippet = markerStatusLabel(guard)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = coloredMarkerIcon(mapView.context, color)
                    }
                    mapView.overlays.add(marker)
                }

                if (!hasFramedGuards.value && positioned.isNotEmpty()) {
                    hasFramedGuards.value = true
                    if (positioned.size > 1) {
                        val box = BoundingBox.fromGeoPoints(ArrayList(positioned.map { GeoPoint(it.lat, it.lng) }))
                        // Before first layout the view has no size to fit into; defer until it does.
                        mapView.post { mapView.zoomToBoundingBox(box, false, 120) }
                    } else {
                        mapView.controller.setZoom(14.0)
                        mapView.controller.setCenter(GeoPoint(positioned[0].lat, positioned[0].lng))
                    }
                }
                mapView.invalidate()
            },
        )

        // OSM's tile usage policy requires this attribution to stay visible on the map.
        Box(Modifier.padding(8.dp)) {
            Text(
                "© OpenStreetMap contributors",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }

        if (state.isLoading && state.guards.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        state.errorMessage?.let { message ->
            GkCard(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = viewModel::retry) { Text("Retry") }
                }
            }
        }
    }
}

private fun markerStatusLabel(guard: GuardLocation): String = when {
    guard.severity == "sos" -> "SOS — needs assistance"
    guard.clockedIn && guard.inGeofence == false -> "On duty — outside geofence"
    guard.clockedIn -> "On duty"
    else -> "Off duty"
}

private fun markerColor(guard: GuardLocation, sos: Int, geofence: Int, onDuty: Int, offDuty: Int): Int = when {
    guard.severity == "sos" -> sos
    guard.clockedIn && guard.inGeofence == false -> geofence
    guard.clockedIn -> onDuty
    else -> offDuty
}

/** A simple colored dot with a white ring — matches the design system's status colors exactly, unlike Google Maps' fixed hue-tinted pins. */
private fun coloredMarkerIcon(context: Context, color: Int): GradientDrawable {
    val density = context.resources.displayMetrics.density
    val size = (28 * density).toInt()
    return GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
        setStroke((2 * density).toInt(), android.graphics.Color.WHITE)
        setSize(size, size)
        setBounds(0, 0, size, size)
    }
}
