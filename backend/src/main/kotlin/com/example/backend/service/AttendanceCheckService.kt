package com.example.backend.service

import com.example.backend.repository.ReservationRepository
import com.example.backend.repository.RideRepository
import com.example.backend.repository.UserRepository
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import java.text.SimpleDateFormat
import java.util.*

@Service
class AttendanceCheckService(
    private val rideRepository: RideRepository,
    private val reservationRepository: ReservationRepository,
    private val userRepository: UserRepository
) {
    private val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm")
    private val threeHoursMs = 3 * 3_600_000L

    // Corre a cada 30 minutos
    @Scheduled(fixedDelay = 1_800_000)
    fun checkAttendance() {
        val now = Date()

        // Viagens ativas cuja hora de partida já passou há mais de 3 horas
        val ridesToProcess = rideRepository.findAll().filter { ride ->
            if (ride.status != "ACTIVE") return@filter false
            try {
                val departure = sdf.parse(ride.departureTime) ?: return@filter false
                (now.time - departure.time) >= threeHoursMs
            } catch (_: Exception) { false }
        }

        for (ride in ridesToProcess) {
            val activeReservations = reservationRepository.findByRideIdAndStatus(ride.id ?: "", "ACTIVE")

            // Se não há reservas ou todas já foram processadas (attended != null), salta
            val unprocessed = activeReservations.filter { it.attended == null }
            if (unprocessed.isEmpty()) continue

            val confirmed = activeReservations.count { it.attended == true }
            val total = activeReservations.size
            val rate = confirmed.toDouble() / total

            when {
                rate == 0.0 -> {
                    penalizeUser(ride.driverUserId, -0.15)
                    // passageiros não são penalizados — culpa é do condutor
                }
                rate < 1.0 -> {
                    unprocessed.forEach { reservation ->
                        penalizeUser(reservation.passengerId, -0.10)
                    }
                }
                // rate == 1.0 → ninguém penalizado
            }

            // Marca SEMPRE como processado para não reprocessar na próxima execução
            unprocessed.forEach { reservation ->
                reservationRepository.save(reservation.copy(attended = false, confirmationPin = ""))
            }
        }
    }

    private fun penalizeUser(userId: String, delta: Double) {
        val user = userRepository.findById(userId).orElse(null) ?: return
        val newTrustScore = (user.trustScore + delta).coerceIn(0.0, 1.0)
        userRepository.save(
            user.copy(
                trustScore = newTrustScore,
                isShadowbanned = newTrustScore < 0.3,
                isBlocked = newTrustScore < 0.1
            )
        )
    }
}