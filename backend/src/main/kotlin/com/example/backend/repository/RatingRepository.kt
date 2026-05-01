package com.example.backend.repository

import com.example.backend.model.Rating
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface RatingRepository : JpaRepository<Rating, String> {
    fun findByTargetUserId(targetUserId: String): List<Rating>
    fun findByTargetUserIdAndAuthorUserId(targetUserId: String, authorUserId: String): Rating?
}