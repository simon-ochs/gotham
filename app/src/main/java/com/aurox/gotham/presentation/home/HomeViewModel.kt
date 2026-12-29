package com.aurox.gotham.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurox.gotham.domain.model.Vehicle
import com.aurox.gotham.domain.model.SpotStatus
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.repository.SuspensionRepository
import com.aurox.gotham.domain.usecase.parking.CheckSameDaySuspensionUseCase
import com.aurox.gotham.domain.usecase.parking.ObserveSpotStatusUseCase
import com.aurox.gotham.domain.usecase.sync.RefreshTicketsUseCase
import com.aurox.gotham.domain.usecase.ticket.GetUnseenTicketCountUseCase
import com.aurox.gotham.domain.usecase.vehicle.DeleteVehicleUseCase
import com.aurox.gotham.domain.usecase.vehicle.GetVehiclesWithTicketSummaryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getVehiclesWithTicketSummaryUseCase: GetVehiclesWithTicketSummaryUseCase,
    private val getUnseenTicketCountUseCase: GetUnseenTicketCountUseCase,
    private val refreshTicketsUseCase: RefreshTicketsUseCase,
    private val deleteVehicleUseCase: DeleteVehicleUseCase,
    observeSpotStatus: ObserveSpotStatusUseCase,
    private val suspensions: SuspensionRepository,
    private val checkSuspension: CheckSameDaySuspensionUseCase,
    private val alerts: AlertScheduler
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    /** Null until loaded, so a card never offers to save a spot that already exists. */
    val spots: StateFlow<Map<Long, SpotStatus>?> = observeSpotStatus()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        loadData()
        viewModelScope.launch {
            alerts.reschedule()
            suspensions.refresh()
            checkSuspension()
            alerts.reschedule()
        }
    }

    private fun loadData() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }

            combine(
                getVehiclesWithTicketSummaryUseCase(),
                getUnseenTicketCountUseCase()
            ) { vehicleSummaries, unseenCount ->
                val totalBalance = vehicleSummaries.sumOf { it.amountDue }
                HomeState(
                    vehicles = vehicleSummaries,
                    totalBalanceDue = totalBalance,
                    unseenTicketCount = unseenCount,
                    isLoading = false
                )
            }
            .catch { e ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "Failed to load data"
                    )
                }
            }
            .collect { newState ->
                _state.value = newState
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true) }
            refreshTicketsUseCase()
            _state.update { it.copy(isRefreshing = false) }
        }
    }

    fun deleteVehicle(vehicle: Vehicle) {
        viewModelScope.launch {
            try {
                deleteVehicleUseCase(vehicle.id)
            } catch (e: Exception) {
                _state.update {
                    it.copy(error = e.message ?: "Failed to delete vehicle")
                }
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }
}
