package com.aurox.gotham.domain.repository

import com.aurox.gotham.domain.model.Vehicle
import kotlinx.coroutines.flow.Flow

interface VehicleRepository {
    /** The user's vehicle, or null before one is added. */
    val vehicle: Flow<Vehicle?>
    suspend fun save(vehicle: Vehicle)
}
