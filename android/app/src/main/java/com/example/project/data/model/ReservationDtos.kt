package com.example.project.data.model

data class CreateReservationRequest(
    val passengerId: String,
    val weatherCondition: String = "NONE"
)

data class ReservationResponse(
    val id: String,
    val rideId: String,
    val passengerId: String,
    val weatherCondition: String,
    val status: String,
    val amountPaid: Double,
    val createdAt: String
)