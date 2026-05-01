package com.example.backend.service

import com.example.backend.dto.RatingRequest
import com.example.backend.model.Rating
import com.example.backend.repository.RatingRepository
import com.example.backend.repository.UserRepository
import org.springframework.stereotype.Service

@Service
class RatingService(
    private val ratingRepository: RatingRepository,
    private val userRepository: UserRepository
) {
    fun submitRating(targetUserId: String, request: RatingRequest): Boolean {
        val author = userRepository.findById(request.authorUserId).orElse(null) ?: return false

        // sobrescreve rating anterior se já existir (enunciado exige isto)
        val existing = ratingRepository.findByTargetUserIdAndAuthorUserId(
            targetUserId, request.authorUserId
        )
        val rating = existing?.copy(
            stars = request.stars,
            comment = request.comment
        ) ?: Rating(
            targetUserId = targetUserId,
            authorUserId = request.authorUserId,
            authorName = author.name,
            stars = request.stars,
            comment = request.comment
        )
        ratingRepository.save(rating)
        return true
    }
}