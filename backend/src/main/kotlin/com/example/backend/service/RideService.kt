package com.example.backend.service

import com.example.backend.dto.CreateRideRequest
import com.example.backend.dto.FavoriteLocationResponse
import com.example.backend.dto.RideResponse
import com.example.backend.model.Ride
import com.example.backend.repository.RideRepository
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.springframework.stereotype.Service

@Service
class RideService(private val rideRepository: RideRepository) {

    private val mapper = jacksonObjectMapper()

    fun createRide(request: CreateRideRequest): RideResponse {
        val ride = rideRepository.save(
            Ride(
                driverUserId = request.driverUserId,
                departureLat = request.departureLat,
                departureLng = request.departureLng,
                departureAddress = request.departureAddress,
                arrivalLat = request.arrivalLat,
                arrivalLng = request.arrivalLng,
                arrivalAddress = request.arrivalAddress,
                departureTime = request.departureTime,
                estimatedArrivalTime = request.estimatedArrivalTime,
                cost = request.cost,
                capacity = request.capacity,
                cancellationDeadlineHours = request.cancellationDeadlineHours,
                recurrence = request.recurrence,
                vehiclePlate = request.vehiclePlate,
                vehiclePhotosJson = mapper.writeValueAsString(request.vehiclePhotosBase64),
                departurePhotoBase64 = request.departurePhotoBase64,
                arrivalPhotoBase64 = request.arrivalPhotoBase64,
                notes = request.notes,
                isFavoriteDeparture = request.isFavoriteDeparture
            )
        )
        return toResponse(ride)
    }

    fun getRidesByDriver(driverUserId: String): List<RideResponse> =
        rideRepository.findByDriverUserId(driverUserId).map { toResponse(it) }

    fun getFavoriteLocations(driverUserId: String): List<FavoriteLocationResponse> =
        rideRepository
            .findByDriverUserId(driverUserId)
            .filter { it.isFavoriteDeparture }
            .map { FavoriteLocationResponse(it.departureAddress, it.departureLat, it.departureLng) }
            .distinctBy { it.address }

    private fun toResponse(ride: Ride): RideResponse {
        val photos: List<String> = try {
            mapper.readValue(ride.vehiclePhotosJson)
        } catch (e: Exception) { emptyList() }

        return RideResponse(
            id = ride.id ?: "",
            driverUserId = ride.driverUserId,
            departureLat = ride.departureLat,
            departureLng = ride.departureLng,
            departureAddress = ride.departureAddress,
            arrivalLat = ride.arrivalLat,
            arrivalLng = ride.arrivalLng,
            arrivalAddress = ride.arrivalAddress,
            departureTime = ride.departureTime,
            estimatedArrivalTime = ride.estimatedArrivalTime,
            cost = ride.cost,
            capacity = ride.capacity,
            cancellationDeadlineHours = ride.cancellationDeadlineHours,
            recurrence = ride.recurrence,
            vehiclePlate = ride.vehiclePlate,
            vehiclePhotosBase64 = photos,
            departurePhotoBase64 = ride.departurePhotoBase64,
            arrivalPhotoBase64 = ride.arrivalPhotoBase64,
            notes = ride.notes,
            isFavoriteDeparture = ride.isFavoriteDeparture
        )
    }
}