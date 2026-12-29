package com.aurox.gotham.presentation.spot

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurox.gotham.domain.model.Coordinates
import com.aurox.gotham.domain.model.DayHistory
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.RiskLevel
import com.aurox.gotham.domain.model.SpotStatus
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.parking.LocationProvider
import com.aurox.gotham.domain.parking.TicketWindows
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.ParkingSettingsRepository
import com.aurox.gotham.domain.repository.SuspensionRepository
import com.aurox.gotham.domain.usecase.parking.CheckSameDaySuspensionUseCase
import com.aurox.gotham.domain.usecase.parking.ObserveSpotStatusUseCase
import com.aurox.gotham.domain.usecase.parking.RefreshTicketHistoryUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ParkingState(
    val loading: Boolean = true,
    val status: SpotStatus? = null,
    val offerExactAlerts: Boolean = false,
    val history: List<DayHistory> = emptyList(),
    val risk: RiskLevel = RiskLevel.FIVE,
    val historyFailed: Boolean = false
)

@HiltViewModel
class ParkingViewModel @Inject constructor(
    observeSpotStatus: ObserveSpotStatusUseCase,
    private val spots: ParkedSpotRepository,
    private val alerts: AlertScheduler,
    private val refreshHistory: RefreshTicketHistoryUseCase,
    private val settings: ParkingSettingsRepository,
    private val suspensions: SuspensionRepository,
    private val checkSuspension: CheckSameDaySuspensionUseCase,
    private val location: LocationProvider
) : ViewModel() {
    private val exactAlerts = MutableStateFlow(alerts.canBeExact)
    private val historyFailed = MutableStateFlow(false)
    private val _here = MutableStateFlow<Coordinates?>(null)

    /** Where the user is, once [locate] finds out. */
    val here = _here.asStateFlow()

    val state = combine(
        observeSpotStatus(),
        combine(exactAlerts, settings.exactAlertsDeclined) { exact, declined -> !exact && !declined },
        settings.riskLevel,
        historyFailed
    ) { status, offerExact, risk, failed ->
        val history = status?.spot?.let { TicketWindows.history(it.blockFace.rules, it.ticketTimes) }.orEmpty()
        ParkingState(false, status, offerExact, history, risk, failed)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ParkingState())

    init {
        viewModelScope.launch {
            spots.spot.distinctUntilChangedBy { it?.address }
                .collectLatest { spot -> if (spot != null) loadHistory(spot) }
        }
        viewModelScope.launch {
            alerts.reschedule()
            suspensions.refresh()
            checkSuspension()
            alerts.reschedule()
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

    /** Needs location permission. */
    fun locate() {
        if (_here.value == null) viewModelScope.launch { _here.value = location.current() }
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

    fun delete() {
        viewModelScope.launch {
            spots.delete()
            alerts.reschedule()
        }
    }
}
