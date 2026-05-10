package com.example.backend.model

import jakarta.persistence.*

@Entity
@Table(name = "ride_requests")
data class RideRequest(
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    val id: String? = null,
    val passengerId: String = "",

    val departureLat: Double = 0.0,
    val departureLng: Double = 0.0,
    val departureAddress: String = "",
    val departureRadiusKm: Int = 5,

    val arrivalLat: Double = 0.0,
    val arrivalLng: Double = 0.0,
    val arrivalAddress: String = "",
    val arrivalRadiusKm: Int = 5,

    val departureDate: String = "",
    val departureTime: String = "",
    val toleranceBeforeMin: Int = 0,
    val toleranceAfterMin: Int = 0,

    val recurrence: String = "NONE",
    val maxCost: Double? = null,
    val weatherCondition: String = "NONE",
    val notes: String? = null,
    val status: String = "ACTIVE",
    val createdAt: String = ""
)