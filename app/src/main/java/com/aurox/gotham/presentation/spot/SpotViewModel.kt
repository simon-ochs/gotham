package com.aurox.gotham.presentation.spot

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurox.gotham.domain.model.SpotStatus
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.VehicleRepository
import com.aurox.gotham.domain.usecase.parking.ObserveSpotStatusUseCase
import com.aurox.gotham.presentation.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SpotState(
    val loading: Boolean = true,
    val vehicleName: String = "",
    val status: SpotStatus? = null,
    val exactAlerts: Boolean = true
)

@HiltViewModel
class SpotViewModel @Inject constructor(
    observeSpotStatus: ObserveSpotStatusUseCase,
    vehicles: VehicleRepository,
    private val spots: ParkedSpotRepository,
    private val alerts: AlertScheduler,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val vehicleId: Long = checkNotNull(savedStateHandle[Screen.Spot.ARG_VEHICLE_ID])
    private val exactAlerts = MutableStateFlow(alerts.canBeExact)

    val state = combine(
        observeSpotStatus(),
        vehicles.observeVehicleById(vehicleId),
        exactAlerts
    ) { statuses, vehicle, exact ->
        SpotState(false, vehicle?.displayName.orEmpty(), statuses[vehicleId], exact)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SpotState())

    fun checkExactAlerts() {
        exactAlerts.value = alerts.canBeExact
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            spots.delete(vehicleId)
            alerts.reschedule()
            onDeleted()
        }
    }
}
