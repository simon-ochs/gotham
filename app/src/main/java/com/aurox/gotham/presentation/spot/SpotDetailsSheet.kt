package com.aurox.gotham.presentation.spot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aurox.gotham.domain.model.DayHistory
import com.aurox.gotham.domain.model.RiskLevel
import com.aurox.gotham.domain.model.SpotStatus
import com.aurox.gotham.domain.parking.TicketWindows
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotDetailsSheet(
    status: SpotStatus,
    history: List<DayHistory>,
    risk: RiskLevel,
    failed: Boolean,
    onRiskChange: (RiskLevel) -> Unit,
    onDismiss: () -> Unit
) {
    if (history.isEmpty()) return
    val next = history.indexOfFirst {
        it.rule == status.window?.rule && it.day == status.window.start.dayOfWeek
    }.coerceAtLeast(0)
    var picked by rememberSaveable { mutableIntStateOf(next) }
    val shown = history[picked.coerceIn(history.indices)]

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (history.size > 1) DayTabs(history, picked) { picked = it }
            Text(
                SpotFormat.ticketTimes(status.spot, shown, risk, failed),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                "Posted ${SpotFormat.hours(shown.rule.start, shown.rule.end)}",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (TicketWindows.find(shown, risk) != null) {
                TicketChart(shown, risk, detailed = true)
                RiskPicker(risk, onRiskChange)
                Text(
                    "Based on ${shown.days.size} ticketed days in the past 3 years. Not a guarantee.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RiskPicker(risk: RiskLevel, onRiskChange: (RiskLevel) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Risk at each end", fontWeight = FontWeight.Bold)
        Text(
            "The share of ticketed days when tickets started before this window, and the share when they ended after it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            RiskLevel.entries.forEachIndexed { index, level ->
                SegmentedButton(
                    selected = level == risk,
                    onClick = { onRiskChange(level) },
                    shape = SegmentedButtonDefaults.itemShape(index, RiskLevel.entries.size)
                ) { Text("${level.percent}%") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayTabs(history: List<DayHistory>, picked: Int, onPick: (Int) -> Unit) {
    val tabs: @Composable () -> Unit = {
        history.forEachIndexed { index, day ->
            Tab(
                selected = index == picked,
                onClick = { onPick(index) },
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ) { Text(tabName(day, history), Modifier.padding(vertical = 12.dp)) }
        }
    }
    // Names carry a start time when a day has several windows, which needs more room.
    if (history.distinctBy { it.day }.size == history.size) {
        PrimaryTabRow(picked, containerColor = Color.Transparent, tabs = tabs)
    } else {
        PrimaryScrollableTabRow(picked, containerColor = Color.Transparent, edgePadding = 0.dp, tabs = tabs)
    }
}

private fun tabName(day: DayHistory, all: List<DayHistory>): String {
    val name = day.day.getDisplayName(TextStyle.SHORT, Locale.US)
    return if (all.count { it.day == day.day } > 1) "$name ${SpotFormat.time(day.rule.start)}" else name
}
