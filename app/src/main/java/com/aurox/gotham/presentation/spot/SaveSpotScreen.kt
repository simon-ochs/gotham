package com.aurox.gotham.presentation.spot

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurox.gotham.R
import com.aurox.gotham.domain.model.Block
import com.aurox.gotham.domain.model.BlockSide
import com.aurox.gotham.domain.model.Coordinates
import com.aurox.gotham.presentation.components.GothamTopBar
import com.aurox.gotham.presentation.components.PrimaryButton
import com.aurox.gotham.presentation.components.StreetSign
import com.aurox.gotham.presentation.theme.Envelope
import com.aurox.gotham.presentation.theme.SignRed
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

    Scaffold(topBar = { GothamTopBar(stringResource(R.string.parking_save), onBack = onBack) }) { insets ->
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
            SpotFormat.between(block.fromStreet, block.toStreet),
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
        BlockSides(block) { onSave(block, it) }
        TextButton(onClick = onWrongBlock, modifier = Modifier.fillMaxWidth()) { Text("Wrong block?") }
    }
}

/** Lays the sides out as they are on a map, with the street between them. */
@Composable
private fun BlockSides(block: Block, onPick: (BlockSide) -> Unit) {
    val sides = block.sides.sortedBy { "NW".indexOf(it.side).let { index -> if (index < 0) 2 else index } }
    if (sides.map { it.side } == listOf("W", "E")) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            SideSign(sides[0], Modifier.weight(1f).fillMaxHeight(), onPick)
            Road(Modifier.width(48.dp).fillMaxHeight(), vertical = true)
            SideSign(sides[1], Modifier.weight(1f).fillMaxHeight(), onPick)
        }
    } else {
        Column {
            sides.forEachIndexed { index, side ->
                if (index > 0) Road(Modifier.fillMaxWidth().height(56.dp), vertical = false)
                SideSign(side, Modifier.fillMaxWidth(), onPick)
            }
        }
    }
}

@Composable
private fun SideSign(side: BlockSide, modifier: Modifier, onPick: (BlockSide) -> Unit) {
    val type = MaterialTheme.typography
    if (side.rules.isEmpty()) {
        Column(
            modifier
                .heightIn(min = 112.dp)
                .border(2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(SpotFormat.side(side.side), style = type.titleLarge)
            Text(
                "No alternate side signs listed",
                style = type.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    StreetSign(SignRed, modifier.heightIn(min = 112.dp), onClick = { onPick(side) }) {
        Text(SpotFormat.side(side.side), style = type.titleLarge)
        side.rules.forEach {
            Text(SpotFormat.days(it), Modifier.padding(top = 10.dp), style = type.labelLarge)
            Text(SpotFormat.hours(it.start, it.end), style = type.labelLarge)
        }
    }
}

@Composable
private fun Road(modifier: Modifier, vertical: Boolean) {
    val line = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier) {
        val dash = 14.dp.toPx()
        drawLine(
            line,
            start = if (vertical) Offset(center.x, 0f) else Offset(0f, center.y),
            end = if (vertical) Offset(center.x, size.height) else Offset(size.width, center.y),
            strokeWidth = 3.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))
        )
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
    Box(Modifier.weight(1f).fillMaxWidth().clip(MaterialTheme.shapes.medium)) {
        GoogleMap(
            modifier = Modifier.matchParentSize(),
            cameraPositionState = camera,
            uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false)
        )
        // Raised by half its height so the tip, not the middle, marks the spot
        Icon(
            Icons.Default.Place,
            contentDescription = "Pin",
            tint = Envelope,
            modifier = Modifier.align(Alignment.Center).offset(y = (-24).dp).size(48.dp)
        )
    }
    PrimaryButton(
        onClick = { camera.position.target.let { onPin(Coordinates(it.latitude, it.longitude)) } }
    ) { Text("Use this block") }
}
