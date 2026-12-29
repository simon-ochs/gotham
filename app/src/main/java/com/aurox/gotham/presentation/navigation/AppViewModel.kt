package com.aurox.gotham.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurox.gotham.domain.repository.VehicleRepository
import com.aurox.gotham.domain.usecase.ticket.GetUnseenTicketCountUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    vehicles: VehicleRepository,
    getUnseenTicketCount: GetUnseenTicketCountUseCase
) : ViewModel() {

    /** Whether there was a vehicle at launch, or null until known. It only picks the first screen. */
    val hadVehicle: StateFlow<Boolean?> = vehicles.vehicle
        .take(1)
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val unseenTickets: StateFlow<Int> = getUnseenTicketCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
}
