package com.aurox.gotham.data.repository

import com.aurox.gotham.data.local.dao.VehicleDao
import com.aurox.gotham.data.repository.mapper.toDomain
import com.aurox.gotham.data.repository.mapper.toEntity
import com.aurox.gotham.domain.model.Vehicle
import com.aurox.gotham.domain.repository.VehicleRepository
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VehicleRepositoryImpl @Inject constructor(private val dao: VehicleDao) : VehicleRepository {
    override val vehicle = dao.observe().map { it?.toDomain() }

    override suspend fun save(vehicle: Vehicle) = dao.save(vehicle.toEntity())
}
