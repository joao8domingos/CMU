package com.example.project.data.model

data class UserProfileResponse(
    val id: String?,
    val name: String,
    val username: String,
    val email: String,
    val photoBase64: String?,
    val averageRating: Float,
    val totalRatings: Int,
    val ratings: Map<String, Int>,  // Gson deserializa chaves como String
    val comments: List<CommentDto>,
    val vehicles: List<VehicleDto>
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

data class UpdateUserRequest(
    val name: String,
    val email: String
)

data class UserSettingsResponse(
    val searchRadiusKm: Int,
    val showRecurringOnly: Boolean,
    val currency: String
)

data class UserSettingsRequest(
    val searchRadiusKm: Int,
    val showRecurringOnly: Boolean,
    val currency: String
)