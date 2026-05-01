package com.example.backend.controller

import com.example.backend.dto.UserSettingsRequest
import com.example.backend.dto.UserSettingsResponse
import com.example.backend.service.SettingsService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/users")
@CrossOrigin(origins = ["*"])
class SettingsController(private val settingsService: SettingsService) {

    @GetMapping("/{id}/settings")
    fun getSettings(@PathVariable id: String): ResponseEntity<UserSettingsResponse> {
        return try {
            ResponseEntity.ok(settingsService.getSettings(id))
        } catch (e: Exception) {
            ResponseEntity.notFound().build()
        }
    }

    @PutMapping("/{id}/settings")
    fun updateSettings(
        @PathVariable id: String,
        @RequestBody request: UserSettingsRequest
    ): ResponseEntity<UserSettingsResponse> {
        return try {
            ResponseEntity.ok(settingsService.updateSettings(id, request))
        } catch (e: Exception) {
            ResponseEntity.notFound().build()
        }
    }
}