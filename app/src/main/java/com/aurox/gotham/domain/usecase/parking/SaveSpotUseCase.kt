package com.aurox.gotham.domain.usecase.parking

import com.aurox.gotham.domain.model.Block
import com.aurox.gotham.domain.model.BlockSide
import com.aurox.gotham.domain.model.Coordinates
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.parking.Blocks
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import javax.inject.Inject

class SaveSpotUseCase @Inject constructor(
    private val findAddress: FindSpotAddressUseCase,
    private val spots: ParkedSpotRepository,
    private val alerts: AlertScheduler
) {
    suspend operator fun invoke(vehicleId: Long, coordinates: Coordinates, block: Block, side: BlockSide) {
        val address = findAddress(block, side, coordinates)
        spots.save(ParkedSpot(vehicleId, coordinates, Blocks.face(block, side), address))
        alerts.reschedule()
    }
}
