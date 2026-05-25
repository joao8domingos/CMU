package com.example.backend.model

import jakarta.persistence.*

@Entity
@Table(name = "ratings")
data class Rating(
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    val id: String? = null,
    val targetUserId: String = "",   // quem está a ser avaliado
    val authorUserId: String = "",   // quem avalia
    val authorName: String = "",
    val stars: Int = 0,
    val comment: String = "",
    val role: String = "PASSENGER",
    val countedInAverage: Boolean = true
)