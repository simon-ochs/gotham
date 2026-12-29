package com.aurox.gotham.presentation.vehicle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurox.gotham.data.worker.WorkManagerScheduler
import com.aurox.gotham.domain.model.UsState
import com.aurox.gotham.domain.repository.VehicleRepository
import com.aurox.gotham.domain.usecase.sync.CheckForNewTicketsUseCase
import com.aurox.gotham.domain.usecase.vehicle.SaveVehicleUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VehicleState(
    val isFirst: Boolean = false,
    val licensePlate: String = "",
    val state: UsState = UsState.NY,
    val busy: Boolean = true,
    val saved: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class VehicleViewModel @Inject constructor(
    private val vehicles: VehicleRepository,
    private val saveVehicle: SaveVehicleUseCase,
    private val checkForNewTickets: CheckForNewTicketsUseCase,
    private val workManagerScheduler: WorkManagerScheduler
) : ViewModel() {
    private val _state = MutableStateFlow(VehicleState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val vehicle = vehicles.vehicle.first()
            _state.value = if (vehicle == null) VehicleState(isFirst = true, busy = false)
            else VehicleState(licensePlate = vehicle.licensePlate, state = vehicle.state, busy = false)
        }
    }

    fun setPlate(plate: String) = _state.update { it.copy(licensePlate = plate.uppercase().trim(), error = null) }

    fun setState(state: UsState) = _state.update { it.copy(state = state) }

    fun save() {
        val form = _state.value
        if (form.busy) return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                saveVehicle(form.licensePlate, form.state)
                if (form.isFirst) {
                    workManagerScheduler.schedulePeriodicTicketCheck()
                    workManagerScheduler.scheduleUnpaidReminder()
                    workManagerScheduler.scheduleDeadlineReminder()
                }
                checkForNewTickets()
                _state.update { it.copy(saved = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, error = e.message ?: "Couldn't save your vehicle. Try again.") }
            }
        }
    }
}
