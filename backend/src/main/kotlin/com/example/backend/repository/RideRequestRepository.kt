package com.example.backend.repository

import com.example.backend.model.RideRequest
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface RideRequestRepository : JpaRepository<RideRequest, String> {
    fun findByPassengerId(passengerId: String): List<RideRequest>
    fun findByPassengerIdAndStatus(passengerId: String, status: String): List<RideRequest>
    fun findByStatus(status: String): List<RideRequest>
}