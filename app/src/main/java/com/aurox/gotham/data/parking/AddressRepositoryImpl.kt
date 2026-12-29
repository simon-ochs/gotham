package com.aurox.gotham.data.parking

import com.aurox.gotham.data.remote.GeoSearchApi
import com.aurox.gotham.domain.model.Coordinates
import com.aurox.gotham.domain.model.ParkingAddress
import com.aurox.gotham.domain.model.Place
import com.aurox.gotham.domain.repository.AddressRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AddressRepositoryImpl @Inject constructor(
    private val geoSearch: GeoSearchApi
) : AddressRepository {

    override suspend fun addressesAt(coordinates: Coordinates): List<ParkingAddress> =
        geoSearch.reverse(coordinates.latitude, coordinates.longitude, REVERSE_RESULTS).features.mapNotNull {
            val found = it.properties ?: return@mapNotNull null
            ParkingAddress(
                found.housenumber ?: return@mapNotNull null,
                found.street ?: return@mapNotNull null,
                found.borough.orEmpty()
            )
        }

    override suspend fun find(address: String): Place? {
        val match = geoSearch.search(address).features.firstOrNull() ?: return null
        val (longitude, latitude) = match.geometry?.coordinates?.takeIf { it.size == 2 } ?: return null
        val street = match.properties?.street ?: return null
        return Place(Coordinates(latitude, longitude), listOf(street))
    }

    private companion object {
        const val REVERSE_RESULTS = 10
    }
}
