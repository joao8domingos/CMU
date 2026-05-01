package com.example.project.data.model

data class UserProfile(
    val name: String,
    val username: String,
    val email: String,
    val averageRating: Float,
    val totalRatings: Int,
    val vehicles: List<Vehicle>,
    val comments: List<UserComment>,
    val ratings: Map<Int, Int>
)

data class Vehicle(
    val brand: String,
    val model: String,
    val plate: String,
    val capacity: Int
)

data class UserComment(
    val text: String,
    val author: String,
    val rating: Int
)

