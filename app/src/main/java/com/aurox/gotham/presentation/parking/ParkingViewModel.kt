package com.aurox.gotham.presentation.parking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurox.gotham.domain.model.BlockFace
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.ParkingLocation
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.parking.LocationProvider
import com.aurox.gotham.domain.parking.PostedWindows
import com.aurox.gotham.domain.parking.TicketQuery
import com.aurox.gotham.domain.repository.AddressRepository
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.SignRepository
import com.aurox.gotham.domain.repository.SuspensionRepository
import com.aurox.gotham.domain.repository.TicketHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDateTime
import javax.inject.Inject

@HiltViewModel
class ParkingViewModel @Inject constructor(
    private val spots: ParkedSpotRepository,
    private val addresses: AddressRepository,
    private val signs: SignRepository,
    private val suspensions: SuspensionRepository,
    private val ticketHistory: TicketHistoryRepository,
    private val location: LocationProvider,
    private val alerts: AlertScheduler,
    private val clock: Clock
) : ViewModel() {
    private val _state = MutableStateFlow(ParkingState())
    val state = _state.asStateFlow()
    private var loadJob: Job? = null

    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val spot = spots.spot.first()
            _state.update {
                it.copy(loading = false, spot = spot, exactAlerts = alerts.canBeExact)
            }
            if (spot != null) show(spot)
        }
    }

    private suspend fun show(spot: ParkedSpot) {
        val now = LocalDateTime.now(clock)
        val suspended = suspensions.suspendedDates()
        val rules = spot.blockFace.rules
        val window = PostedWindows.find(rules, now, suspended)
        _state.update {
            it.copy(
                window = window,
                underWay = window != null && window.start <= now,
                skipped = window?.let { next -> PostedWindows.skipped(rules, now, next, suspended) }.orEmpty(),
                historyFailed = false
            )
        }
        alerts.reschedule()
        if (window == null) return
        attempt({ _state.update { it.copy(historyFailed = true) } }) {
            val history = ticketHistory.ticketHistory(spot.location, window.rule)
            _state.update { it.copy(history = history) }
        }
    }

    fun findSpot() = lookUp {
        val fix = location.current() ?: return@lookUp fail("Couldn't get your location. Enter the address instead.")
        choose(addresses.locate(fix.latitude, fix.longitude))
    }

    fun findAddress(address: String) = lookUp {
        val location = addresses.findAddress(address.trim())
            ?: return@lookUp fail("Couldn't find that address. Include the house number and borough.")
        choose(location)
    }

    private fun lookUp(block: suspend () -> Unit) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            attempt({ fail("Couldn't look up this location. Check your connection.") }, block)
        }
    }

    private suspend fun choose(location: ParkingLocation) {
        val street = TicketQuery.streetVariants(location.street)
        val choices = signs.nearbyBlockFaces(location.latitude, location.longitude)
            .sortedByDescending { it.street in street }
        if (choices.isEmpty()) {
            return fail("No street cleaning signs found nearby. Check the posted sign.")
        }
        _state.update { it.copy(loading = false, draft = Draft(location, choices)) }
    }

    fun save(houseNumber: String, street: String, choice: BlockFace) {
        val draft = _state.value.draft ?: return
        val location = draft.location.copy(houseNumber = houseNumber.trim(), street = street.trim())
        val spot = ParkedSpot(location, choice)
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            spots.save(spot)
            _state.update { it.copy(draft = null, spot = spot, history = null, window = null) }
            show(spot)
        }
    }

    fun cancelDraft() = _state.update { it.copy(draft = null) }

    fun clear() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            spots.save(null)
            alerts.reschedule()
            _state.value = ParkingState(loading = false, exactAlerts = alerts.canBeExact)
        }
    }

    fun locationDenied() = fail("Location permission is needed to find your spot.")

    private fun fail(message: String) = _state.update { it.copy(loading = false, error = message) }

    private suspend fun attempt(onFailure: () -> Unit, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onFailure()
        }
    }
}
