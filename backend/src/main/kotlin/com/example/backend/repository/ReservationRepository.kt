package com.example.backend.repository

import com.example.backend.model.Reservation
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface ReservationRepository : JpaRepository<Reservation, String> {
    fun findByRideIdAndStatus(rideId: String, status: String): List<Reservation>
    fun findByRideIdAndPassengerIdAndStatus(rideId: String, passengerId: String, status: String): Reservation?
    fun countByRideIdAndStatus(rideId: String, status: String): Long
    fun findByPassengerId(passengerId: String): List<Reservation>
    fun findByPassengerIdAndStatus(passengerId: String, status: String): List<Reservation>
    fun findByRideIdAndPassengerIdAndStatusAndOccurrenceDate(rideId: String, passengerId: String, status: String, occurrenceDate: String): Reservation?
    fun countByRideIdAndStatusAndOccurrenceDate(rideId: String, status: String, occurrenceDate: String): Long
    fun findByRideIdAndStatusAndOccurrenceDate(rideId: String, status: String, occurrenceDate: String): List<Reservation>
}