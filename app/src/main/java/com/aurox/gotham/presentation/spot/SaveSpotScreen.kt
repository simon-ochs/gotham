package com.aurox.gotham.presentation.spot

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurox.gotham.domain.model.Block
import com.aurox.gotham.domain.model.BlockSide
import com.aurox.gotham.domain.model.Coordinates
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState

private val NYC_CENTER = LatLng(40.7549, -73.9840)
private const val CITY_ZOOM = 12f
private const val BLOCK_ZOOM = 18f

@Composable
fun SaveSpotScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: SaveSpotViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) viewModel.useCurrentLocation() else viewModel.locationDenied()
    }
    LaunchedEffect(state.step) {
        when (state.step) {
            SaveSpotStep.Start -> permissions.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
            SaveSpotStep.Saved -> onSaved()
            else -> Unit
        }
    }

    Scaffold(topBar = { SpotTopBar("SAVE SPOT", state.vehicleName, onBack) }) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            when (val step = state.step) {
                SaveSpotStep.Start, SaveSpotStep.Saved -> Unit
                is SaveSpotStep.Working -> Working(step.message)
                is SaveSpotStep.ChooseSide -> ChooseSide(step.block, viewModel::save) { viewModel.chooseBlock() }
                SaveSpotStep.ChooseBlock -> ChooseBlock(state.coordinates, viewModel::useAddress, viewModel::usePin)
                is SaveSpotStep.Unsupported -> Unsupported(step.block) { viewModel.chooseBlock() }
            }
        }
    }
}

@Composable
private fun ColumnScope.Working(message: String) {
    CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
    Text(message, Modifier.align(Alignment.CenterHorizontally))
}

@Composable
private fun BlockName(block: Block) {
    Column {
        Text(SpotFormat.street(block.street), style = MaterialTheme.typography.headlineMedium)
        Text(
            "${SpotFormat.street(block.fromStreet)} to ${SpotFormat.street(block.toStreet)}",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChooseSide(block: Block, onSave: (Block, BlockSide) -> Unit, onWrongBlock: () -> Unit) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        BlockName(block)
        Text("Which side are you on?", style = MaterialTheme.typography.titleMedium)
        block.sides.forEach { side ->
            Button(
                onClick = { onSave(block, side) },
                enabled = side.rules.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 112.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        SpotFormat.side(side.side),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (side.rules.isEmpty()) Text("No alternate side signs listed")
                    side.rules.forEach { Text(SpotFormat.describe(it), textAlign = TextAlign.Center) }
                }
            }
        }
        TextButton(onClick = onWrongBlock, modifier = Modifier.fillMaxWidth()) { Text("Wrong block?") }
    }
}

@Composable
private fun Unsupported(block: Block?, onWrongBlock: () -> Unit) {
    block?.let { BlockName(it) }
    Text("This block isn't supported", style = MaterialTheme.typography.headlineSmall)
    Text("The city lists no alternate side signs here. Check the posted signs.")
    TextButton(onClick = onWrongBlock, modifier = Modifier.fillMaxWidth()) { Text("Wrong block?") }
}

@Composable
private fun ColumnScope.ChooseBlock(
    start: Coordinates?,
    onAddress: (String) -> Unit,
    onPin: (Coordinates) -> Unit
) {
    var address by rememberSaveable { mutableStateOf("") }
    val submit = { if (address.isNotBlank()) onAddress(address) }
    val camera = rememberCameraPositionState {
        position = start
            ?.let { CameraPosition.fromLatLngZoom(LatLng(it.latitude, it.longitude), BLOCK_ZOOM) }
            ?: CameraPosition.fromLatLngZoom(NYC_CENTER, CITY_ZOOM)
    }

    OutlinedTextField(
        value = address,
        onValueChange = { address = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Address") },
        placeholder = { Text("1 Centre St, Manhattan") },
        singleLine = true,
        trailingIcon = {
            IconButton(onClick = submit, enabled = address.isNotBlank()) {
                Icon(Icons.Default.Search, contentDescription = "Find address")
            }
        },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = ImeAction.Search
        ),
        keyboardActions = KeyboardActions(onSearch = { submit() })
    )
    Text("Or move the map until the pin is in the middle of your block.")
    Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(16.dp))) {
        GoogleMap(
            modifier = Modifier.matchParentSize(),
            cameraPositionState = camera,
            uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false)
        )
        // Raised by half its height so the tip, not the middle, marks the spot
        Icon(
            Icons.Default.Place,
            contentDescription = "Pin",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.align(Alignment.Center).offset(y = (-24).dp).size(48.dp)
        )
    }
    Button(
        onClick = { camera.position.target.let { onPin(Coordinates(it.latitude, it.longitude)) } },
        modifier = Modifier.fillMaxWidth()
    ) { Text("Use this block") }
}
