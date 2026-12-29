package com.aurox.gotham.domain.repository

import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.ParkingAddress
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDateTime

interface ParkedSpotRepository {
    val spots: Flow<List<ParkedSpot>>
    suspend fun save(spot: ParkedSpot)

    /** Updates only the rules. False if the vehicle is no longer parked on that side of the block. */
    suspend fun saveRules(spot: ParkedSpot): Boolean

    /** Does nothing if the vehicle is no longer parked on that side of the block. */
    suspend fun saveAddress(spot: ParkedSpot, address: ParkingAddress)

    /** Does nothing if the vehicle is no longer parked at [address]. */
    suspend fun saveHistory(vehicleId: Long, address: ParkingAddress, ticketTimes: List<LocalDateTime>, fetchedAt: Instant)

    suspend fun delete(vehicleId: Long)
}
