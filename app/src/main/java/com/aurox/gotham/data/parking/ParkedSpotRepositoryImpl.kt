package com.aurox.gotham.data.parking

import com.aurox.gotham.data.local.dao.ParkedSpotDao
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.ParkingAddress
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ParkedSpotRepositoryImpl @Inject constructor(
    private val dao: ParkedSpotDao,
    private val mapper: ParkedSpotMapper
) : ParkedSpotRepository {
    override val spots = dao.observeAll().map { it.map(mapper::toDomain) }

    override suspend fun save(spot: ParkedSpot) = dao.save(mapper.toEntity(spot))

    override suspend fun saveHistory(
        vehicleId: Long,
        address: ParkingAddress,
        ticketTimes: List<LocalDateTime>,
        fetchedAt: Instant
    ) = dao.saveHistory(
        vehicleId,
        address.houseNumber,
        address.street,
        address.borough,
        mapper.timesToJson(ticketTimes),
        fetchedAt.toEpochMilli()
    )

    override suspend fun delete(vehicleId: Long) = dao.delete(vehicleId)
}
