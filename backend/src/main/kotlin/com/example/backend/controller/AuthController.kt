package com.example.backend.controller

import com.example.backend.dto.*
import com.example.backend.service.AuthService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/auth")
@CrossOrigin(origins = ["*"])  // permite chamadas do emulador Android
class AuthController(private val authService: AuthService) {

    @PostMapping("/register")
    fun register(@RequestBody request: RegisterRequest): ResponseEntity<AuthResponse> {
        val response = authService.register(request)

        return if (response.success)
            ResponseEntity.ok(response)
        else
            ResponseEntity.badRequest().body(response)
    }

    @PostMapping("/login")
    fun login(@RequestBody request: LoginRequest): ResponseEntity<AuthResponse> {
        val response = authService.login(request)
        
        return if (response.success)
            ResponseEntity.ok(response)
        else
            ResponseEntity.status(401).body(response)
    }
}