package com.aurox.gotham.data.repository.mapper

import com.aurox.gotham.data.local.entity.VehicleEntity
import com.aurox.gotham.domain.model.UsState
import com.aurox.gotham.domain.model.Vehicle

fun VehicleEntity.toDomain(): Vehicle? = UsState.fromCode(state)?.let { Vehicle(licensePlate, it) }

fun Vehicle.toEntity() = VehicleEntity(licensePlate = licensePlate, state = state.code)
