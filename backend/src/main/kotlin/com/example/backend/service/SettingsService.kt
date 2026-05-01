package com.example.backend.service

import com.example.backend.dto.UserSettingsRequest
import com.example.backend.dto.UserSettingsResponse
import com.example.backend.repository.UserRepository
import org.springframework.stereotype.Service

@Service
class SettingsService(private val userRepository: UserRepository) {

    fun getSettings(userId: String): UserSettingsResponse {
        val user = userRepository.findById(userId)
            .orElseThrow { RuntimeException("Utilizador não encontrado") }

        return UserSettingsResponse(
            searchRadiusKm = user.searchRadiusKm,
            showRecurringOnly = user.showRecurringOnly,
            currency = user.currency
        )
    }

    fun updateSettings(userId: String, request: UserSettingsRequest): UserSettingsResponse {
        val user = userRepository.findById(userId)
            .orElseThrow { RuntimeException("Utilizador não encontrado") }

        val updated = user.copy(
            searchRadiusKm = request.searchRadiusKm,
            showRecurringOnly = request.showRecurringOnly,
            currency = request.currency
        )
        userRepository.save(updated)

        return UserSettingsResponse(
            searchRadiusKm = updated.searchRadiusKm,
            showRecurringOnly = updated.showRecurringOnly,
            currency = updated.currency
        )
    }
}