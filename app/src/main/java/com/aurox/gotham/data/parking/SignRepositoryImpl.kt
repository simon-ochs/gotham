package com.aurox.gotham.data.parking

import com.aurox.gotham.data.remote.ParkingApi
import com.aurox.gotham.domain.model.BlockFace
import com.aurox.gotham.domain.parking.SignParser
import com.aurox.gotham.domain.parking.StatePlane
import com.aurox.gotham.domain.repository.SignRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.hypot

@Singleton
class SignRepositoryImpl @Inject constructor(private val api: ParkingApi) : SignRepository {

    override suspend fun nearbyBlockFaces(latitude: Double, longitude: Double): List<BlockFace> {
        val (x, y) = StatePlane.fromLatLon(latitude, longitude)
        val where = "sign_description like '%BROOM%' AND record_type='Current' AND " +
            "sign_x_coord::number between ${(x - RADIUS_FEET).toInt()} and ${(x + RADIUS_FEET).toInt()} AND " +
            "sign_y_coord::number between ${(y - RADIUS_FEET).toInt()} and ${(y + RADIUS_FEET).toInt()}"
        return api.getAlternateSideSigns(where)
            .groupBy { listOf(it.onStreet, it.fromStreet, it.toStreet, it.side) }
            .mapNotNull { (key, signs) ->
                val rules = signs.mapNotNull { sign -> sign.description?.let(SignParser::parse) }.distinct()
                if (rules.isEmpty()) return@mapNotNull null
                val distance = signs.mapNotNull {
                    val signX = it.x?.toDoubleOrNull() ?: return@mapNotNull null
                    val signY = it.y?.toDoubleOrNull() ?: return@mapNotNull null
                    hypot(signX - x, signY - y)
                }.minOrNull() ?: return@mapNotNull null
                val (street, from, to, side) = key.map { it.orEmpty().replace(Regex("\\s+"), " ") }
                BlockFace(street, from, to, side, rules, distance)
            }
            .sortedBy { it.distanceFeet }
            .take(MAX_CHOICES)
    }

    private companion object {
        const val RADIUS_FEET = 400
        const val MAX_CHOICES = 8
    }
}
