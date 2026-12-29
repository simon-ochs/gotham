package com.aurox.gotham.domain.repository

import com.aurox.gotham.domain.model.Coordinates
import com.aurox.gotham.domain.model.ParkingAddress
import com.aurox.gotham.domain.model.Place

interface AddressRepository {
    /** Addresses nearest to a point, including every alias of each street. */
    suspend fun addressesAt(coordinates: Coordinates): List<ParkingAddress>
    suspend fun find(address: String): Place?
}
