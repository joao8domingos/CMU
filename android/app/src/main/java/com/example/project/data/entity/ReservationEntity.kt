package com.example.project.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reservations")
data class ReservationEntity(
    @PrimaryKey
    val id: String,
    val rideId: String,
    val passengerId: String,
    val weatherCondition: String,
    val status: String,
    val amountPaid: Double,
    val createdAt: String,
    val confirmationPin: String = "",
    val attended: Boolean? = null,
    
    val isPendingSync: Boolean = false,
    val clientCreatedAt: Long = 0L
)
