package com.example.backend.model

import jakarta.persistence.*

@Entity
@Table(name = "users")
data class User(
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    val id: String? = null,
    val name: String = "",
    val username: String = "",
    val email: String = "",
    val passwordHash: String = "",
    @Column(columnDefinition = "TEXT")
    val photoBase64: String? = null,   // foto guardada em base64
    val searchRadiusKm: Int = 5,
    val showRecurringOnly: Boolean = false,
    val currency: String = "EUR"
)