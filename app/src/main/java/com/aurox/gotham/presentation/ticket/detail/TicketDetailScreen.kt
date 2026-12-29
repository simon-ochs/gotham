package com.aurox.gotham.presentation.ticket.detail

import android.util.Base64
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurox.gotham.R
import com.aurox.gotham.domain.model.LocationStatus
import com.aurox.gotham.presentation.components.AmountOwed
import com.aurox.gotham.presentation.components.GothamTopBar
import com.aurox.gotham.presentation.components.PrimaryButton
import com.aurox.gotham.presentation.components.SecondaryButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TicketDetailScreen(
    onBack: () -> Unit,
    onViewOnMap: (String) -> Unit,
    viewModel: TicketDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

    Scaffold(
        topBar = {
            GothamTopBar(title = "Ticket details", onBack = onBack)
        }
    ) { paddingValues ->
        state.ticket?.let { ticket ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(ticket.formattedViolation, style = MaterialTheme.typography.headlineMedium)
                AmountOwed(stringResource(R.string.ticket_amount_due), ticket.effectiveAmountDue)
                if (ticket.isPaidOverride) {
                    Text(
                        stringResource(R.string.ticket_user_marked_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column {
                    DetailRow(stringResource(R.string.ticket_fine_amount), ticket.formattedFineAmount)
                    DetailRow(stringResource(R.string.ticket_date), ticket.formattedIssueDate)
                    DetailRow(stringResource(R.string.ticket_time), ticket.formattedIssueTime)
                    (ticket.violationLocation ?: ticket.address)?.let {
                        DetailRow(stringResource(R.string.ticket_location), it)
                    }
                    DetailRow(stringResource(R.string.vehicle_license_plate), "${ticket.plate} ${ticket.state}")
                    DetailRow(stringResource(R.string.ticket_summons_number), ticket.summonsNumber)
                    ticket.adjudicationStatus?.let {
                        DetailRow(stringResource(R.string.ticket_adjudication_status), it)
                    }
                }

                if (ticket.amountDue > 0.0 || ticket.isPaidOverride) {
                    PrimaryButton(onClick = viewModel::togglePaidOverride) {
                        Text(
                            stringResource(
                                if (ticket.isPaidOverride) R.string.ticket_undo_mark_paid_local
                                else R.string.ticket_mark_paid_local
                            )
                        )
                    }
                }

                if (ticket.locationStatus == LocationStatus.RESOLVED &&
                    ticket.latitude != null && ticket.longitude != null
                ) {
                    SecondaryButton(onClick = { onViewOnMap(ticket.summonsNumber) }) {
                        Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                        Text(stringResource(R.string.ticket_view_on_map))
                    }
                }

                SecondaryButton(onClick = { uriHandler.openUri(buildSummonsUrl(ticket.summonsNumber)) }) {
                    Icon(
                        Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(stringResource(R.string.ticket_view_summons))
                }
            }
        }
    }
}

private fun buildSummonsUrl(summonsNumber: String): String {
    val encoded = summonsNumber.toByteArray()
        .let { Base64.encodeToString(it, Base64.NO_WRAP) }
        .toByteArray()
        .let { Base64.encodeToString(it, Base64.NO_WRAP) }
        .toByteArray()
        .let { Base64.encodeToString(it, Base64.NO_WRAP) }
    return "https://nycserv.nyc.gov/NYCServWeb/ShowImage?searchID=$encoded&locationName=_____________________"
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, Modifier.weight(1f), textAlign = TextAlign.End, style = MaterialTheme.typography.titleMedium)
    }
    HorizontalDivider()
}
