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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurox.gotham.domain.model.SpotStatus
import com.aurox.gotham.presentation.theme.GoldenYellow

@Composable
fun SpotScreen(
    onBack: () -> Unit,
    onUpdateSpot: () -> Unit,
    viewModel: SpotViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.checkExactAlerts() }

    Scaffold(topBar = { SpotTopBar("PARKED SPOT", state.vehicleName, onBack) }) { insets ->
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
                    Button(onClick = onUpdateSpot, modifier = Modifier.fillMaxWidth()) { Text("I parked here") }
                }
                else -> {
                    Location(status)
                    PostedCard(status)
                    if (!state.exactAlerts) ExactAlertPrompt()
                    Button(onClick = onUpdateSpot, modifier = Modifier.fillMaxWidth()) { Text("Update spot") }
                    OutlinedButton(
                        onClick = { viewModel.delete(onBack) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Delete spot", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}

@Composable
private fun Location(status: SpotStatus) {
    val face = status.spot.blockFace
    Column {
        Text(
            "${SpotFormat.street(face.street)}, ${SpotFormat.side(face.side).lowercase()}",
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            "${SpotFormat.street(face.fromStreet)} to ${SpotFormat.street(face.toStreet)}",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PostedCard(status: SpotStatus) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("ALTERNATE SIDE", color = GoldenYellow, fontWeight = FontWeight.Bold)
            Text(
                SpotFormat.answer(status),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            status.suspended.forEach { Text("${it.format(SpotFormat.DATE)} is suspended") }
            Text("Posted hours", color = MaterialTheme.colorScheme.onSurfaceVariant)
            status.spot.blockFace.rules.forEach { Text(SpotFormat.describe(it)) }
        }
    }
}

@Composable
private fun ExactAlertPrompt() {
    val context = LocalContext.current
    Text("Alerts may arrive late until you allow exact alarms.", color = MaterialTheme.colorScheme.error)
    OutlinedButton(
        onClick = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri())
                )
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) { Text("Allow on-time alerts") }
}
