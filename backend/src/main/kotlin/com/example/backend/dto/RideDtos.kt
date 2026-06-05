package com.example.backend.dto
import com.fasterxml.jackson.annotation.JsonProperty

data class CreateRideRequest(
    val driverUserId: String,
    val departureLat: Double,
    val departureLng: Double,
    val departureAddress: String,
    val arrivalLat: Double,
    val arrivalLng: Double,
    val arrivalAddress: String,
    val departureTime: String,
    val estimatedArrivalTime: String,
    val cost: Double,
    val capacity: Int,
    val cancellationDeadlineHours: Int,
    val recurrence: String,
    val vehiclePlate: String,
    val vehiclePhotosBase64: List<String> = emptyList(),
    val departurePhotoBase64: String? = null,
    val arrivalPhotoBase64: String? = null,
    val notes: String? = null,
    val isFavoriteDeparture: Boolean = false,
    val clientCreatedAt: Long? = null
)

data class RideResponse(
    val id: String,
    val driverUserId: String,
    val departureLat: Double,
    val departureLng: Double,
    val departureAddress: String,
    val arrivalLat: Double,
    val arrivalLng: Double,
    val arrivalAddress: String,
    val departureTime: String,
    val estimatedArrivalTime: String,
    val cost: Double,
    val capacity: Int,
    val cancellationDeadlineHours: Int,
    val recurrence: String,
    val vehiclePlate: String,
    val vehiclePhotosBase64: List<String>,
    val departurePhotoBase64: String?,
    val arrivalPhotoBase64: String?,
    val notes: String?,
    @get:JsonProperty("isFavoriteDeparture")
    val isFavoriteDeparture: Boolean,
    val availableSeats: Int = 0,
    val status: String,
    val version: Int,
    val passengers: List<String> = emptyList(),
    val occurrenceDate: String = ""
)

data class FavoriteLocationResponse(
    val address: String,
    val lat: Double,
    val lng: Double
)

data class SyncRidesRequest(
    val clientVersions: Map<String, Int>
)