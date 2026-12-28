package com.aurox.gotham.presentation.parking

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurox.gotham.domain.model.BlockFace
import com.aurox.gotham.domain.model.Cleaning
import com.aurox.gotham.domain.model.CleaningRule
import com.aurox.gotham.domain.model.DayHistory
import com.aurox.gotham.domain.parking.TicketHistogram
import com.aurox.gotham.presentation.theme.BlueAccent
import com.aurox.gotham.presentation.theme.GoldenYellow
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
private val DATE = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)
private const val MIN_TICKETS = 10

@Composable
fun ParkingScreen(viewModel: ParkingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (state.draft == null) viewModel.refresh()
    }
    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) viewModel.findSpot() else viewModel.locationDenied()
    }
    val park = {
        permissions.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "PARKING",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 2.sp),
            color = GoldenYellow
        )
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        val draft = state.draft
        val spot = state.spot
        when {
            state.loading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            draft != null -> Confirm(draft, viewModel::save, viewModel::cancelDraft)
            spot == null -> {
                Text("Where did you park?", style = MaterialTheme.typography.headlineSmall)
                Text("Save your spot to get a reminder before street cleaning.")
                Button(onClick = park, modifier = Modifier.fillMaxWidth()) { Text("I parked here") }
                ManualEntry(viewModel::findAddress)
            }
            else -> {
                Text(
                    "${spot.location.houseNumber} ${spot.location.street} · ${sideName(spot.blockFace.side)} side",
                    style = MaterialTheme.typography.titleMedium
                )
                spot.blockFace.rules.forEach {
                    Text(describe(it), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                NextCard(state)
                if (!state.exactAlerts) ExactAlertPrompt()
                Button(onClick = viewModel::clear, modifier = Modifier.fillMaxWidth()) { Text("I moved my car") }
                OutlinedButton(onClick = park, modifier = Modifier.fillMaxWidth()) { Text("Update my spot") }
                ManualEntry(viewModel::findAddress)
            }
        }
    }
}

@Composable
private fun ManualEntry(onSubmit: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    var address by rememberSaveable { mutableStateOf("") }
    if (!open) {
        TextButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) { Text("Enter address manually") }
        return
    }
    val submit = { if (address.isNotBlank()) onSubmit(address) }
    OutlinedTextField(
        value = address,
        onValueChange = { address = it },
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Address") },
        placeholder = { Text("1 Centre St, Manhattan") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { submit() })
    )
    OutlinedButton(onClick = submit, enabled = address.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
        Text("Find address")
    }
}

