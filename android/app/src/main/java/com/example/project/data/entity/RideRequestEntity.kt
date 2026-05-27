package com.example.project.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "ride_requests")
data class RideRequestEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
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
    
    // Sync fields
    val isPendingSync: Boolean = false,
    val clientCreatedAt: Long = System.currentTimeMillis()
)
