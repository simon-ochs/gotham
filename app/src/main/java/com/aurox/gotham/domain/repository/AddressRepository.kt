package com.aurox.gotham.domain.repository

import com.aurox.gotham.domain.model.ParkingLocation

interface AddressRepository {
    suspend fun locate(latitude: Double, longitude: Double): ParkingLocation
    suspend fun findAddress(address: String): ParkingLocation?
}
