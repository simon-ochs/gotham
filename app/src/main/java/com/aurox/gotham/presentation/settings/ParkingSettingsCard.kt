package com.aurox.gotham.presentation.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.aurox.gotham.domain.model.AlertSettings
import com.aurox.gotham.domain.model.RiskLevel
import com.aurox.gotham.presentation.spot.RISK_TITLE
import com.aurox.gotham.presentation.spot.SpotFormat
import com.aurox.gotham.presentation.spot.finePrint
import com.aurox.gotham.presentation.spot.label
import com.aurox.gotham.presentation.spot.summary
import com.aurox.gotham.util.openExactAlarmSettings
import java.time.LocalTime

private val LEAD_MINUTES = listOf(15, 30, 45, 60)

private enum class Picker { Time, Lead, Risk }

@Composable
fun ParkingSettingsCard(
    state: ParkingSettingsState,
    onAlertsChange: (AlertSettings) -> Unit,
    onRiskChange: (RiskLevel) -> Unit
) {
    val alerts = state.alerts
    val context = LocalContext.current
    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }

    Column {
        Setting(
            "Evening before", SpotFormat.time(alerts.eveningTime), alerts.enabled,
            onClick = { picker = Picker.Time },
            checked = alerts.evening,
            onCheckedChange = { onAlertsChange(alerts.copy(evening = it)) }
        )
        Divider()
        Setting(
            "Before restrictions begin", "${alerts.leadMinutes} minutes before", alerts.enabled,
            onClick = { picker = Picker.Lead },
            checked = alerts.soon,
            onCheckedChange = { onAlertsChange(alerts.copy(soon = it)) }
        )
        Divider()
        Setting(
            RISK_TITLE, "${state.risk.label}. ${state.risk.summary}", true,
            onClick = { picker = Picker.Risk }
        )
        if (!state.exactAlerts) {
            Divider()
            Setting(
                "Alerts may not arrive on time", "Enable \"Alarms & reminders\" to ensure precise timing", alerts.enabled,
                onClick = context::openExactAlarmSettings
            )
        }
    }

    val close = { picker = null }
    when (picker) {
        Picker.Time -> TimeDialog(alerts.eveningTime, close) { onAlertsChange(alerts.copy(eveningTime = it)) }
        Picker.Lead -> ChoiceDialog(
            "Before restrictions begin", LEAD_MINUTES, alerts.leadMinutes, { "$it minutes" }, close
        ) { onAlertsChange(alerts.copy(leadMinutes = it)) }
        Picker.Risk -> ChoiceDialog(
            RISK_TITLE, RiskLevel.entries, state.risk, RiskLevel::label, close, { it.summary to it.finePrint }, onRiskChange
        )
        null -> Unit
    }
}

@Composable
private fun Divider() =
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun Setting(
    title: String,
    value: String,
    enabled: Boolean,
    onClick: () -> Unit,
    checked: Boolean = false,
    onCheckedChange: ((Boolean) -> Unit)? = null
) {
    val alpha = if (enabled) 1f else 0.38f
    ListItem(
        headlineContent = { Text(title, color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha)) },
        supportingContent = { Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha)) },
        trailingContent = onCheckedChange?.let {
            { Switch(checked, it, enabled = enabled) }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick)
    )
}

@Composable
private fun <T> ChoiceDialog(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onClose: () -> Unit,
    explain: (T) -> Pair<String, String>? = { null },
    onPick: (T) -> Unit
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { option ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(option == selected, role = Role.RadioButton) {
                                onPick(option)
                                onClose()
                            }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(option == selected, onClick = null)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val ink = MaterialTheme.colorScheme.onSurface
                            Text(label(option), style = MaterialTheme.typography.titleMedium, color = ink)
                            explain(option)?.let { (plain, technical) ->
                                Text(plain, style = MaterialTheme.typography.bodyMedium, color = ink)
                                Text(
                                    technical,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(time: LocalTime, onClose: () -> Unit, onPick: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(time.hour, time.minute, is24Hour = false)
    AlertDialog(
        onDismissRequest = onClose,
        text = { TimePicker(state) },
        confirmButton = {
            TextButton(
                onClick = {
                    onPick(LocalTime.of(state.hour, state.minute))
                    onClose()
                }
            ) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}
