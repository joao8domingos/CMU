package com.example.backend.repository

import com.example.backend.model.Ride
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface RideRepository : JpaRepository<Ride, String> {
    fun findByDriverUserId(driverUserId: String): List<Ride>
}