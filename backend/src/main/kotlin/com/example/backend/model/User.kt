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
    val passwordHash: String = ""
)