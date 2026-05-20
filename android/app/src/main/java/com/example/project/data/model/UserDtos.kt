package com.example.project.data.model


data class CanRateResponse(
    val canRateAsPassenger: Boolean,
    val canRateAsDriver: Boolean
)


data class RatingRequest(
    val authorUserId: String,
    val stars: Int,
    val comment: String,
    val role: String = "PASSENGER"
)

data class UserProfileResponse(
    val id: String?,
    val name: String,
    val username: String,
    val email: String,
    val photoBase64: String?,
    val averageRating: Float,
    val totalRatings: Int,
    val ratings: Map<String, Int>,
    val ratingsAsDriver: Map<String, Int> = emptyMap(),
    val ratingsAsPassenger: Map<String, Int> = emptyMap(),
    val comments: List<CommentDto>,
    val commentsAsDriver: List<CommentDto> = emptyList(),
    val commentsAsPassenger: List<CommentDto> = emptyList(),
    val vehicles: List<VehicleDto>,
    val balance: Double = 0.0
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


data class PhotoRequest(
    val photoBase64: String
)

data class UpdateUserRequest(
    val name: String,
    val email: String
)

data class UserSettingsResponse(
    val searchRadiusKm: Int,
    val currency: String
)

data class UserSettingsRequest(
    val searchRadiusKm: Int,
    val currency: String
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

data class UserProfile(
    val name: String,
    val username: String,
    val email: String,
    val averageRating: Float,
    val totalRatings: Int,
    val vehicles: List<Vehicle>,
    val comments: List<UserComment>,
    val ratings: Map<Int, Int> // estrelas -> contagem
)

data class UserSearchResult(
    val id: String?,
    val name: String,
    val username: String,
    val averageRating: Float,
    val totalRatings: Int,
    val photoBase64: String?
)

data class AddBalanceRequest(val amount: Double)
data class BalanceResponse(val balance: Double)