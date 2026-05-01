package com.example.backend.controller

import com.example.backend.dto.RatingRequest
import com.example.backend.service.RatingService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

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
}