package com.example.backend.controller

import com.example.backend.dto.PhotoRequest
import com.example.backend.dto.UpdateUserRequest
import com.example.backend.service.UserService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/users")
@CrossOrigin(origins = ["*"])
class UserController(private val userService: UserService) {

    @GetMapping("/{id}")
    fun getProfile(@PathVariable id: String): ResponseEntity<*> {
        val profile = userService.getUserProfile(id)
            ?: return ResponseEntity.notFound().build<Any>()

        return ResponseEntity.ok(profile)
    }

    @PutMapping("/{id}")
    fun updateProfile(@PathVariable id: String, @RequestBody request: UpdateUserRequest): ResponseEntity<*> {
        return if (userService.updateUser(id, request))
            ResponseEntity.ok().build<Any>()
        else
            ResponseEntity.notFound().build<Any>()
    }

    @PutMapping("/{id}/photo")
    fun updatePhoto(@PathVariable id: String, @RequestBody request: PhotoRequest): ResponseEntity<*> {
        return if (userService.updatePhoto(id, request.photoBase64))
            ResponseEntity.ok().build<Any>()
        else
            ResponseEntity.notFound().build<Any>()
    }
}