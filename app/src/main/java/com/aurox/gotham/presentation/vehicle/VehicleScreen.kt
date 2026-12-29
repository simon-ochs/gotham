package com.aurox.gotham.presentation.vehicle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurox.gotham.R
import com.aurox.gotham.domain.model.UsState
import com.aurox.gotham.presentation.components.GothamTopBar
import com.aurox.gotham.presentation.components.PrimaryButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleScreen(
    onBack: () -> Unit,
    onSaved: (isFirst: Boolean) -> Unit,
    viewModel: VehicleViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var choosingState by remember { mutableStateOf(false) }
    LaunchedEffect(state.saved) { if (state.saved) onSaved(state.isFirst) }

    Scaffold(topBar = { GothamTopBar(stringResource(R.string.vehicle_title), onBack = onBack) }) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = state.licensePlate,
                onValueChange = viewModel::setPlate,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.vehicle_license_plate)) },
                isError = state.error != null,
                supportingText = state.error?.let { { Text(it) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { viewModel.save() }),
                enabled = !state.busy,
                shape = MaterialTheme.shapes.medium
            )
            ExposedDropdownMenuBox(
                expanded = choosingState,
                onExpandedChange = { choosingState = it && !state.busy }
            ) {
                OutlinedTextField(
                    value = state.state.displayName,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    label = { Text(stringResource(R.string.vehicle_state)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(choosingState) },
                    enabled = !state.busy,
                    shape = MaterialTheme.shapes.medium
                )
                ExposedDropdownMenu(choosingState, onDismissRequest = { choosingState = false }) {
                    UsState.entries.forEach {
                        DropdownMenuItem(
                            text = { Text(it.displayName) },
                            onClick = {
                                viewModel.setState(it)
                                choosingState = false
                            }
                        )
                    }
                }
            }
            if (!state.isFirst) {
                Text(
                    stringResource(R.string.vehicle_change_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            PrimaryButton(onClick = viewModel::save, enabled = !state.busy) {
                if (state.busy) CircularProgressIndicator() else Text(stringResource(R.string.vehicle_save_button))
            }
        }
    }
}
