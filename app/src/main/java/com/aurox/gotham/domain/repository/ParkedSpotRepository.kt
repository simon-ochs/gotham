package com.aurox.gotham.domain.repository

import com.aurox.gotham.domain.model.ParkedSpot
import kotlinx.coroutines.flow.Flow

interface ParkedSpotRepository {
    val spots: Flow<List<ParkedSpot>>
    suspend fun save(spot: ParkedSpot)
    suspend fun delete(vehicleId: Long)
}
