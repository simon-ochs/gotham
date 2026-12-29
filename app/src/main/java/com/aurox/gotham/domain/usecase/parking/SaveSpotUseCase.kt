package com.aurox.gotham.domain.usecase.parking

import com.aurox.gotham.domain.model.Block
import com.aurox.gotham.domain.model.BlockSide
import com.aurox.gotham.domain.model.Coordinates
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.ParkingAddress
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.parking.Blocks
import com.aurox.gotham.domain.parking.SideAddress
import com.aurox.gotham.domain.parking.TicketQuery
import com.aurox.gotham.domain.repository.AddressRepository
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

class SaveSpotUseCase @Inject constructor(
    private val addresses: AddressRepository,
    private val spots: ParkedSpotRepository,
    private val alerts: AlertScheduler
) {
    suspend operator fun invoke(vehicleId: Long, coordinates: Coordinates, block: Block, side: BlockSide) {
        val address = addressOn(block, side, coordinates)
        spots.save(ParkedSpot(vehicleId, coordinates, Blocks.face(block, side), address))
        alerts.reschedule()
    }

    /** Null rather than a guess, since the wrong side's address would show the wrong side's tickets. */
    private suspend fun addressOn(block: Block, side: BlockSide, near: Coordinates): ParkingAddress? {
        val point = SideAddress.point(block, side.side, near) ?: return null
        return try {
            withTimeoutOrNull(TIMEOUT_MILLIS) { addresses.addressesAt(point) }
                ?.firstOrNull { TicketQuery.sameStreet(it.street, block.street) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 8_000L
    }
}
