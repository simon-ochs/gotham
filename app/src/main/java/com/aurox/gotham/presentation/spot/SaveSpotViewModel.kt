package com.aurox.gotham.presentation.spot

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aurox.gotham.domain.model.Block
import com.aurox.gotham.domain.model.BlockSide
import com.aurox.gotham.domain.model.Coordinates
import com.aurox.gotham.domain.model.Place
import com.aurox.gotham.domain.parking.Blocks
import com.aurox.gotham.domain.parking.LocationProvider
import com.aurox.gotham.domain.repository.AddressRepository
import com.aurox.gotham.domain.repository.SignRepository
import com.aurox.gotham.domain.repository.VehicleRepository
import com.aurox.gotham.domain.usecase.parking.SaveSpotUseCase
import com.aurox.gotham.presentation.navigation.Screen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SaveSpotStep {
    data object Start : SaveSpotStep
    data class Working(val message: String) : SaveSpotStep
    data class ChooseSide(val block: Block) : SaveSpotStep
    data object ChooseBlock : SaveSpotStep
    data class Unsupported(val block: Block?) : SaveSpotStep
    data object Saved : SaveSpotStep
}

data class SaveSpotState(
    val step: SaveSpotStep = SaveSpotStep.Start,
    val vehicleName: String = "",
    val coordinates: Coordinates? = null,
    val error: String? = null
)

@HiltViewModel
class SaveSpotViewModel @Inject constructor(
    private val location: LocationProvider,
    private val addresses: AddressRepository,
    private val signs: SignRepository,
    private val saveSpot: SaveSpotUseCase,
    vehicles: VehicleRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val vehicleId: Long = checkNotNull(savedStateHandle[Screen.SaveSpot.ARG_VEHICLE_ID])
    private val _state = MutableStateFlow(SaveSpotState())
    val state = _state.asStateFlow()
    private var job: Job? = null

    init {
        viewModelScope.launch {
            val name = vehicles.getVehicleById(vehicleId)?.displayName.orEmpty()
            _state.update { it.copy(vehicleName = name) }
        }
    }

    fun useCurrentLocation() = work("Finding your block…") {
        val here = location.current()
            ?: return@work chooseBlock("Couldn't get your location. Move the map or enter an address.")
        findBlock(placeAt(here))
    }

    fun usePin(pin: Coordinates) = work("Finding that block…") { findBlock(placeAt(pin)) }

    fun useAddress(address: String) = work("Finding that address…") {
        val place = addresses.find(address.trim())
            ?: return@work chooseBlock("Couldn't find that address. Include the house number and borough.")
        findBlock(place)
    }

    fun save(block: Block, side: BlockSide) {
        val coordinates = _state.value.coordinates ?: return
        work("Saving…") {
            saveSpot(vehicleId, coordinates, block, side)
            _state.update { it.copy(step = SaveSpotStep.Saved) }
        }
    }

    fun locationDenied() = chooseBlock("Without location permission, move the map or enter an address.")

    fun chooseBlock(error: String? = null) =
        _state.update { it.copy(step = SaveSpotStep.ChooseBlock, error = error) }

    private suspend fun placeAt(coordinates: Coordinates) =
        Place(coordinates, addresses.addressesAt(coordinates).map { it.street }.distinct())

    private suspend fun findBlock(place: Place) {
        val block = Blocks.choose(signs.nearbyBlocks(place.coordinates), place.streets)
        _state.update {
            it.copy(
                coordinates = place.coordinates,
                step = if (block?.hasRules == true) SaveSpotStep.ChooseSide(block) else SaveSpotStep.Unsupported(block)
            )
        }
    }

    private fun work(message: String, block: suspend () -> Unit) {
        job?.cancel()
        _state.update { it.copy(step = SaveSpotStep.Working(message), error = null) }
        job = viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                chooseBlock("Something went wrong. Check your connection and try again.")
            }
        }
    }
}
