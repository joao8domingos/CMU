package com.example.backend.dto

data class UserSettingsResponse(
    val searchRadiusKm: Int,
    val currency: String
)

data class UserSettingsRequest(
    val searchRadiusKm: Int,
    val currency: String
)