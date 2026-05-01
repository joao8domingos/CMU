package com.example.backend.repository

import com.example.backend.model.Vehicle
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface VehicleRepository : JpaRepository<Vehicle, String> {
    fun findByUserId(userId: String): List<Vehicle>
    fun deleteByIdAndUserId(id: String, userId: String)
}