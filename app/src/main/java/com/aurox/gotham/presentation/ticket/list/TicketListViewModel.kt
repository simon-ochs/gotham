package com.aurox.gotham.presentation.ticket.list

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurox.gotham.domain.model.Ticket
import com.aurox.gotham.domain.model.ViolationType
import com.aurox.gotham.domain.usecase.sync.CheckForNewTicketsUseCase
import com.aurox.gotham.domain.usecase.ticket.GetTicketsUseCase
import com.aurox.gotham.domain.usecase.ticket.GetUnseenTicketCountUseCase
import com.aurox.gotham.domain.usecase.ticket.MarkAllTicketsAsSeenUseCase
import com.aurox.gotham.domain.util.Result
import com.aurox.gotham.presentation.navigation.Screen
import com.aurox.gotham.util.Constants.PAYABLE_TICKET_AGE_DAYS
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class TicketListViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getTicketsUseCase: GetTicketsUseCase,
    private val getUnseenTicketCountUseCase: GetUnseenTicketCountUseCase,
    private val markAllTicketsAsSeenUseCase: MarkAllTicketsAsSeenUseCase,
    private val checkForNewTicketsUseCase: CheckForNewTicketsUseCase
) : ViewModel() {

    private val initialStatusFilter: TicketStatusFilter = savedStateHandle.get<String>(Screen.TicketList.ARG_STATUS_FILTER)
        ?.let { filterName -> TicketStatusFilter.entries.find { it.name == filterName } }
        ?: TicketStatusFilter.ALL

    private val initialViewMode: TicketViewMode =
        if (savedStateHandle.get<String>(Screen.TicketList.ARG_VIEW_MODE) == TicketViewMode.MAP.name) {
            TicketViewMode.MAP
        } else {
            TicketViewMode.LIST
        }

    private val _state = MutableStateFlow(
        TicketListState(
            selectedStatusFilter = initialStatusFilter,
            viewMode = initialViewMode,
            focusSummons = savedStateHandle.get<String>(Screen.TicketList.ARG_FOCUS)
        )
    )
    val state: StateFlow<TicketListState> = _state.asStateFlow()

    private var allTickets: List<Ticket> = emptyList()

    init {
        observeTickets()
    }

    private fun observeTickets() {
        viewModelScope.launch {
            combine(
                getTicketsUseCase(),
                getUnseenTicketCountUseCase()
            ) { tickets, unseenCount ->
                Pair(tickets, unseenCount)
            }.collect { (tickets, unseenCount) ->
                allTickets = tickets
                _state.update {
                    it.copy(
                        tickets = applyFilters(
                            tickets,
                            it.selectedTypeFilter,
                            it.selectedStatusFilter,
                            it.showOlderUnresolved
                        ),
                        unseenCount = unseenCount,
                        isLoading = false,
                        totalAmountOwed = calculateTotalAmountOwed(tickets, it.showOlderUnresolved),
                        hiddenOlderUnresolvedCount = countHiddenOlderUnresolved(tickets, it.selectedTypeFilter)
                    )
                }
            }
        }
    }

    fun onTypeFilterChanged(filter: TicketTypeFilter) {
        _state.update {
            it.copy(
                selectedTypeFilter = filter,
                tickets = applyFilters(allTickets, filter, it.selectedStatusFilter, it.showOlderUnresolved),
                hiddenOlderUnresolvedCount = countHiddenOlderUnresolved(allTickets, filter)
            )
        }
    }

    fun onStatusFilterChanged(filter: TicketStatusFilter) {
        _state.update {
            it.copy(
                selectedStatusFilter = filter,
                showOlderUnresolved = false,
                tickets = applyFilters(allTickets, it.selectedTypeFilter, filter, false)
            )
        }
    }

    fun onToggleViewMode() {
        _state.update {
            it.copy(
                viewMode = if (it.viewMode == TicketViewMode.LIST) TicketViewMode.MAP else TicketViewMode.LIST,
                focusSummons = null
            )
        }
    }

    fun onToggleShowOlderResolved() {
        val newValue = !_state.value.showOlderUnresolved
        _state.update {
            it.copy(
                showOlderUnresolved = newValue,
                tickets = applyFilters(allTickets, it.selectedTypeFilter, it.selectedStatusFilter, newValue),
                totalAmountOwed = calculateTotalAmountOwed(allTickets, newValue)
            )
        }
    }

    private fun applyFilters(
        tickets: List<Ticket>,
        typeFilter: TicketTypeFilter,
        statusFilter: TicketStatusFilter,
        showOlderUnresolved: Boolean
    ): List<Ticket> {
        val threshold = LocalDateTime.now().minusDays(PAYABLE_TICKET_AGE_DAYS)

        return tickets
            .filter { ticket ->
                when (typeFilter) {
                    TicketTypeFilter.ALL -> true
                    TicketTypeFilter.CAMERA -> ViolationType.fromCode(ticket.violation).isCamera()
                    TicketTypeFilter.PARKING -> !ViolationType.fromCode(ticket.violation).isCamera()
                }
            }
            .filter { ticket ->
                when (statusFilter) {
                    TicketStatusFilter.ALL -> true
                    TicketStatusFilter.PAID -> ticket.isPaid
                    TicketStatusFilter.UNPAID -> !ticket.isPaid
                }
            }
            .filter { ticket ->
                if (statusFilter == TicketStatusFilter.UNPAID && !showOlderUnresolved) {
                    ticket.issueDateTime.isAfter(threshold)
                } else {
                    true
                }
            }
    }

    private fun countHiddenOlderUnresolved(tickets: List<Ticket>, typeFilter: TicketTypeFilter): Int {
        val threshold = LocalDateTime.now().minusDays(PAYABLE_TICKET_AGE_DAYS)

        return tickets.count { ticket ->
            !ticket.isPaid &&
                ticket.issueDateTime.isBefore(threshold) &&
                when (typeFilter) {
                    TicketTypeFilter.ALL -> true
                    TicketTypeFilter.CAMERA -> ViolationType.fromCode(ticket.violation).isCamera()
                    TicketTypeFilter.PARKING -> !ViolationType.fromCode(ticket.violation).isCamera()
                }
        }
    }

    private fun calculateTotalAmountOwed(tickets: List<Ticket>, showOlderUnresolved: Boolean): Double {
        val threshold = LocalDateTime.now().minusDays(PAYABLE_TICKET_AGE_DAYS)

        return tickets
            .filter { !it.isPaid }
            .filter { ticket ->
                if (showOlderUnresolved) true else ticket.issueDateTime.isAfter(threshold)
            }
            .sumOf { it.effectiveAmountDue }
    }

    fun refresh(markAsSeen: Boolean = true) {
        viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true, error = null) }
            if (markAsSeen) {
                markAllTicketsAsSeenUseCase()
            }

            when (val result = checkForNewTicketsUseCase()) {
                is Result.Success -> {
                    _state.update {
                        it.copy(
                            isRefreshing = false,
                            error = null
                        )
                    }
                }
                is Result.Error -> {
                    _state.update {
                        it.copy(
                            isRefreshing = false,
                            error = result.message ?: result.error.toUserMessage()
                        )
                    }
                }
                is Result.Loading -> { }
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    fun markAllAsSeen() {
        viewModelScope.launch {
            markAllTicketsAsSeenUseCase()
        }
    }
}
