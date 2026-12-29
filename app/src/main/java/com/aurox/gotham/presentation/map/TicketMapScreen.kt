package com.aurox.gotham.presentation.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aurox.gotham.R
import com.aurox.gotham.domain.model.LocationStatus
import com.aurox.gotham.domain.model.Ticket
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState

private val NYC_CENTER = LatLng(40.7128, -74.0060)
private const val MAX_AUTO_ZOOM = 16f
private const val MAX_ZOOM = 21f

private class PinItem(val ticket: Ticket, lat: Double, lng: Double) {
    val position = LatLng(lat, lng)
    val snippet = listOfNotNull(
        ticket.address,
        "${ticket.formattedIssueDate} · ${ticket.formattedEffectiveAmountDue} due"
    ).joinToString("\n")
}

private fun Ticket.toPin(): PinItem? {
    val lat = latitude
    val lng = longitude
    if (locationStatus != LocationStatus.RESOLVED || lat == null || lng == null) return null
    return PinItem(this, lat, lng)
}

@Composable
fun TicketMap(
    tickets: List<Ticket>,
    focusSummons: String?,
    onTicketClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = remember(tickets) { tickets.mapNotNull { it.toPin() } }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(NYC_CENTER, 10f)
    }

    var mapLoaded by remember { mutableStateOf(false) }
    var maxZoom by remember { mutableFloatStateOf(MAX_AUTO_ZOOM) }
    LaunchedEffect(items, focusSummons, mapLoaded) {
        if (!mapLoaded || items.isEmpty()) return@LaunchedEffect
        val focus = items.firstOrNull { it.ticket.summonsNumber == focusSummons }
        val update = when {
            focus != null -> CameraUpdateFactory.newLatLngZoom(focus.position, MAX_AUTO_ZOOM)
            items.size == 1 -> CameraUpdateFactory.newLatLngZoom(items.first().position, 15f)
            else -> CameraUpdateFactory.newLatLngBounds(
                LatLngBounds.builder().apply { items.forEach { include(it.position) } }.build(),
                120
            )
        }
        maxZoom = MAX_AUTO_ZOOM
        withFrameNanos { }
        runCatching { cameraPositionState.move(update) }
        maxZoom = MAX_ZOOM
    }

    Box(modifier) {
        GoogleMap(
            modifier = Modifier.matchParentSize(),
            cameraPositionState = cameraPositionState,
            onMapLoaded = { mapLoaded = true },
            properties = MapProperties(maxZoomPreference = maxZoom),
            uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false),
        ) {
            val pinIcon = remember { BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE) }
            items.forEach { item ->
                key(item.ticket.summonsNumber) {
                    Marker(
                        state = rememberMarkerState(position = item.position),
                        icon = pinIcon,
                        title = item.ticket.formattedViolation,
                        snippet = item.snippet,
                        onInfoWindowClick = { onTicketClick(item.ticket.summonsNumber) },
                    )
                }
            }
        }

        val cameraPosition = cameraPositionState.position
        val inView = if (cameraPosition.zoom < 0f) 0 else cameraPositionState.projection?.visibleRegion?.latLngBounds
            ?.let { bounds -> items.count { bounds.contains(it.position) } }
            ?: items.size
        val note = when {
            items.isEmpty() -> stringResource(R.string.map_empty)
            inView == 0 -> stringResource(R.string.map_none_in_view)
            inView == 1 -> stringResource(R.string.map_in_view_one)
            else -> stringResource(R.string.map_in_view, inView)
        }
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant,
            tonalElevation = 4.dp,
        ) {
            Text(
                text = note,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
