package com.aurox.gotham.domain.usecase.parking

import com.aurox.gotham.domain.model.Block
import com.aurox.gotham.domain.model.BlockSide
import com.aurox.gotham.domain.model.Coordinates
import com.aurox.gotham.domain.model.ParkingAddress
import com.aurox.gotham.domain.parking.SideAddress
import com.aurox.gotham.domain.parking.TicketQuery
import com.aurox.gotham.domain.repository.AddressRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

class FindSpotAddressUseCase @Inject constructor(private val addresses: AddressRepository) {

    /** Null rather than a guess, since the wrong side's address would show the wrong side's tickets. */
    suspend operator fun invoke(block: Block, side: BlockSide, near: Coordinates): ParkingAddress? {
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
