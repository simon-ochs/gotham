package com.aurox.gotham.presentation.spot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurox.gotham.R
import com.aurox.gotham.domain.model.SpotStatus
import com.aurox.gotham.presentation.components.PrimaryButton
import com.aurox.gotham.presentation.components.SecondaryButton
import com.aurox.gotham.util.openExactAlarmSettings

/** The map fills what the panel leaves. The panel scrolls only if the map would get shorter than this. */
private val MIN_MAP_HEIGHT = 120.dp

@Composable
fun ParkingScreen(onSaveParking: () -> Unit, viewModel: ParkingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val here by viewModel.here.collectAsStateWithLifecycle()
    var showingDetails by rememberSaveable { mutableStateOf(false) }
    val canLocate = hasLocationPermission()
    val status = state.status
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.checkExactAlerts() }
    val empty = !state.loading && status == null
    LaunchedEffect(empty, canLocate) { if (empty && canLocate) viewModel.locate() }

    BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding()) {
        val panelHeight = (maxHeight - MIN_MAP_HEIGHT).coerceAtLeast(0.dp)
        Column {
            ParkingMap(status, here, canLocate, Modifier.weight(1f).fillMaxWidth())
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = panelHeight)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when {
                    state.loading -> Unit
                    status == null -> NothingSaved(onSaveParking)
                    else -> {
                        Location(status)
                        SpotSign(status)
                        TicketTimes(status, state)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (state.history.isNotEmpty()) {
                                SecondaryButton({ showingDetails = true }, Modifier.weight(1f)) { Text("Details") }
                            }
                            SecondaryButton(
                                viewModel::delete,
                                Modifier.weight(2f),
                                color = MaterialTheme.colorScheme.error
                            ) { Text("Abandon parking spot") }
                        }
                    }
                }
            }
        }
    }

    if (state.offerExactAlerts && status != null) ExactAlertDialog(viewModel::declineExactAlerts)
    if (showingDetails && status != null) {
        SpotDetailsSheet(status, state.history, state.risk, state.historyFailed, viewModel::setRisk) {
            showingDetails = false
        }
    }
}

@Composable
private fun NothingSaved(onSaveParking: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.parking_empty_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.parking_empty_description), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    PrimaryButton(onClick = onSaveParking) { Text(stringResource(R.string.parking_save)) }
}

@Composable
private fun Location(status: SpotStatus) {
    val face = status.spot.blockFace
    Column {
        Text("Parked on ${SpotFormat.street(face.street)}", style = MaterialTheme.typography.headlineMedium)
        Text(
            "${SpotFormat.between(face.fromStreet, face.toStreet)}, ${SpotFormat.side(face.side).lowercase()}",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Any suspensions, then when tickets are usually written in the next posted window. */
@Composable
private fun TicketTimes(status: SpotStatus, state: ParkingState) {
    status.suspended.forEach {
        Text("${it.date.format(SpotFormat.DATE)} is suspended${it.reason?.let { reason -> " for $reason" }.orEmpty()}")
    }
    val window = status.window ?: return
    val day = state.history.find { it.rule == window.rule && it.day == window.start.dayOfWeek } ?: return
    Text(
        SpotFormat.ticketTimes(status.spot, day, state.risk, state.historyFailed),
        style = MaterialTheme.typography.titleLarge
    )
    TicketChart(day, state.risk, detailed = false)
}

@Composable
private fun ExactAlertDialog(onDecline: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDecline,
        title = { Text("Alerts may not arrive on time") },
        text = { Text("Enable \"Alarms & reminders\" to ensure precise timing.") },
        confirmButton = {
            TextButton(onClick = context::openExactAlarmSettings) { Text("Enable") }
        },
        dismissButton = { TextButton(onClick = onDecline) { Text("Not now") } }
    )
}
