package com.aurox.gotham.presentation.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aurox.gotham.R
import com.aurox.gotham.domain.model.LocationStatus
import com.aurox.gotham.domain.model.Ticket
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.clustering.ClusterItem
import com.google.maps.android.clustering.algo.NonHierarchicalDistanceBasedAlgorithm
import com.google.maps.android.clustering.algo.PreCachingAlgorithmDecorator
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.clustering.Clustering
import com.google.maps.android.compose.clustering.rememberClusterManager
import com.google.maps.android.compose.rememberCameraPositionState

private val NYC_CENTER = LatLng(40.7128, -74.0060)
private const val CLUSTER_DISTANCE = 20

private class PinItem(val ticket: Ticket, lat: Double, lng: Double) : ClusterItem {
    private val position = LatLng(lat, lng)
    override fun getPosition() = position
    override fun getTitle() = ticket.formattedViolation
    override fun getSnippet() = listOfNotNull(
        ticket.address,
        "${ticket.formattedIssueDate} · ${ticket.formattedEffectiveAmountDue} due"
    ).joinToString("\n")
    override fun getZIndex() = 0f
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
    val unmappedCount = tickets.size - items.size
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(NYC_CENTER, 10f)
    }

    val currentOnTicketClick by rememberUpdatedState(onTicketClick)
    LaunchedEffect(items, focusSummons) {
        if (items.isEmpty()) return@LaunchedEffect
        val focus = items.firstOrNull { it.ticket.summonsNumber == focusSummons }
        val update = when {
            focus != null -> CameraUpdateFactory.newLatLngZoom(focus.position, 17f)
            items.size == 1 -> CameraUpdateFactory.newLatLngZoom(items.first().position, 15f)
            else -> CameraUpdateFactory.newLatLngBounds(
                LatLngBounds.builder().apply { items.forEach { include(it.position) } }.build(),
                120
            )
        }
        runCatching { cameraPositionState.move(update) }
    }

    Box(modifier) {
        GoogleMap(
            modifier = Modifier.matchParentSize(),
            cameraPositionState = cameraPositionState,
            uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false),
        ) {
            val clusterManager = rememberClusterManager<PinItem>()
            LaunchedEffect(clusterManager) {
                clusterManager ?: return@LaunchedEffect
                clusterManager.setAlgorithm(
                    PreCachingAlgorithmDecorator(
                        NonHierarchicalDistanceBasedAlgorithm<PinItem>().apply {
                            maxDistanceBetweenClusteredItems = CLUSTER_DISTANCE
                        }
                    )
                )
                clusterManager.setOnClusterClickListener { cluster ->
                    val bounds = LatLngBounds.builder()
                        .apply { cluster.items.forEach { include(it.position) } }
                        .build()
                    runCatching { cameraPositionState.move(CameraUpdateFactory.newLatLngBounds(bounds, 150)) }
                    true
                }
                clusterManager.setOnClusterItemInfoWindowClickListener {
                    currentOnTicketClick(it.ticket.summonsNumber)
                }
            }
            clusterManager?.let { Clustering(items = items, clusterManager = it) }
        }

        val note = when {
            tickets.isEmpty() || items.isEmpty() && unmappedCount == 0 -> stringResource(R.string.map_empty)
            unmappedCount == 1 -> stringResource(R.string.map_unmapped_note_one)
            unmappedCount > 1 -> stringResource(R.string.map_unmapped_note, unmappedCount)
            else -> null
        }
        if (note != null) {
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                shape = RoundedCornerShape(16.dp),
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
}
