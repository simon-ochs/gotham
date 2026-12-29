package com.aurox.gotham.data.parking

import com.aurox.gotham.data.remote.GeoSearchApi
import com.aurox.gotham.domain.model.ParkingLocation
import com.aurox.gotham.domain.repository.AddressRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AddressRepositoryImpl @Inject constructor(
    private val geoSearch: GeoSearchApi
) : AddressRepository {

    override suspend fun locate(latitude: Double, longitude: Double): ParkingLocation {
        val address = geoSearch.reverse(latitude, longitude).features.firstOrNull()?.properties
        return ParkingLocation(
            latitude,
            longitude,
            address?.housenumber.orEmpty(),
            address?.street.orEmpty(),
            address?.borough.orEmpty()
        )
    }

    override suspend fun findAddress(address: String): ParkingLocation? {
        val match = geoSearch.search(address).features.firstOrNull() ?: return null
        val (longitude, latitude) = match.geometry?.coordinates?.takeIf { it.size == 2 } ?: return null
        val found = match.properties ?: return null
        return ParkingLocation(
            latitude,
            longitude,
            found.housenumber ?: return null,
            found.street ?: return null,
            found.borough.orEmpty()
        )
    }
}
