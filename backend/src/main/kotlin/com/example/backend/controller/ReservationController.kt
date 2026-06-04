package com.example.backend.controller

import com.example.backend.dto.CreateReservationRequest
import com.example.backend.dto.ReservationResponse
import com.example.backend.service.ReservationService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import com.example.backend.dto.*


@RestController
@RequestMapping("/rides")
@CrossOrigin(origins = ["*"])
class ReservationController(private val reservationService: ReservationService) {

    @PostMapping("/{rideId}/reservations")
    fun createReservation(
        @PathVariable rideId: String,
        @RequestBody request: CreateReservationRequest
    ): ResponseEntity<ReservationResponse> = try {
        ResponseEntity.ok(reservationService.createReservation(rideId, request))
    } catch (e: Exception) {
        ResponseEntity.badRequest().build()
    }

    @DeleteMapping("/{rideId}/reservations/{reservationId}")
    fun cancelReservation(
        @PathVariable rideId: String,
        @PathVariable reservationId: String,
        @RequestParam passengerId: String,
        @RequestParam(defaultValue = "false") weatherCancellation: Boolean  
    ): ResponseEntity<ReservationResponse> = try {
        ResponseEntity.ok(reservationService.cancelReservation(reservationId, passengerId, weatherCancellation))
    } catch (e: Exception) {
        ResponseEntity.badRequest().build()
    }

    @GetMapping("/{rideId}/reservations/user/{passengerId}")
    fun getUserReservation(
        @PathVariable rideId: String,
        @PathVariable passengerId: String,
        @RequestParam(required = false, defaultValue = "") occurrenceDate: String
    ): ResponseEntity<ReservationResponse> {
        val r = reservationService.getUserReservationForRide(rideId, passengerId, occurrenceDate)
        return if (r != null) ResponseEntity.ok(r) else ResponseEntity.notFound().build()
    }

    @GetMapping("/passenger/{passengerId}")
    fun getReservationsByPassenger(@PathVariable passengerId: String): ResponseEntity<List<ReservationResponse>> =
        ResponseEntity.ok(reservationService.getReservationsByPassenger(passengerId))

    @GetMapping("/passenger/pages/{passengerId}")
    fun getReservationsByPassengerPaged(
        @PathVariable passengerId: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int
    ): ResponseEntity<List<ReservationResponse>> =
        ResponseEntity.ok(reservationService.getReservationsByPassengerPaged(passengerId, page, size))

    
    @GetMapping("/reservations/passenger/{passengerId}")
    fun getPassengerReservations(
        @PathVariable passengerId: String
    ): ResponseEntity<List<ReservationResponse>> =
        ResponseEntity.ok(reservationService.getActiveReservationsByPassenger(passengerId))

    // condutor vai buscar lista de passageiros de uma viagem
    @GetMapping("/{rideId}/passengers")
    fun getActivePassengers(
        @PathVariable rideId: String,
        @RequestParam driverUserId: String
    ): ResponseEntity<List<PassengerAttendanceDto>> = try {
        ResponseEntity.ok(reservationService.getActivePassengersForRide(rideId, driverUserId))
    } catch (e: Exception) {
        ResponseEntity.badRequest().build()
    }

    // condutor confirma presença de um passageiro com o PIN
    @PostMapping("/{rideId}/reservations/{reservationId}/confirm")
    fun confirmAttendance(
        @PathVariable rideId: String,
        @PathVariable reservationId: String,
        @RequestBody request: ConfirmAttendanceRequest
    ): ResponseEntity<ConfirmAttendanceResponse> {
        return try {
            val success = reservationService.confirmAttendance(
                rideId, reservationId, request.driverUserId, request.pin
            )
            if (success)
                ResponseEntity.ok(ConfirmAttendanceResponse(true, "Presença confirmada"))
            else
                ResponseEntity.ok(ConfirmAttendanceResponse(false, "PIN incorreto"))
        } catch (e: Exception) {
            ResponseEntity.ok(ConfirmAttendanceResponse(false, e.message ?: "Erro"))
        }
    }

    @GetMapping("/{rideId}/occurrences")
    fun getOccurrences(
        @PathVariable rideId: String,
        @RequestParam driverUserId: String
    ): ResponseEntity<Map<String, List<PassengerAttendanceDto>>> = try {
        ResponseEntity.ok(reservationService.getOccurrencesForRide(rideId, driverUserId))
    } catch (e: Exception) {
        ResponseEntity.badRequest().build()
    }

}