package com.example.backend.service

import com.example.backend.dto.CanRateResponse
import com.example.backend.dto.RatingRequest
import com.example.backend.model.Rating
import com.example.backend.repository.RatingRepository
import com.example.backend.repository.ReservationRepository
import com.example.backend.repository.RideRepository
import com.example.backend.repository.UserRepository
import org.springframework.stereotype.Service
import java.text.SimpleDateFormat
import java.util.*

@Service
class RatingService(
    private val ratingRepository: RatingRepository,
    private val userRepository: UserRepository,
    private val rideRepository: RideRepository,
    private val reservationRepository: ReservationRepository
) {

    fun submitRating(targetUserId: String, request: RatingRequest): Boolean {
        val author = userRepository.findById(request.authorUserId).orElse(null) ?: return false

        // Utilizadores bloqueados não podem avaliar
        if (author.isBlocked) return false

        // Avaliações contadas do alvo, excluindo avaliação anterior deste autor (caso seja overwrite)
        val countedRatingsOfTarget = ratingRepository
            .findByTargetUserIdAndCountedInAverage(targetUserId, true)
            .filter { it.authorUserId != request.authorUserId }

        // Calcula novo trustScore do autor
        val newTrustScore = computeNewTrustScore(
            currentScore = author.trustScore,
            newStars = request.stars,
            countedRatings = countedRatingsOfTarget
        )

        val wasAlreadyShadowbanned = author.isShadowbanned
        val isNowShadowbanned = newTrustScore < 0.3
        val isNowBlocked = newTrustScore < 0.1

        // Se o autor acabou de entrar em shadowban, invalida todas as avaliações anteriores dele
        if (!wasAlreadyShadowbanned && isNowShadowbanned) {
            val previousRatings = ratingRepository.findByAuthorUserId(request.authorUserId)
            val toInvalidate = previousRatings.filter { it.countedInAverage }
                .map { it.copy(countedInAverage = false) }
            if (toInvalidate.isNotEmpty()) {
                ratingRepository.saveAll(toInvalidate)
            }
        }

        // A nova avaliação só conta se o autor não for shadowbanned após este rating
        val countedInAverage = !isNowShadowbanned

        // Guarda ou substitui a avaliação
        val existing = ratingRepository.findByTargetUserIdAndAuthorUserId(targetUserId, request.authorUserId)
        val ratingToSave = existing?.copy(
            stars = request.stars,
            comment = request.comment,
            role = request.role,
            countedInAverage = countedInAverage
        ) ?: Rating(
            targetUserId = targetUserId,
            authorUserId = request.authorUserId,
            authorName = author.name,
            stars = request.stars,
            comment = request.comment,
            role = request.role,
            countedInAverage = countedInAverage
        )
        ratingRepository.save(ratingToSave)

        // Atualiza o utilizador autor
        userRepository.save(
            author.copy(
                trustScore = newTrustScore,
                isShadowbanned = isNowShadowbanned,
                isBlocked = isNowBlocked
            )
        )

        return true
    }

    

    /**
     * Calcula o novo trustScore do autor com base no desvio entre a sua avaliação
     * e a média atual do alvo.
     *
     * Regras:
     *  - Menos de 3 avaliações no alvo → sem penalização nem benefício (média não é representativa)
     *  - Desvio ≤ 0.5 → +0.05 (muito próximo da média)
     *  - Desvio ≤ 1.0 → +0.02 (razoavelmente próximo)
     *  - Desvio em (1.0, 2.0) → sem alteração (zona neutra)
     *  - Desvio ≥ 2.0 → -0.10 (outlier claro)
     *  - Desvio ≥ 3.0 → -0.20 (outlier extremo)
     */
    private fun computeNewTrustScore(
        currentScore: Double,
        newStars: Int,
        countedRatings: List<Rating>
    ): Double {
        if (countedRatings.size < 3) return currentScore

        val average = countedRatings.sumOf { it.stars }.toDouble() / countedRatings.size
        val deviation = Math.abs(newStars.toDouble() - average)

        val delta = when {
            deviation <= 0.5 -> +0.05
            deviation <= 1.0 -> +0.02
            deviation >= 3.0 -> -0.20
            deviation >= 2.0 -> -0.10
            else             ->  0.00  // zona neutra: desvio entre 1.0 e 2.0
        }

        return (currentScore + delta).coerceIn(0.0, 1.0)
    }

    fun canRate(targetId: String, authorUserId: String): CanRateResponse {
        val now = Date()
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm")
    
        // Viagens onde o target foi condutor
        val ridesAsDriver = rideRepository.findByDriverUserId(targetId)
        val pastRidesAsDriver = ridesAsDriver.filter { ride ->
            try {
                val departure = sdf.parse(ride.departureTime) ?: return@filter false
                departure.before(now)
            } catch (_: Exception) { false }
        }
        val pastRideIdsAsDriver = pastRidesAsDriver.map { it.id ?: "" }.toSet()
    
        // O author foi passageiro numa viagem passada do target (condutor)
        val authorWasPassenger = reservationRepository
            .findByPassengerIdAndStatus(authorUserId, "ACTIVE")
            .any { it.rideId in pastRideIdsAsDriver }
    
        // Viagens passadas onde o author foi condutor
        val authorRidesAsDriver = rideRepository.findByDriverUserId(authorUserId)
        val pastAuthorRideIds = authorRidesAsDriver.filter { ride ->
            try {
                val departure = sdf.parse(ride.departureTime) ?: return@filter false
                departure.before(now)
            } catch (_: Exception) { false }
        }.map { it.id ?: "" }.toSet()
    
        // O target foi passageiro numa viagem passada do author (condutor)
        val targetWasPassenger = reservationRepository
            .findByPassengerIdAndStatus(targetId, "ACTIVE")
            .any { it.rideId in pastAuthorRideIds }
    
        return CanRateResponse(
            canRateAsPassenger = authorWasPassenger,
            canRateAsDriver = targetWasPassenger
        )
    }
}