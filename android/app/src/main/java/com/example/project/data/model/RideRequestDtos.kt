package com.example.project.data.model

data class CreateRideRequestRequest(
    val passengerId: String,

    val departureLat: Double,
    val departureLng: Double,
    val departureAddress: String,
    val departureRadiusKm: Int = 5,

    val arrivalLat: Double,
    val arrivalLng: Double,
    val arrivalAddress: String,
    val arrivalRadiusKm: Int = 5,

    val departureDate: String,
    val departureTime: String,
    val toleranceBeforeMin: Int = 0,
    val toleranceAfterMin: Int = 0,

    val recurrence: String = "NONE",
    val maxCost: Double? = null,
    val weatherCondition: String = "NONE",
    val notes: String? = null,
    val clientCreatedAt: Long? = null
)

data class RideRequestResponse(
    val id: String,
    val passengerId: String,

    val departureLat: Double,
    val departureLng: Double,
    val departureAddress: String,
    val departureRadiusKm: Int,

    val arrivalLat: Double,
    val arrivalLng: Double,
    val arrivalAddress: String,
    val arrivalRadiusKm: Int,

    val departureDate: String,
    val departureTime: String,
    val toleranceBeforeMin: Int,
    val toleranceAfterMin: Int,

    val recurrence: String,
    val maxCost: Double?,
    val weatherCondition: String,
    val notes: String?,
    val status: String,
    val createdAt: String
)