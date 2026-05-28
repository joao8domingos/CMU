package com.example.backend.service

import com.example.backend.dto.*
import com.example.backend.repository.RatingRepository
import com.example.backend.repository.UserRepository
import com.example.backend.repository.VehicleRepository
import org.springframework.stereotype.Service
import com.example.backend.model.*

@Service
class UserService(
    private val userRepository: UserRepository,
    private val ratingRepository: RatingRepository,
    private val vehicleRepository: VehicleRepository
) {
    fun getUserProfile(userId: String, requesterId: String? = null): UserProfileResponse? {
        val user = userRepository.findById(userId).orElse(null) ?: return null
        val allRatings = ratingRepository.findByTargetUserId(userId)
        val vehicles = vehicleRepository.findByUserId(userId)

        val countedRatings = allRatings.filter { it.countedInAverage }
    
        val ratingsAsDriver    = countedRatings.filter { it.role == "DRIVER" }
        val ratingsAsPassenger = countedRatings.filter { it.role == "PASSENGER" }
    

        val average = if (countedRatings.isEmpty()) 0f
            else countedRatings.sumOf { it.stars }.toFloat() / countedRatings.size

        val isOwnProfile = requesterId != null && requesterId == userId
    
        return UserProfileResponse(
            id = user.id,
            name = user.name,
            username = user.username,
            email = if (isOwnProfile) user.email else maskEmail(user.email),
            photoBase64 = user.photoBase64,
            averageRating = average,
            totalRatings = countedRatings.size,
            ratings = toRatingMap(countedRatings),
            ratingsAsDriver = toRatingMap(ratingsAsDriver),
            ratingsAsPassenger = toRatingMap(ratingsAsPassenger),
            comments = countedRatings.map { CommentDto(it.authorName, it.stars, it.comment) },
            commentsAsDriver = ratingsAsDriver.map { CommentDto(it.authorName, it.stars, it.comment) },
            commentsAsPassenger = ratingsAsPassenger.map { CommentDto(it.authorName, it.stars, it.comment) },
            vehicles = vehicles.map {
                VehicleDto(it.id, it.brand, it.model, it.plate, it.capacity, it.photoBase64)
            },
            balance = user.balance
        )
    }

    private fun maskEmail(email: String): String {
        val atIndex = email.indexOf('@')
        if (atIndex <= 1) return "***@***"
        return "${email[0]}***${email.substring(atIndex)}"
        // ex: "miguel@gmail.com" → "m***@gmail.com"
    }

    private fun toRatingMap(list: List<Rating>): Map<Int, Int> =
        mapOf(5 to 0, 4 to 0, 3 to 0, 2 to 0, 1 to 0).toMutableMap().also { map ->
        list.forEach { map[it.stars] = (map[it.stars] ?: 0) + 1 }
    }
    
    fun updateUser(userId: String, request: UpdateUserRequest): Boolean {
        val user = userRepository.findById(userId).orElse(null) ?: return false
        userRepository.save(user.copy(name = request.name, email = request.email))
        return true
    }

    fun updatePhoto(userId: String, photoBase64: String): Boolean {
        val user = userRepository.findById(userId).orElse(null) ?: return false
        userRepository.save(user.copy(photoBase64 = photoBase64))
        return true
    }

    fun searchUsers(query: String, page: Int, size: Int): List<UserSearchResult> {
        val allResults = userRepository.findByNameContainingIgnoreCaseOrUsernameContainingIgnoreCase(query, query)
        .filter { !it.isBlocked && !it.isShadowbanned}        
        // paginação manual
        val fromIndex = page * size

        if (fromIndex >= allResults.size) 
            return emptyList()

        val toIndex = minOf(fromIndex + size, allResults.size)
        
        return allResults.subList(fromIndex, toIndex).map { user ->
            //val ratings = ratingRepository.findByTargetUserId(user.id ?: "")
            val countedRatings = ratingRepository
                .findByTargetUserIdAndCountedInAverage(user.id ?: "", true)
            val average = if (countedRatings.isEmpty()) 0f
                else countedRatings.sumOf { it.stars }.toFloat() / countedRatings.size
                
            //UserSearchResult(user.id, user.name, user.username, average, ratings.size)
            UserSearchResult(
                id = user.id,
                name = user.name,
                username = user.username,
                averageRating = average,
                totalRatings = countedRatings.size,
                photoBase64 = user.photoBase64
            )
        }
    }

    fun addBalance(userId: String, amount: Double): Double {
        val user = userRepository.findById(userId).orElseThrow { RuntimeException("Utilizador não encontrado") }
        val updated = userRepository.save(user.copy(balance = amount))
        return updated.balance
    }

    fun getBalance(userId: String): Double =
        userRepository.findById(userId).orElseThrow { RuntimeException("Utilizador não encontrado") }.balance



}