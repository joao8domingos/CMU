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
    val currency: String = "EUR",
    val balance: Double = 0.0,
    val trustScore: Double = 1.0,
    val isShadowbanned: Boolean = false,
    val isBlocked: Boolean = false
)