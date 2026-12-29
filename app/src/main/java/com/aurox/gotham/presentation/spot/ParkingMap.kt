package com.aurox.gotham.presentation.spot

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.aurox.gotham.domain.model.Coordinates
import com.aurox.gotham.domain.model.SpotStatus
import com.aurox.gotham.presentation.components.StreetSign
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState

private val NYC_CENTER = LatLng(40.7549, -73.9840)
private const val CITY_ZOOM = 11.5f
private const val BLOCK_ZOOM = 17f

/** The parked spot as a small sign, or the area around the user while nothing is saved. */
@Composable
fun ParkingMap(status: SpotStatus?, here: Coordinates?, showUser: Boolean, modifier: Modifier = Modifier) {
    val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(NYC_CENTER, CITY_ZOOM) }
    val spot = status?.spot?.coordinates
    val center = spot ?: here
    LaunchedEffect(center) {
        center?.let { camera.position = CameraPosition.fromLatLngZoom(it.toLatLng(), BLOCK_ZOOM) }
    }
    GoogleMap(
        modifier = modifier,
        cameraPositionState = camera,
        properties = MapProperties(isMyLocationEnabled = showUser),
        uiSettings = MapUiSettings(
            zoomControlsEnabled = false,
            mapToolbarEnabled = false,
            myLocationButtonEnabled = false
        )
    ) {
        if (spot != null) {
            key(spot) {
                val ink = status.ink
                MarkerComposable(ink, status.underWay, state = rememberMarkerState(position = spot.toLatLng())) {
                    ParkingPin(ink, status.underWay)
                }
            }
        }
    }
}

@Composable
private fun ParkingPin(ink: Color, solid: Boolean) =
    StreetSign(ink, solid = solid, contentPadding = PaddingValues(start = 9.dp, top = 4.dp, end = 9.dp)) {
        Text("P", style = MaterialTheme.typography.headlineSmall)
    }

@Composable
fun hasLocationPermission(): Boolean {
    val context = LocalContext.current
    return listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION).any {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }
}

private fun Coordinates.toLatLng() = LatLng(latitude, longitude)
