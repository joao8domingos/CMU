package com.example.backend.model

import jakarta.persistence.*

@Entity
@Table(name = "vehicles")
data class Vehicle(
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    val id: String? = null,
    val userId: String = "",
    val brand: String = "",
    val model: String = "",
    @Column(unique = true, nullable = false)
    val plate: String = "",
    val capacity: Int = 0,
    @Column(columnDefinition = "TEXT")
    val photoBase64: String? = null   // foto do carro
)