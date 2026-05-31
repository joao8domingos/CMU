package com.example.backend.controller

import com.example.backend.dto.PhotoRequest
import com.example.backend.dto.UpdateUserRequest
import com.example.backend.service.UserService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import com.example.backend.dto.AddBalanceRequest
import com.example.backend.dto.BalanceResponse

@RestController
@RequestMapping("/users")
@CrossOrigin(origins = ["*"])
class UserController(private val userService: UserService) {

    @GetMapping("/{id}")
    fun getProfile(
        @PathVariable id: String,
        @RequestParam(required = false) requesterId: String?
    ): ResponseEntity<*> {
        val profile = userService.getUserProfile(id, requesterId)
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

    @GetMapping("/search")
    fun searchUsers(
        @RequestParam query: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int
    ): ResponseEntity<*> {
        val results = userService.searchUsers(query, page, size)
        return ResponseEntity.ok(results)
    }

    @PutMapping("/{id}/balance")
    fun addBalance(@PathVariable id: String, @RequestBody request: AddBalanceRequest): ResponseEntity<*> =
        try { ResponseEntity.ok(BalanceResponse(userService.addBalance(id, request.amount))) }
        catch (e: Exception) { ResponseEntity.badRequest().build<Any>() }

    @GetMapping("/{id}/balance")
    fun getBalance(@PathVariable id: String): ResponseEntity<*> =
        try { ResponseEntity.ok(BalanceResponse(userService.getBalance(id))) }
        catch (e: Exception) { ResponseEntity.notFound().build<Any>() }

    /*     
    @GetMapping("/rides/{rideId}")
    fun getRidePassengers(@PathVariable rideId: String): ResponseEntity<*> =
        try { ResponseEntity.ok(userService.getRidePassengers(rideId)) }
        catch (e: Exception) { ResponseEntity.notFound().build<Any>() }
    */
}