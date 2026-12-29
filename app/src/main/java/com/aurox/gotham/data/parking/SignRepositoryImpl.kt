package com.aurox.gotham.data.parking

import com.aurox.gotham.data.remote.ParkingApi
import com.aurox.gotham.data.remote.dto.SignDto
import com.aurox.gotham.domain.model.Block
import com.aurox.gotham.domain.model.Coordinates
import com.aurox.gotham.domain.model.GridPoint
import com.aurox.gotham.domain.model.Sign
import com.aurox.gotham.domain.parking.Blocks
import com.aurox.gotham.domain.parking.SignParser
import com.aurox.gotham.domain.parking.StatePlane
import com.aurox.gotham.domain.repository.SignRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SignRepositoryImpl @Inject constructor(private val api: ParkingApi) : SignRepository {

    override suspend fun nearbyBlocks(coordinates: Coordinates): List<Block> {
        val (x, y) = StatePlane.fromLatLon(coordinates.latitude, coordinates.longitude)
        val where = "record_type='Current' AND " +
            "sign_x_coord::number between ${(x - SEARCH_FEET).toInt()} and ${(x + SEARCH_FEET).toInt()} AND " +
            "sign_y_coord::number between ${(y - SEARCH_FEET).toInt()} and ${(y + SEARCH_FEET).toInt()}"
        val signs = api.getSigns(where).mapNotNull(::toSign)
        return Blocks.group(signs, GridPoint(x, y)).filter { it.distanceFeet <= NEARBY_FEET }
    }

    private fun toSign(dto: SignDto): Sign? {
        fun clean(street: String?) = street.orEmpty().trim().replace(Regex("\\s+"), " ")
        return Sign(
            clean(dto.onStreet),
            clean(dto.fromStreet),
            clean(dto.toStreet),
            clean(dto.side),
            dto.description?.takeIf { "BROOM" in it }?.let(SignParser::parse),
            GridPoint(dto.x?.toDoubleOrNull() ?: return null, dto.y?.toDoubleOrNull() ?: return null)
        )
    }

    private companion object {
        /** Long enough to see the far end of a crosstown block, so neither side looks unlisted. */
        const val SEARCH_FEET = 1000
        const val NEARBY_FEET = 400
    }
}
