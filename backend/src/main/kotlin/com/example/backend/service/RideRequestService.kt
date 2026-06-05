package com.example.backend.service

import com.example.backend.dto.CreateRideRequestRequest
import com.example.backend.dto.RideRequestResponse
import com.example.backend.model.RideRequest
import com.example.backend.model.Ride
import com.example.backend.repository.RideRepository
import com.example.backend.repository.RideRequestRepository
import com.example.backend.repository.ReservationRepository
import org.springframework.stereotype.Service
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.*

@Service
class RideRequestService(
    private val rideRequestRepository: RideRequestRepository,
    private val rideRepository: RideRepository,
    private val reservationRepository: ReservationRepository
) {

    fun createRequest(req: CreateRideRequestRequest): RideRequestResponse {
        val saved = rideRequestRepository.save(
            RideRequest(
                passengerId = req.passengerId,
                departureLat = req.departureLat,
                departureLng = req.departureLng,
                departureAddress = req.departureAddress,
                departureRadiusKm = req.departureRadiusKm,
                arrivalLat = req.arrivalLat,
                arrivalLng = req.arrivalLng,
                arrivalAddress = req.arrivalAddress,
                arrivalRadiusKm = req.arrivalRadiusKm,
                departureDate = req.departureDate,
                departureTime = req.departureTime,
                toleranceBeforeMin = req.toleranceBeforeMin,
                toleranceAfterMin = req.toleranceAfterMin,
                recurrence = req.recurrence,
                maxCost = req.maxCost,
                weatherCondition = req.weatherCondition,
                notes = req.notes,
                status = "ACTIVE",
                createdAt = req.clientCreatedAt?.let { SimpleDateFormat("dd/MM/yyyy HH:mm").format(Date(it)) } ?: SimpleDateFormat("dd/MM/yyyy HH:mm").format(Date())
            )
        )
        return toResponse(saved)
    }

    fun getRequestsByPassenger(passengerId: String): List<RideRequestResponse> =
        rideRequestRepository.findByPassengerId(passengerId).map { toResponse(it) }

    fun getRequestsByPassengerPaged(passengerId: String, page: Int, size: Int): List<RideRequestResponse> {

        val all = rideRequestRepository.findByPassengerId(passengerId)
        val fromIndex = page * size

        if (fromIndex >= all.size) // se o índice inicial for maior que o número total de pedidos, retorna lista vazia
            return emptyList()

        val toIndex = minOf(fromIndex + size, all.size)
        
        return all.subList(fromIndex, toIndex).map { toResponse(it) } // retorna apenas a sublista correspondente à página solicitada
    }

    fun cancelRequest(requestId: String, passengerId: String): RideRequestResponse {
        val req = rideRequestRepository.findById(requestId)
            .orElseThrow { RuntimeException("Pedido não encontrado") }
        if (req.passengerId != passengerId) throw RuntimeException("Não autorizado")
        return toResponse(rideRequestRepository.save(req.copy(status = "CANCELLED")))
    }

    //Filtra viagens ativas com capacidade disponível que satisfaçam os requisitos geográficos e temporais dos pedidos do user.
    fun findMatchingRides(passengerId: String): List<String> {
        val activeRequests = rideRequestRepository.findByPassengerIdAndStatus(passengerId, "ACTIVE") // se o passageiro não tiver pedidos ativos, não há correspondências a serem feitas
        if (activeRequests.isEmpty()) return emptyList()

        return rideRepository.findAll().filter { ride ->
            val seats = (ride.capacity -
                    reservationRepository.countByRideIdAndStatus(ride.id ?: "", "ACTIVE")).toInt()
            if (seats <= 0) return@filter false
            activeRequests.any { req -> rideMatchesRequest(ride, req) }
        }.map { it.id ?: "" }
    }

    private fun rideMatchesRequest(ride: Ride, req: RideRequest): Boolean {
        // raio de partida
        if (haversineKm(req.departureLat, req.departureLng, ride.departureLat, ride.departureLng)
            > req.departureRadiusKm) return false
    
        // raio de chegada
        if (haversineKm(req.arrivalLat, req.arrivalLng, ride.arrivalLat, ride.arrivalLng)
            > req.arrivalRadiusKm) return false
    
        // verificação de data considerando recorrência da VIAGEM
        val rideDateStr = ride.departureTime.substringBefore(" ").trim()
        val requestDate = req.departureDate
    
        val dateMatches = when (ride.recurrence) {
            "DAILY"  -> isDateAfterOrEqual(requestDate, rideDateStr)
            "WEEKLY" -> isDateAfterOrEqual(requestDate, rideDateStr) &&
                        getDayOfWeek(requestDate) == getDayOfWeek(rideDateStr)
            else -> when (req.recurrence) {
                "NONE"   -> rideDateStr == requestDate
                "WEEKLY" -> getDayOfWeek(rideDateStr) == getDayOfWeek(requestDate)
                "DAILY"  -> true
                else     -> rideDateStr == requestDate
            }
        }
        if (!dateMatches) return false
    
        // janela horária
        val rideMin    = parseTimeToMinutes(ride.departureTime.substringAfter(" ").trim())
        val desiredMin = parseTimeToMinutes(req.departureTime)
        if (rideMin < desiredMin - req.toleranceBeforeMin) return false
        if (rideMin > desiredMin + req.toleranceAfterMin)  return false
    
        // custo máximo
        val cost = req.maxCost
        if (cost != null && ride.cost > cost) return false
    
        return true
    }

    private fun isDateAfterOrEqual(date: String, startDate: String): Boolean {
        return try {
            val sdf = java.text.SimpleDateFormat("dd/MM/yyyy")
            val d = sdf.parse(date) ?: return false
            val start = sdf.parse(startDate) ?: return false
            !d.before(start)
        } catch (_: Exception) { false }
    }

    private fun getDayOfWeek(ddmmyyyy: String): Int = try {
        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
        val cal = java.util.Calendar.getInstance()
        cal.time = sdf.parse(ddmmyyyy)!!
        cal.get(java.util.Calendar.DAY_OF_WEEK)
    } catch (_: Exception) { -1 }


    // Haversine formula para calcular a distância em km entre dois pontos geográficos
    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val R = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return R * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    private fun parseTimeToMinutes(time: String): Int = try {
        val p = time.split(":")
        p[0].toInt() * 60 + p[1].toInt()
    } catch (_: Exception) { 0 }

    fun getAllActive(): List<RideRequestResponse> = rideRequestRepository.findByStatus("ACTIVE").map { toResponse(it) }

    private fun toResponse(r: RideRequest) = RideRequestResponse(
        id = r.id ?: "",
        passengerId = r.passengerId,
        departureLat = r.departureLat,
        departureLng = r.departureLng,
        departureAddress = r.departureAddress,
        departureRadiusKm = r.departureRadiusKm,
        arrivalLat = r.arrivalLat,
        arrivalLng = r.arrivalLng,
        arrivalAddress = r.arrivalAddress,
        arrivalRadiusKm = r.arrivalRadiusKm,
        departureDate = r.departureDate,
        departureTime = r.departureTime,
        toleranceBeforeMin = r.toleranceBeforeMin,
        toleranceAfterMin = r.toleranceAfterMin,
        recurrence = r.recurrence,
        maxCost = r.maxCost,
        weatherCondition = r.weatherCondition,
        notes = r.notes,
        status = r.status,
        createdAt = r.createdAt
    )
}