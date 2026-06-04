package com.example.project.data.model

data class CreateReservationRequest(
    val passengerId: String,
    val weatherCondition: String = "NONE",
    val occurrenceDate: String = ""
)

data class ReservationResponse(
    val id: String,
    val rideId: String,
    val passengerId: String,
    val weatherCondition: String,
    val status: String,
    val amountPaid: Double,
    val createdAt: String,
    val confirmationPin: String = "",
    val attended: Boolean? = null,
    val occurrenceDate: String = ""
)

data class PassengerAttendanceDto(
    val reservationId: String,
    val passengerId: String,
    val passengerName: String,
    val attended: Boolean?
)

data class ConfirmAttendanceRequest(
    val driverUserId: String,
    val pin: String
)

data class ConfirmAttendanceResponse(
    val success: Boolean,
    val message: String
)