package com.example.backend.repository

import com.example.backend.model.User
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface UserRepository : JpaRepository<User, String> {
    fun findByUsername(username: String): User?
    fun existsByUsername(username: String): Boolean
    fun existsByEmail(email: String): Boolean
    fun findByNameContainingIgnoreCaseOrUsernameContainingIgnoreCase(name: String, username: String): List<User>
}