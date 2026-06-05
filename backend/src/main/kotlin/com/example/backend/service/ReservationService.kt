package com.example.backend.service

import com.example.backend.dto.CreateReservationRequest
import com.example.backend.dto.ReservationResponse
import com.example.backend.model.Reservation
import com.example.backend.repository.ReservationRepository
import com.example.backend.repository.RideRepository
import com.example.backend.repository.UserRepository
import org.springframework.stereotype.Service
import java.text.SimpleDateFormat
import java.util.*
import com.example.backend.dto.*

@Service
class ReservationService(
    private val reservationRepository: ReservationRepository,
    private val rideRepository: RideRepository,
    private val userRepository: UserRepository
) {
    /* 
    fun createReservation(rideId: String, request: CreateReservationRequest): ReservationResponse {
        val ride = rideRepository.findById(rideId)
            .orElseThrow { RuntimeException("Viagem não encontrada") }

        val activeCount = reservationRepository.countByRideIdAndStatus(rideId, "ACTIVE")
        if (activeCount >= ride.capacity)
            throw RuntimeException("Sem lugares disponíveis")

        val existing = reservationRepository.findByRideIdAndPassengerIdAndStatus(rideId, request.passengerId, "ACTIVE")
        if (existing != null)
            throw RuntimeException("Já tens uma reserva para esta viagem")

        val passenger = userRepository.findById(request.passengerId)
            .orElseThrow { RuntimeException("Utilizador não encontrado") }
        
        if (passenger.isBlocked)
            throw RuntimeException("Conta suspensa. Não é possível fazer reservas.")
        
        if (passenger.balance < ride.cost)
            throw RuntimeException("Saldo insuficiente")
        
        if (ride.driverUserId == request.passengerId)
            throw RuntimeException("Não podes reservar a tua própria viagem")

        

        userRepository.save(passenger.copy(balance = passenger.balance - ride.cost))
        val driver = userRepository.findById(ride.driverUserId)
            .orElseThrow { RuntimeException("Condutor não encontrado") }
        userRepository.save(driver.copy(balance = driver.balance + ride.cost))

        val pin = (100000..999999).random().toString()

        val reservation = reservationRepository.save(
            Reservation(
                rideId = rideId,
                passengerId = request.passengerId,
                weatherCondition = request.weatherCondition,
                status = "ACTIVE",
                amountPaid = ride.cost,
                createdAt = SimpleDateFormat("dd/MM/yyyy HH:mm").format(Date()),
                confirmationPin = pin
            )
        )
        rideRepository.save(ride.copy(version = ride.version + 1))
        return toResponse(reservation)
    }
    */



    fun createReservation(rideId: String, request: CreateReservationRequest): ReservationResponse {
        val ride = rideRepository.findById(rideId).orElseThrow { RuntimeException("Viagem não encontrada") }
    
        // para viagens recorrentes, verificar duplicado por (rideId, passengerId, occurrenceDate)
        val existing = if (ride.recurrence != "NONE" && request.occurrenceDate.isNotBlank()) {
            reservationRepository.findByRideIdAndPassengerIdAndStatusAndOccurrenceDate(
                rideId, request.passengerId, "ACTIVE", request.occurrenceDate
            )
        } else {
            reservationRepository.findByRideIdAndPassengerIdAndStatus(
                rideId, request.passengerId, "ACTIVE"
            )
        }
        if (existing != null)
            throw RuntimeException("Já tens uma reserva para esta ocorrência")
    
        // contar lugares apenas para aquela ocorrência
        val activeCount = if (ride.recurrence != "NONE" && request.occurrenceDate.isNotBlank()) {
            reservationRepository.countByRideIdAndStatusAndOccurrenceDate(
                rideId, "ACTIVE", request.occurrenceDate
            )
        } else {
            reservationRepository.countByRideIdAndStatus(rideId, "ACTIVE")
        }
        if (activeCount >= ride.capacity)
            throw RuntimeException("Sem lugares disponíveis")
    
        val passenger = userRepository.findById(request.passengerId)
            .orElseThrow { RuntimeException("Utilizador não encontrado") }
        if (passenger.isBlocked)
            throw RuntimeException("Conta suspensa.")
        if (passenger.balance < ride.cost)
            throw RuntimeException("Saldo insuficiente")
        if (ride.driverUserId == request.passengerId)
            throw RuntimeException("Não podes reservar a tua própria viagem")
    
        userRepository.save(passenger.copy(balance = passenger.balance - ride.cost))
        val driver = userRepository.findById(ride.driverUserId)
            .orElseThrow { RuntimeException("Condutor não encontrado") }
        userRepository.save(driver.copy(balance = driver.balance + ride.cost))
    
        val pin = (100000..999999).random().toString()
    
        val reservation = reservationRepository.save(
            Reservation(
                rideId = rideId,
                passengerId = request.passengerId,
                weatherCondition = request.weatherCondition,
                status = "ACTIVE",
                amountPaid = ride.cost,
                createdAt = SimpleDateFormat("dd/MM/yyyy HH:mm").format(Date()),
                confirmationPin = pin,
                occurrenceDate = request.occurrenceDate  // ← guardar
            )
        )
        rideRepository.save(ride.copy(version = ride.version + 1))
        return toResponse(reservation)
    }





    fun cancelReservation(reservationId: String, passengerId: String, weatherCancellation: Boolean = false): ReservationResponse {
        val reservation = reservationRepository.findById(reservationId)
            .orElseThrow { RuntimeException("Reserva não encontrada") }
        if (reservation.passengerId != passengerId)
            throw RuntimeException("Não autorizado")
        if (reservation.status != "ACTIVE")
            throw RuntimeException("Reserva já cancelada")

        val ride = rideRepository.findById(reservation.rideId)
            .orElseThrow { RuntimeException("Viagem não encontrada") }


        //val shouldRefund = weatherCancellation || isWithinCancellationDeadline(ride.departureTime, ride.cancellationDeadlineHours)
        val isWeatherEligible = reservation.weatherCondition != "NONE"
        val shouldRefund = (weatherCancellation && isWeatherEligible)
                || isWithinCancellationDeadline(ride.departureTime, ride.cancellationDeadlineHours)


        if (shouldRefund) {
            val passenger = userRepository.findById(passengerId)
                .orElseThrow { RuntimeException("Utilizador não encontrado") }
            userRepository.save(passenger.copy(balance = passenger.balance + reservation.amountPaid))
            val driver = userRepository.findById(ride.driverUserId)
                .orElseThrow { RuntimeException("Condutor não encontrado") }
            userRepository.save(driver.copy(balance = maxOf(0.0, driver.balance - reservation.amountPaid)))
        }

        rideRepository.save(ride.copy(version = ride.version + 1))
        return toResponse(reservationRepository.save(reservation.copy(status = "CANCELLED")))
    }

    fun getUserReservationForRide(rideId: String, passengerId: String, occurrenceDate: String = ""): ReservationResponse? {
        return if (occurrenceDate.isNotBlank()) {
            reservationRepository.findByRideIdAndPassengerIdAndStatusAndOccurrenceDate(
                rideId, passengerId, "ACTIVE", occurrenceDate
            )?.let { toResponse(it) }
        } else {
            reservationRepository.findByRideIdAndPassengerIdAndStatus(rideId, passengerId, "ACTIVE")
                ?.let { toResponse(it) }
        }
    }

    fun getReservationsByPassengerPaged(passengerId: String, page: Int, size: Int): List<ReservationResponse> {
        val allRides = reservationRepository.findByPassengerId(passengerId).sortedByDescending { it.id }
        val fromIndex = page * size

        if (fromIndex >= allRides.size) 
            return emptyList()

        val toIndex = minOf(fromIndex + size, allRides.size)
        
        return allRides.subList(fromIndex, toIndex).map { toResponse(it) }
    }


    fun getReservationsByPassenger(passengerId: String): List<ReservationResponse> =
            reservationRepository.findByPassengerId(passengerId).map { toResponse(it) }

    fun getActiveReservationsByPassenger(passengerId: String): List<ReservationResponse> =
        reservationRepository.findByPassengerIdAndStatus(passengerId, "ACTIVE").map { toResponse(it) }

    fun getActivePassengersForRide(rideId: String, driverUserId: String): List<PassengerAttendanceDto> {
        val ride = rideRepository.findById(rideId)
            .orElseThrow { RuntimeException("Viagem não encontrada") }
        if (ride.driverUserId != driverUserId)
            throw RuntimeException("Não autorizado")

        return reservationRepository.findByRideIdAndStatus(rideId, "ACTIVE").map { reservation ->
            val passenger = userRepository.findById(reservation.passengerId).orElse(null)
            PassengerAttendanceDto(
                reservationId = reservation.id ?: "",
                passengerId = reservation.passengerId,
                passengerName = passenger?.name ?: "Desconhecido",
                attended = reservation.attended
            )
        }
    }

    fun confirmAttendance(rideId: String, reservationId: String, driverUserId: String, pin: String): Boolean {
        val ride = rideRepository.findById(rideId)
            .orElseThrow { RuntimeException("Viagem não encontrada") }
        if (ride.driverUserId != driverUserId)
            throw RuntimeException("Não autorizado")

        val reservation = reservationRepository.findById(reservationId)
            .orElseThrow { RuntimeException("Reserva não encontrada") }
        if (reservation.rideId != rideId)
            throw RuntimeException("Reserva não pertence a esta viagem")
        if (reservation.status != "ACTIVE")
            throw RuntimeException("Reserva não está ativa")

        if (reservation.confirmationPin != pin) return false  // PIN errado

        //reservationRepository.save(reservation.copy(attended = true))
        reservationRepository.save(reservation.copy(attended = true, confirmationPin = ""))  // ← limpa PIN
        return true
    }


    /* 
    private fun isWithinCancellationDeadline(departureTime: String, deadlineHours: Int): Boolean {
        return try {
            val departure = SimpleDateFormat("dd/MM/yyyy HH:mm").parse(departureTime) ?: return true
            val cutoff = Date(departure.time - deadlineHours * 3_600_000L)
            Date().before(cutoff)
        } catch (_: Exception) { true }
    }
    */

    private fun isWithinCancellationDeadline(departureTime: String, deadlineHours: Int): Boolean {
        if (deadlineHours <= 0) return false  // ← prazo 0 = nunca reembolsa
        return try {
            val departure = SimpleDateFormat("dd/MM/yyyy HH:mm").parse(departureTime)
                ?: return false  // ← em caso de erro, não reembolsa
            val cutoff = Date(departure.time - deadlineHours * 3_600_000L)
            Date().before(cutoff) // ← se a data atual for antes do cutoff, reembolsa; caso contrário, não reembolsa
        } catch (_: Exception) { false }  // ← era true, agora é false
    }

    private fun toResponse(r: Reservation) = ReservationResponse(
        id = r.id ?: "",
        rideId = r.rideId,
        passengerId = r.passengerId,
        weatherCondition = r.weatherCondition,
        status = r.status,
        amountPaid = r.amountPaid,
        createdAt = r.createdAt,
        confirmationPin = r.confirmationPin,    
        attended = r.attended,
        occurrenceDate = r.occurrenceDate
    )


    fun getOccurrencesForRide(rideId: String, driverUserId: String): Map<String, List<PassengerAttendanceDto>> {
        val ride = rideRepository.findById(rideId)
            .orElseThrow { RuntimeException("Viagem não encontrada") }
        if (ride.driverUserId != driverUserId)
            throw RuntimeException("Não autorizado")
    
        val allReservations = reservationRepository.findByRideIdAndStatus(rideId, "ACTIVE")
    
        return allReservations
            .filter { it.occurrenceDate != null } 
            .groupBy { it.occurrenceDate!! } // O '!!' avisa o Kotlin que aqui a data nunca será nula
            .mapValues { (_, reservations) ->
                reservations.map { reservation ->
                    val passenger = userRepository.findById(reservation.passengerId).orElse(null)
                    PassengerAttendanceDto(
                        reservationId = reservation.id ?: "",
                        passengerId = reservation.passengerId,
                        passengerName = passenger?.name ?: "Desconhecido",
                        attended = reservation.attended
                    )
                }
            }
    }


}