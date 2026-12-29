package com.aurox.gotham.presentation.spot

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurox.gotham.domain.model.DayHistory
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.RiskLevel
import com.aurox.gotham.domain.model.SpotStatus
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.parking.TicketWindows
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.ParkingSettingsRepository
import com.aurox.gotham.domain.repository.VehicleRepository
import com.aurox.gotham.domain.usecase.parking.ObserveSpotStatusUseCase
import com.aurox.gotham.domain.usecase.parking.RefreshTicketHistoryUseCase
import com.aurox.gotham.presentation.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SpotState(
    val loading: Boolean = true,
    val vehicleName: String = "",
    val status: SpotStatus? = null,
    val offerExactAlerts: Boolean = false,
    val history: List<DayHistory> = emptyList(),
    val risk: RiskLevel = RiskLevel.FIVE,
    val historyFailed: Boolean = false
)

@HiltViewModel
class SpotViewModel @Inject constructor(
    observeSpotStatus: ObserveSpotStatusUseCase,
    vehicles: VehicleRepository,
    private val spots: ParkedSpotRepository,
    private val alerts: AlertScheduler,
    private val refreshHistory: RefreshTicketHistoryUseCase,
    private val settings: ParkingSettingsRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val vehicleId: Long = checkNotNull(savedStateHandle[Screen.Spot.ARG_VEHICLE_ID])
    private val exactAlerts = MutableStateFlow(alerts.canBeExact)
    private val historyFailed = MutableStateFlow(false)

    val state = combine(
        observeSpotStatus(),
        vehicles.observeVehicleById(vehicleId),
        combine(exactAlerts, settings.exactAlertsDeclined) { exact, declined -> !exact && !declined },
        settings.riskLevel,
        historyFailed
    ) { statuses, vehicle, offerExact, risk, failed ->
        val status = statuses[vehicleId]
        val history = status?.spot?.let { TicketWindows.history(it.blockFace.rules, it.ticketTimes) }.orEmpty()
        SpotState(false, vehicle?.displayName.orEmpty(), status, offerExact, history, risk, failed)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SpotState())

    init {
        viewModelScope.launch {
            spots.spots.map { all -> all.find { it.vehicleId == vehicleId } }
                .distinctUntilChangedBy { it?.address }
                .collectLatest { spot -> if (spot != null) loadHistory(spot) }
        }
    }

    private suspend fun loadHistory(spot: ParkedSpot) {
        historyFailed.value = false
        try {
            refreshHistory(spot)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            historyFailed.value = true
        }
    }

    fun setRisk(level: RiskLevel) {
        viewModelScope.launch { settings.setRiskLevel(level) }
    }

    fun checkExactAlerts() {
        exactAlerts.value = alerts.canBeExact
    }

    fun declineExactAlerts() {
        viewModelScope.launch { settings.declineExactAlerts() }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            spots.delete(vehicleId)
            alerts.reschedule()
            onDeleted()
        }
    }
}
