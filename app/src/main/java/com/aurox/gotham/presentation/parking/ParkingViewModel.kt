package com.aurox.gotham.presentation.parking

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurox.gotham.data.parking.ParkingAlerts
import com.aurox.gotham.domain.model.BlockFace
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.ParkingLocation
import com.aurox.gotham.domain.parking.NextCleaning
import com.aurox.gotham.domain.parking.TicketQuery
import com.aurox.gotham.domain.repository.ParkingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDateTime
import javax.inject.Inject
import kotlin.coroutines.resume

@HiltViewModel
class ParkingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: ParkingRepository,
    private val alerts: ParkingAlerts
) : ViewModel() {
    private val _state = MutableStateFlow(ParkingState())
    val state = _state.asStateFlow()
    private var loadJob: Job? = null

    fun refresh() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val spot = repository.spot.first()
            _state.update {
                it.copy(loading = false, spot = spot, exactAlerts = alerts.canBeExact)
            }
            if (spot != null) show(spot)
        }
    }

    private suspend fun show(spot: ParkedSpot) {
        val now = LocalDateTime.now()
        val suspended = repository.suspendedDates()
        val rules = spot.blockFace.rules
        val cleaning = NextCleaning.find(rules, now, suspended)
        _state.update {
            it.copy(
                cleaning = cleaning,
                skipped = cleaning?.let { next -> NextCleaning.skipped(rules, now, next, suspended) }.orEmpty(),
                historyFailed = false
            )
        }
        alerts.reschedule()
        if (cleaning == null) return
        attempt({ _state.update { it.copy(historyFailed = true) } }) {
            val history = repository.ticketHistory(spot.location, cleaning.rule)
            _state.update { it.copy(history = history) }
        }
    }

    fun findSpot() = lookUp {
        val fix = currentLocation() ?: return@lookUp fail("Couldn't get your location. Enter the address instead.")
        choose(repository.locate(fix.latitude, fix.longitude))
    }

    fun findAddress(address: String) = lookUp {
        val location = repository.findAddress(address.trim())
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
        val choices = repository.nearbyBlockFaces(location.latitude, location.longitude)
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
            repository.save(spot)
            _state.update { it.copy(draft = null, spot = spot, history = null, cleaning = null) }
            show(spot)
        }
    }

    fun cancelDraft() = _state.update { it.copy(draft = null) }

    fun clear() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            repository.save(null)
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

    @SuppressLint("MissingPermission")
    private suspend fun currentLocation(): Location? {
        val manager = context.getSystemService(LocationManager::class.java)
        val enabled = manager.getProviders(true)
        val provider = listOfNotNull(
            LocationManager.FUSED_PROVIDER.takeIf { Build.VERSION.SDK_INT >= Build.VERSION_CODES.S },
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        ).firstOrNull { it in enabled } ?: return null
        return withTimeoutOrNull(20_000) {
            suspendCancellableCoroutine { continuation ->
                LocationManagerCompat.getCurrentLocation(
                    manager,
                    provider,
                    null as androidx.core.os.CancellationSignal?,
                    ContextCompat.getMainExecutor(context)
                ) { continuation.resume(it) }
            }
        }
    }
}
