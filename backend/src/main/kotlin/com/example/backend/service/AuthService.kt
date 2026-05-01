package com.example.backend.service

import com.example.backend.dto.*
import com.example.backend.model.User
import com.example.backend.repository.UserRepository
import org.springframework.stereotype.Service
import java.security.MessageDigest

@Service
class AuthService(private val userRepository: UserRepository) {

    private fun hashPassword(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(password.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun register(request: RegisterRequest): AuthResponse {
        if (userRepository.existsByUsername(request.username))
            return AuthResponse(false, "Username já existe")
        if (userRepository.existsByEmail(request.email))
            return AuthResponse(false, "Email já registado")

        val user = User(
            name = request.name,
            username = request.username,
            email = request.email,
            passwordHash = hashPassword(request.password)
        )
        val saved = userRepository.save(user)
        return AuthResponse(true, "Conta criada com sucesso", saved.id, saved.name)
    }

    fun login(request: LoginRequest): AuthResponse {
        val user = userRepository.findByUsername(request.username)
            ?: return AuthResponse(false, "Utilizador não encontrado")

        if (hashPassword(request.password) != user.passwordHash)
            return AuthResponse(false, "Password incorreta")

        return AuthResponse(true, "Login com sucesso", user.id, user.name)
    }
}