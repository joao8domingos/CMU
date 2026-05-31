package com.example.project.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "rides")
data class RideEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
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
    val vehiclePhotosJson: String = "[]",
    val departurePhotoBase64: String? = null,
    val arrivalPhotoBase64: String? = null,
    val notes: String? = null,
    val isFavoriteDeparture: Boolean = false,
    
    // Sync fields
    val isPendingSync: Boolean = false,
    val clientCreatedAt: Long = System.currentTimeMillis()
)
