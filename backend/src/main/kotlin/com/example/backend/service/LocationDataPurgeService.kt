package com.example.backend.service

import com.example.backend.repository.RideRepository
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.text.SimpleDateFormat
import java.util.*

@Service
class LocationDataPurgeService(
    private val rideRepository: RideRepository
) {
    private val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm")
    private val oneDayMs = 24 * 3_600_000L

    // Corre uma vez por dia
    @Scheduled(fixedDelay = 86_400_000)
    fun purgeLocationPhotos() {
        val now = Date()

        val ridesToPurge = rideRepository.findAll().filter { ride ->
            try {
                val departure = sdf.parse(ride.departureTime) ?: return@filter false
                val passedOneDay = (now.time - departure.time) >= oneDayMs
                val hasPhotos = ride.departurePhotoBase64 != null || ride.arrivalPhotoBase64 != null
                passedOneDay && hasPhotos
            } catch (_: Exception) { false }
        }

        for (ride in ridesToPurge) {
            rideRepository.save(
                ride.copy(
                    departurePhotoBase64 = null,
                    arrivalPhotoBase64 = null
                )
            )
        }
    }
}