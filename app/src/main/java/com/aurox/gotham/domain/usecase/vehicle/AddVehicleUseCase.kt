package com.aurox.gotham.domain.usecase.vehicle

import com.aurox.gotham.domain.model.Vehicle
import com.aurox.gotham.domain.repository.TicketRepository
import com.aurox.gotham.domain.repository.VehicleRepository
import com.aurox.gotham.domain.util.NetworkError
import com.aurox.gotham.domain.util.Result
import javax.inject.Inject

class AddVehicleUseCase @Inject constructor(
    private val vehicleRepository: VehicleRepository,
    private val ticketRepository: TicketRepository
) {
    suspend operator fun invoke(vehicle: Vehicle): Result<Long> {
        return try {
            val normalizedPlate = vehicle.licensePlate.trim().uppercase()
            if (normalizedPlate.isBlank()) {
                return Result.Error(
                    NetworkError.Unknown(),
                    "License plate cannot be empty"
                )
            }

            val isNewVehicle = vehicle.id == 0L
            if (isNewVehicle && !vehicleRepository.canAddVehicle()) {
                return Result.Error(
                    NetworkError.Unknown(),
                    "Maximum 5 vehicles allowed"
                )
            }

            val isDuplicate = vehicleRepository.existsByPlateAndState(
                plate = normalizedPlate,
                stateCode = vehicle.state.code,
                excludeVehicleId = vehicle.id.takeIf { it > 0L }
            )
            if (isDuplicate) {
                return Result.Error(
                    NetworkError.Unknown(),
                    "Vehicle already exists for this plate and state"
                )
            }

            val normalized = vehicle.copy(licensePlate = normalizedPlate)
            if (isNewVehicle) {
                return Result.Success(vehicleRepository.insertVehicle(normalized))
            }

            val existing = vehicleRepository.getVehicleById(vehicle.id)
                ?: return Result.Error(NetworkError.Unknown(), "Vehicle not found")
            if (existing.licensePlate != normalizedPlate || existing.state != vehicle.state) {
                ticketRepository.deleteTicketsForVehicle(vehicle.id)
            }
            vehicleRepository.updateVehicle(normalized.copy(createdAt = existing.createdAt))
            Result.Success(vehicle.id)
        } catch (e: Exception) {
            Result.Error(NetworkError.Unknown(), e.message)
        }
    }
}
