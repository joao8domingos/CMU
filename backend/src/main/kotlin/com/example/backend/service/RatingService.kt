package com.example.backend.service

import com.example.backend.dto.RatingRequest
import com.example.backend.dto.CanRateResponse
import com.example.backend.model.Rating
import com.example.backend.repository.RatingRepository
import com.example.backend.repository.UserRepository
import com.example.backend.repository.RideRepository
import com.example.backend.repository.ReservationRepository
import org.springframework.stereotype.Service

@Service
class RatingService(
    private val ratingRepository: RatingRepository,
    private val userRepository: UserRepository,
    private val rideRepository: RideRepository,
    private val reservationRepository: ReservationRepository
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

    // RatingService.kt — adiciona
    fun canRate(targetId: String, authorUserId: String): CanRateResponse {

        // author foi passageiro numa viagem em que target era condutor?
        val ridesAsDriver = rideRepository.findByDriverUserId(targetId)
        val rideIdsAsDriver = ridesAsDriver.map { it.id ?: "" }.toSet()
        val authorWasPassenger = reservationRepository.findByPassengerIdAndStatus(authorUserId, "ACTIVE").any { it.rideId in rideIdsAsDriver }

        // author era condutor e target foi passageiro numa viagem dele?
        val authorRidesAsDriver = rideRepository.findByDriverUserId(authorUserId)
        val authorRideIds = authorRidesAsDriver.map { it.id ?: "" }.toSet()
        val targetWasPassenger = reservationRepository
            .findByPassengerIdAndStatus(targetId, "ACTIVE")
            .any { it.rideId in authorRideIds }

        return CanRateResponse(
            canRateAsPassenger = authorWasPassenger,
            canRateAsDriver = targetWasPassenger
        )
    }
}