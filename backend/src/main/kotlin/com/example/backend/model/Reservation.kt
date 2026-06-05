package com.example.backend.model

import jakarta.persistence.*

@Entity
@Table(name = "reservations")
data class Reservation(
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    val id: String? = null,
    val rideId: String = "",
    val passengerId: String = "",
    val weatherCondition: String = "NONE",
    val status: String = "ACTIVE",
    val amountPaid: Double = 0.0,
    val createdAt: String = "",
    val confirmationPin: String = "",      
    val attended: Boolean? = null,   
    val occurrenceDate: String = ""        
)