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
    fun getUserProfile(userId: String): UserProfileResponse? {
        val user = userRepository.findById(userId).orElse(null) ?: return null
        val ratings = ratingRepository.findByTargetUserId(userId)
        val vehicles = vehicleRepository.findByUserId(userId)
    
        fun toRatingMap(list: List<Rating>): Map<Int, Int> =
            mapOf(5 to 0, 4 to 0, 3 to 0, 2 to 0, 1 to 0).toMutableMap().also { map ->
                list.forEach { map[it.stars] = (map[it.stars] ?: 0) + 1 }
            }
    
        val ratingsAsDriver    = ratings.filter { it.role == "DRIVER" }
        val ratingsAsPassenger = ratings.filter { it.role == "PASSENGER" }
    

        //Dados para gráfico de barras: contagem de cada classificação (1 a 5 estrelas) no perfil do user
        val ratingMap = mapOf(5 to 0, 4 to 0, 3 to 0, 2 to 0, 1 to 0).toMutableMap()
        ratings.forEach { ratingMap[it.stars] = (ratingMap[it.stars] ?: 0) + 1 }

        val average = if (ratings.isEmpty()) 0f
            else ratings.sumOf { it.stars }.toFloat() / ratings.size
    
        return UserProfileResponse(
            id = user.id,
            name = user.name,
            username = user.username,
            email = user.email,
            photoBase64 = user.photoBase64,
            averageRating = average,
            totalRatings = ratings.size,
            ratings = toRatingMap(ratings),
            ratingsAsDriver = toRatingMap(ratingsAsDriver),
            ratingsAsPassenger = toRatingMap(ratingsAsPassenger),
            comments = ratings.map { CommentDto(it.authorName, it.stars, it.comment) },
            commentsAsDriver = ratingsAsDriver.map { CommentDto(it.authorName, it.stars, it.comment) },
            commentsAsPassenger = ratingsAsPassenger.map { CommentDto(it.authorName, it.stars, it.comment) },
            vehicles = vehicles.map {
                VehicleDto(it.id, it.brand, it.model, it.plate, it.capacity, it.photoBase64)
            },
            balance = user.balance
        )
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
        
        // paginação manual
        val fromIndex = page * size

        if (fromIndex >= allResults.size) 
            return emptyList()

        val toIndex = minOf(fromIndex + size, allResults.size)
        
        return allResults.subList(fromIndex, toIndex).map { user ->
            val ratings = ratingRepository.findByTargetUserId(user.id ?: "")
            val average = if (ratings.isEmpty()) 0f
                else ratings.sumOf { it.stars }.toFloat() / ratings.size
                
            UserSearchResult(user.id, user.name, user.username, average, ratings.size)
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