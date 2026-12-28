package com.aurox.gotham.domain.repository

import com.aurox.gotham.domain.model.BlockFace
import com.aurox.gotham.domain.model.CleaningRule
import com.aurox.gotham.domain.model.DayHistory
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.ParkingLocation
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface ParkingRepository {
    val spot: Flow<ParkedSpot?>
    suspend fun save(spot: ParkedSpot?)
    suspend fun locate(latitude: Double, longitude: Double): ParkingLocation
    suspend fun findAddress(address: String): ParkingLocation?
    suspend fun nearbyBlockFaces(latitude: Double, longitude: Double): List<BlockFace>
    suspend fun suspendedDates(): Set<LocalDate>
    suspend fun ticketHistory(location: ParkingLocation, rule: CleaningRule): List<DayHistory>
}
