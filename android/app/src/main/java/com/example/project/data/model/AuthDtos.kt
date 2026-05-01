package com.example.project.data.model

data class LoginRequest(
    val username: String,
    val password: String
)

data class RegisterRequest(
    val name: String,
    val username: String,
    val email: String,
    val password: String
)

data class AuthResponse(
    val success: Boolean,
    val message: String,
    val userId: String?,
    val name: String?
)

object UserSession {
    var userId: String? = null
    var userName: String? = null
}