package com.aurox.gotham.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurox.gotham.domain.model.AlertSettings
import com.aurox.gotham.domain.model.RiskLevel
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.repository.ParkingSettingsRepository
import com.aurox.gotham.domain.repository.VehicleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ParkingSettingsState(
    val alerts: AlertSettings = AlertSettings(),
    val risk: RiskLevel = RiskLevel.FIVE,
    val exactAlerts: Boolean = true
)

@HiltViewModel
class ParkingSettingsViewModel @Inject constructor(
    private val settings: ParkingSettingsRepository,
    private val scheduler: AlertScheduler,
    vehicles: VehicleRepository
) : ViewModel() {
    private val exactAlerts = MutableStateFlow(scheduler.canBeExact)

    val vehicle = vehicles.vehicle.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val state = combine(settings.alerts, settings.riskLevel, exactAlerts, ::ParkingSettingsState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ParkingSettingsState())

    fun setAlerts(alerts: AlertSettings) {
        viewModelScope.launch {
            settings.setAlerts(alerts)
            scheduler.reschedule()
        }
    }

    fun setRisk(level: RiskLevel) {
        viewModelScope.launch { settings.setRiskLevel(level) }
    }

    fun checkExactAlerts() {
        exactAlerts.value = scheduler.canBeExact
    }

    /** Call after the switch for all notifications changes. */
    fun reschedule() {
        viewModelScope.launch { scheduler.reschedule() }
    }
}
