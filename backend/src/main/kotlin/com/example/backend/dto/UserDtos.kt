package com.example.backend.dto

data class UserProfileResponse(
    val id: String?,
    val name: String,
    val username: String,
    val email: String,
    val photoBase64: String?,
    val averageRating: Float,
    val totalRatings: Int,
    val ratings: Map<Int, Int>,
    val comments: List<CommentDto>,
    val vehicles: List<VehicleDto>,
    val balance: Double = 0.0
)

data class UpdateUserRequest(
    val name: String,
    val email: String
)

data class CommentDto(
    val authorName: String,
    val stars: Int,
    val comment: String
)

data class VehicleDto(
    val id: String?,
    val brand: String,
    val model: String,
    val plate: String,
    val capacity: Int,
    val photoBase64: String?
)

data class AddVehicleRequest(
    val brand: String,
    val model: String,
    val plate: String,
    val capacity: Int,
    val photoBase64: String? = null
)

data class RatingRequest(
    val authorUserId: String,
    val stars: Int,
    val comment: String
)

data class PhotoRequest(
    val photoBase64: String
)

data class UserSearchResult(
    val id: String?,
    val name: String,
    val username: String,
    val averageRating: Float,
    val totalRatings: Int
)

data class AddBalanceRequest(val amount: Double)

data class BalanceResponse(val balance: Double)