@Composable
private fun Confirm(draft: Draft, onSave: (String, String, BlockFace) -> Unit, onCancel: () -> Unit) {
    var houseNumber by rememberSaveable { mutableStateOf(draft.location.houseNumber) }
    var street by rememberSaveable { mutableStateOf(draft.location.street) }
    var selected by remember { mutableStateOf<BlockFace?>(null) }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(houseNumber, { houseNumber = it }, Modifier.width(110.dp), label = { Text("Number") })
        OutlinedTextField(street, { street = it }, Modifier.weight(1f), label = { Text("Street") })
    }
    Text("Which side are you on?")
    draft.choices.forEach { choice ->
        Row(
            modifier = Modifier.fillMaxWidth().clickable { selected = choice },
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = selected == choice, onClick = { selected = choice })
            Column(Modifier.padding(vertical = 8.dp)) {
                Text("${choice.street} · ${sideName(choice.side)} side", fontWeight = FontWeight.Medium)
                Text(
                    "${choice.fromStreet} to ${choice.toStreet}\n" + choice.rules.joinToString("\n", transform = ::describe),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    Button(
        onClick = { selected?.let { onSave(houseNumber, street, it) } },
        enabled = selected != null && houseNumber.isNotBlank() && street.isNotBlank(),
        modifier = Modifier.fillMaxWidth()
    ) { Text("Save spot") }
    OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
}

@Composable
private fun NextCard(state: ParkingState) {
    val cleaning = state.cleaning ?: return
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            state.skipped.forEach {
                Text("No need to move ${it.format(DATE)}: cleaning suspended")
            }
            val now = LocalDateTime.now()
            val underWay = cleaning.start <= now
            Text(if (underWay) "MOVE NOW" else "MOVE BY", color = GoldenYellow, fontWeight = FontWeight.Bold)
            Text(
                if (underWay) "Cleaning until ${cleaning.end.format(TIME)}"
                else "${cleaning.start.format(DATE)} · ${cleaning.start.format(TIME)}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            History(state.history, state.historyFailed, cleaning)
        }
    }
}

@Composable
private fun History(history: List<DayHistory>?, failed: Boolean, cleaning: Cleaning) {
    Spacer(Modifier.height(8.dp))
    if (failed) return Text("Couldn't load ticket history.")
    if (history == null) return Text("Loading ticket history…")
    if (history.isEmpty()) return

    val nextDay = history.indexOfFirst { it.day == cleaning.start.dayOfWeek }.coerceAtLeast(0)
    var tab by remember(history) { mutableIntStateOf(nextDay) }
    var picked by remember(history, tab) { mutableStateOf<Int?>(null) }
    val day = history[tab]

    ScrollableTabRow(selectedTabIndex = tab, edgePadding = 0.dp, containerColor = MaterialTheme.colorScheme.surface) {
        history.forEachIndexed { index, item ->
            Tab(
                selected = index == tab,
                onClick = { tab = index },
                text = { Text(item.day.getDisplayName(TextStyle.SHORT, Locale.US)) }
            )
        }
    }
    if (day.tickets < MIN_TICKETS) {
        Text("Not enough history to estimate (${day.tickets} tickets)")
        return
    }

    val rule = cleaning.rule
    val length = TicketHistogram.windowMinutes(rule)
    fun edge(bin: Int): LocalTime = rule.start.plusMinutes(bin * length / TicketHistogram.BINS)
    val peak = day.bins.indices.maxBy { day.bins[it] }

    Row(Modifier.fillMaxWidth().height(96.dp), verticalAlignment = Alignment.Bottom) {
        day.bins.forEachIndexed { index, count ->
            val label = "${edge(index).format(TIME)}: $count tickets"
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable { picked = index }
                    .semantics { contentDescription = label }
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(count.toFloat() / day.bins[peak])
                        .background(
                            if (index == (picked ?: peak)) GoldenYellow else BlueAccent,
                            RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                        )
                )
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        listOf(rule.start, rule.end).forEach {
            Text(it.format(TIME), style = MaterialTheme.typography.labelSmall)
        }
    }
    val shown = picked ?: peak
    Text(
        (if (picked == null) "Tickets peak " else "") +
            "${edge(shown).format(TIME)} – ${edge(shown + 1).format(TIME)}" +
            (picked?.let { ": ${day.bins[it]} of ${day.tickets}" } ?: ""),
        fontWeight = FontWeight.Medium
    )
    Text(
        "${day.tickets} alternate side tickets over ${day.dates} days on this block. No time slot is safe.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun ExactAlertPrompt() {
    val context = LocalContext.current
    Text("Alerts may arrive late until you allow exact alarms.", color = MaterialTheme.colorScheme.error)
    OutlinedButton(
        onClick = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.startActivity(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                )
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) { Text("Allow on-time alerts") }
}

private fun sideName(side: String) = when (side) {
    "N" -> "North"
    "S" -> "South"
    "E" -> "East"
    "W" -> "West"
    else -> side
}

private fun describe(rule: CleaningRule) =
    rule.days.sorted().joinToString(" ") { it.getDisplayName(TextStyle.SHORT, Locale.US) } +
        " · ${rule.start.format(TIME)} – ${rule.end.format(TIME)}"
