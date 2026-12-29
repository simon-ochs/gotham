package com.aurox.gotham.presentation.ticket.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurox.gotham.R
import com.aurox.gotham.domain.model.Ticket
import com.aurox.gotham.presentation.components.AmountOwed
import com.aurox.gotham.presentation.components.GothamTopBar
import com.aurox.gotham.presentation.map.TicketMap
import com.aurox.gotham.presentation.theme.Envelope
import com.aurox.gotham.util.Constants.PAYABLE_TICKET_AGE_DAYS
import java.time.LocalDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TicketListScreen(
    onTicketClick: (String) -> Unit,
    viewModel: TicketListViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val pullToRefreshState = rememberPullToRefreshState()
    var showFilterSheet by remember { mutableStateOf(false) }
    val hasActiveFilters = state.selectedTypeFilter != TicketTypeFilter.ALL ||
                           state.selectedStatusFilter != TicketStatusFilter.ALL

    DisposableEffect(Unit) {
        onDispose {
            viewModel.markAllAsSeen()
        }
    }

    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    LaunchedEffect(pullToRefreshState.isRefreshing) {
        if (pullToRefreshState.isRefreshing) {
            viewModel.refresh()
        }
    }

    LaunchedEffect(state.isRefreshing) {
        if (!state.isRefreshing) {
            pullToRefreshState.endRefresh()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            GothamTopBar(
                title = stringResource(R.string.nav_tickets),
                actions = {
                    val isMap = state.viewMode == TicketViewMode.MAP
                    IconButton(onClick = viewModel::onToggleViewMode) {
                        Icon(
                            if (isMap) Icons.AutoMirrored.Filled.ViewList else Icons.Default.Map,
                            contentDescription = stringResource(if (isMap) R.string.list_view else R.string.map_title),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { showFilterSheet = true }) {
                        Icon(
                            Icons.Default.FilterList,
                            contentDescription = "Filter",
                            tint = if (hasActiveFilters) Envelope else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = viewModel::refresh) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        if (state.viewMode == TicketViewMode.MAP) {
            TicketMap(
                tickets = state.tickets,
                focusSummons = state.focusSummons,
                onTicketClick = onTicketClick,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
        } else Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .nestedScroll(pullToRefreshState.nestedScrollConnection)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp)
            ) {
                item {
                    AmountOwed(stringResource(R.string.ticket_total_owed), state.totalAmountOwed, Modifier.padding(bottom = 12.dp))
                }

                if (state.tickets.isEmpty()) {
                    item {
                        EmptyTickets()
                    }
                } else {
                    items(state.tickets, key = { it.summonsNumber }) { ticket ->
                        TicketRow(
                            ticket = ticket,
                            onClick = { onTicketClick(ticket.summonsNumber) }
                        )
                    }
                    if (state.selectedStatusFilter == TicketStatusFilter.UNPAID &&
                        (state.hiddenOlderUnresolvedCount > 0 || state.showOlderUnresolved)
                    ) {
                        item {
                            ShowOlderResolvedToggle(
                                hiddenCount = state.hiddenOlderUnresolvedCount,
                                showOlder = state.showOlderUnresolved,
                                onToggle = viewModel::onToggleShowOlderResolved
                            )
                        }
                    }
                }
            }

            PullToRefreshContainer(
                state = pullToRefreshState,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Type",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TicketTypeFilter.entries.forEachIndexed { index, filter ->
                        SegmentedButton(
                            selected = state.selectedTypeFilter == filter,
                            onClick = { viewModel.onTypeFilterChanged(filter) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = TicketTypeFilter.entries.size,
                                baseShape = MaterialTheme.shapes.medium
                            )
                        ) {
                            Text(filter.displayName)
                        }
                    }
                }

                Text(
                    text = "Status",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TicketStatusFilter.entries.forEachIndexed { index, filter ->
                        SegmentedButton(
                            selected = state.selectedStatusFilter == filter,
                            onClick = { viewModel.onStatusFilterChanged(filter) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = TicketStatusFilter.entries.size,
                                baseShape = MaterialTheme.shapes.medium
                            )
                        ) {
                            Text(filter.displayName)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TicketRow(ticket: Ticket, onClick: () -> Unit) {
    val type = MaterialTheme.typography
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val threshold = LocalDateTime.now().minusDays(PAYABLE_TICKET_AGE_DAYS)
    val isNew = ticket.isNew && ticket.effectiveAmountDue > 0 && ticket.issueDateTime.isAfter(threshold)

    Column(Modifier.clickable(onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(ticket.formattedViolation, style = type.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(ticket.formattedIssueDate, style = type.bodyMedium, color = muted)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    ticket.formattedFineAmount,
                    style = type.titleMedium,
                    color = if (ticket.isPaid) muted else Envelope
                )
                when {
                    ticket.isPaidOverride -> Text(stringResource(R.string.ticket_paid_user_marked), style = type.labelMedium, color = muted)
                    ticket.isPaid -> Text(stringResource(R.string.ticket_paid), style = type.labelMedium, color = muted)
                    isNew -> Badge(containerColor = Envelope, contentColor = MaterialTheme.colorScheme.onPrimary) {
                        Text(stringResource(R.string.ticket_new_badge), Modifier.padding(horizontal = 4.dp))
                    }
                }
            }
        }
        HorizontalDivider()
    }
}

@Composable
private fun EmptyTickets() {
    Column(Modifier.padding(top = 20.dp)) {
        Text(stringResource(R.string.ticket_empty_state), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(R.string.ticket_empty_state_description),
            Modifier.padding(top = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ShowOlderResolvedToggle(hiddenCount: Int, showOlder: Boolean, onToggle: () -> Unit) {
    TextButton(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = if (showOlder) {
                "Hide older unresolved tickets"
            } else {
                "Show $hiddenCount older unresolved ($PAYABLE_TICKET_AGE_DAYS+ days)"
            },
            style = MaterialTheme.typography.labelLarge
        )
    }
}
