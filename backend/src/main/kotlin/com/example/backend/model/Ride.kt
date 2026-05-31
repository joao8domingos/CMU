package com.example.backend.model

import jakarta.persistence.*

@Entity
@Table(name = "rides")
data class Ride(
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    val id: String? = null,
    val driverUserId: String = "",
    val departureLat: Double = 0.0,
    val departureLng: Double = 0.0,
    val departureAddress: String = "",
    val arrivalLat: Double = 0.0,
    val arrivalLng: Double = 0.0,
    val arrivalAddress: String = "",
    val departureTime: String = "",
    val estimatedArrivalTime: String = "",
    val cost: Double = 0.0,
    val capacity: Int = 1,
    val cancellationDeadlineHours: Int = 24,
    val recurrence: String = "NONE",
    val vehiclePlate: String = "",
    @Column(columnDefinition = "TEXT")
    val vehiclePhotosJson: String = "[]",
    @Column(columnDefinition = "TEXT")
    val departurePhotoBase64: String? = null,
    @Column(columnDefinition = "TEXT")
    val arrivalPhotoBase64: String? = null,
    val notes: String? = null,
    val isFavoriteDeparture: Boolean = false,
    val status: String = "ACTIVE",
    val version: Int = 1,
    val createdAt: String = ""
)