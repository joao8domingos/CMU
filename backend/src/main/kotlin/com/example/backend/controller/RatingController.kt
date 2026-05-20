package com.example.backend.controller

import com.example.backend.dto.RatingRequest
import com.example.backend.service.RatingService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import com.example.backend.dto.CanRateResponse

@RestController
@RequestMapping("/users")
@CrossOrigin(origins = ["*"])
class RatingController(private val ratingService: RatingService) {

    @PostMapping("/{targetId}/ratings")
    fun submitRating(@PathVariable targetId: String, @RequestBody request: RatingRequest): ResponseEntity<*> {
        return if (ratingService.submitRating(targetId, request))
            ResponseEntity.ok().build<Any>()
        else
            ResponseEntity.badRequest().build<Any>()
    }

    // RatingController.kt
    @GetMapping("/{targetId}/can-rate")
    fun canRate(@PathVariable targetId: String, @RequestParam authorUserId: String): ResponseEntity<CanRateResponse> {
        val result = ratingService.canRate(targetId, authorUserId)
        return ResponseEntity.ok(result)
    }
}