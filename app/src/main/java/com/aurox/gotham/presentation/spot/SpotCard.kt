package com.aurox.gotham.presentation.spot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aurox.gotham.domain.model.DayHistory
import com.aurox.gotham.domain.model.RiskLevel
import com.aurox.gotham.domain.model.SpotStatus

/** The next posted window and when its tickets are usually written. The rest is in [SpotDetailsSheet]. */
@Composable
fun SpotCard(
    status: SpotStatus,
    history: List<DayHistory>,
    risk: RiskLevel,
    failed: Boolean,
    onDetails: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                SpotFormat.answer(status),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            SpotFormat.begins(status)?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            status.suspended.forEach { Text("${it.date.format(SpotFormat.DATE)} is suspended${it.reason?.let { reason -> " for $reason" }.orEmpty()}") }
            status.window?.let { window ->
                history.find { it.rule == window.rule && it.day == window.start.dayOfWeek }?.let {
                    Text(SpotFormat.ticketTimes(status.spot, it, risk, failed))
                    TicketChart(it, risk, detailed = false)
                }
            }
            TextButton(onClick = onDetails, modifier = Modifier.align(Alignment.End)) { Text("Details") }
        }
    }
}
