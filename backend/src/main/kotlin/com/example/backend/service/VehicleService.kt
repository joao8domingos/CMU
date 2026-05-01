package com.example.backend.service

import com.example.backend.dto.AddVehicleRequest
import com.example.backend.dto.VehicleDto
import com.example.backend.model.Vehicle
import com.example.backend.repository.VehicleRepository
import org.springframework.stereotype.Service

@Service
class VehicleService(private val vehicleRepository: VehicleRepository) {

    fun addVehicle(userId: String, request: AddVehicleRequest): VehicleDto {
        val vehicle = vehicleRepository.save(
            Vehicle(
                userId = userId,
                brand = request.brand,
                model = request.model,
                plate = request.plate,
                capacity = request.capacity,
                photoBase64 = request.photoBase64
            )
        )
        return VehicleDto(vehicle.id, vehicle.brand, vehicle.model, vehicle.plate, vehicle.capacity, vehicle.photoBase64)
    }

    fun removeVehicle(userId: String, vehicleId: String) {
        vehicleRepository.deleteByIdAndUserId(vehicleId, userId)
    }

    fun updateVehiclePhoto(vehicleId: String, photoBase64: String): Boolean {
        val vehicle = vehicleRepository.findById(vehicleId).orElse(null) ?: return false
        vehicleRepository.save(vehicle.copy(photoBase64 = photoBase64))
        return true
    }
}