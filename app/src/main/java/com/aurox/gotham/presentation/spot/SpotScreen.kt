package com.aurox.gotham.presentation.spot

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurox.gotham.domain.model.SpotStatus

@Composable
fun SpotScreen(
    onBack: () -> Unit,
    onSaveSpot: () -> Unit,
    viewModel: SpotViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showingDetails by rememberSaveable { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.checkExactAlerts() }

    Scaffold(topBar = { SpotTopBar("PARKING", state.vehicleName, onBack) }) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val status = state.status
            when {
                state.loading -> Unit
                status == null -> {
                    Text("No parked spot saved for this vehicle.")
                    Button(onClick = onSaveSpot, modifier = Modifier.fillMaxWidth()) { Text("I parked here") }
                }
                else -> {
                    Location(status)
                    SpotCard(status, state.history, state.risk, state.historyFailed) { showingDetails = true }
                    OutlinedButton(
                        onClick = { viewModel.delete(onBack) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Abandon parking spot", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }

    val status = state.status
    if (state.offerExactAlerts && status != null) ExactAlertDialog(viewModel::declineExactAlerts)
    if (showingDetails && status != null) {
        SpotDetailsSheet(status, state.history, state.risk, state.historyFailed, viewModel::setRisk) {
            showingDetails = false
        }
    }
}

@Composable
private fun Location(status: SpotStatus) {
    val face = status.spot.blockFace
    Column {
        Text(
            "Parked on ${SpotFormat.street(face.street)}",
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            "${SpotFormat.between(face.fromStreet, face.toStreet)}, ${SpotFormat.side(face.side).lowercase()}",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ExactAlertDialog(onDecline: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDecline,
        title = { Text("Alerts may not arrive on time") },
        text = { Text("Enable \"Alarms & reminders\" to ensure precise timing.") },
        confirmButton = {
            TextButton(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                "package:${context.packageName}".toUri()
                            )
                        )
                    }
                }
            ) { Text("Enable") }
        },
        dismissButton = { TextButton(onClick = onDecline) { Text("Not now") } }
    )
}
