package com.example.backend.service

import com.example.backend.dto.CreateRideRequest
import com.example.backend.dto.FavoriteLocationResponse
import com.example.backend.dto.RideResponse
import com.example.backend.model.Ride
import com.example.backend.repository.UserRepository
import com.example.backend.repository.RideRepository
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.springframework.stereotype.Service
import kotlin.math.*
import com.example.backend.repository.ReservationRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Calendar

@Service
class RideService(private val rideRepository: RideRepository, private val reservationRepository: ReservationRepository, private val userRepository: UserRepository) {

    private val mapper = jacksonObjectMapper()

    fun createRide(request: CreateRideRequest): RideResponse {
        val driver = userRepository.findById(request.driverUserId)
            .orElseThrow { RuntimeException("Utilizador não encontrado") }

        if (driver.isBlocked)
            throw RuntimeException("Conta suspensa. Não é possível criar viagens.")

        var cancel = request.cancellationDeadlineHours
        if (request.recurrence == "DAILY")
            cancel = minOf(request.cancellationDeadlineHours, 23)

        val ride = rideRepository.save(
            Ride(
                driverUserId = request.driverUserId,
                departureLat = request.departureLat,
                departureLng = request.departureLng,
                departureAddress = request.departureAddress,
                arrivalLat = request.arrivalLat,
                arrivalLng = request.arrivalLng,
                arrivalAddress = request.arrivalAddress,
                departureTime = request.departureTime,
                estimatedArrivalTime = request.estimatedArrivalTime,
                cost = request.cost,
                capacity = request.capacity,
                cancellationDeadlineHours = cancel,
                recurrence = request.recurrence,
                vehiclePlate = request.vehiclePlate,
                vehiclePhotosJson = mapper.writeValueAsString(request.vehiclePhotosBase64),
                departurePhotoBase64 = request.departurePhotoBase64,
                arrivalPhotoBase64 = request.arrivalPhotoBase64,
                notes = request.notes,
                isFavoriteDeparture = request.isFavoriteDeparture,
                createdAt = request.clientCreatedAt?.let { SimpleDateFormat("dd/MM/yyyy HH:mm").format(Date(it)) } ?: SimpleDateFormat("dd/MM/yyyy HH:mm").format(Date())
            )
        )
        return toResponse(ride)
    }

    fun getRidesByDriver(driverUserId: String): List<RideResponse> =
        rideRepository.findByDriverUserId(driverUserId)
            .filter { it.status == "ACTIVE" }
            .map { toResponse(it) }

    fun getFavoriteLocations(driverUserId: String): List<FavoriteLocationResponse> =
        rideRepository
            .findByDriverUserId(driverUserId)
            .filter { it.isFavoriteDeparture }
            .map { FavoriteLocationResponse(it.departureAddress, it.departureLat, it.departureLng) }
            .distinctBy { it.address }
    

    
    fun searchRides(
        departureLat: Double,
        departureLng: Double,
        departureRadiusKm: Double,
        arrivalLat: Double?,
        arrivalLng: Double?,
        arrivalRadiusKm: Double,
        date: String?,
        timeFrom: String?,
        timeTo: String?,
        page: Int,
        size: Int
    ): List<RideResponse> {
        val filtered = rideRepository.findAll().filter { ride ->

            if (ride.status != "ACTIVE") return@filter false

            val driver = userRepository.findById(ride.driverUserId).orElse(null)
            if (driver?.isShadowbanned == true) return@filter false

            // Raio de partida
            if (haversineKm(departureLat, departureLng, ride.departureLat, ride.departureLng) > departureRadiusKm)
                return@filter false

            // Raio de chegada (só se o destino foi fornecido)
            if (arrivalLat != null && arrivalLng != null) {
                if (haversineKm(arrivalLat, arrivalLng, ride.arrivalLat, ride.arrivalLng) > arrivalRadiusKm)
                    return@filter false
            }

            // Filtro de data — departureTime tem formato "dd/MM/yyyy HH:mm"
            if (date != null) {
                val rideDateStr = ride.departureTime.substringBefore(" ").trim()
                val matchesDate = when (ride.recurrence) {
                    "NONE"   -> rideDateStr == date
                    "DAILY"  -> isDateAfterOrEqual(date, rideDateStr)
                    "WEEKLY" -> isDateAfterOrEqual(date, rideDateStr) && getDayOfWeek(date) == getDayOfWeek(rideDateStr)
                    else     -> rideDateStr == date
                }
                if (!matchesDate) return@filter false
            }

            // Filtro de janela horária
            if (timeFrom != null || timeTo != null) {
                val rideMinutes = parseTimeToMinutes(ride.departureTime.substringAfter(" ").trim())
                if (timeFrom != null && rideMinutes < parseTimeToMinutes(timeFrom)) return@filter false
                if (timeTo != null && rideMinutes > parseTimeToMinutes(timeTo)) return@filter false
            }

            true
        }

        //return filtered.drop(page * size).take(size).map { toResponse(it) }
        return filtered.drop(page * size).take(size).map { toPublicResponse(it, date ?: "")}
    }

    private fun isDateAfterOrEqual(date: String, startDate: String): Boolean {
        return try {
            val sdf = SimpleDateFormat("dd/MM/yyyy")
            val d = sdf.parse(date) ?: return false
            val start = sdf.parse(startDate) ?: return false
            !d.before(start)
        } catch (_: Exception) { false }
    }
    
    private fun getDayOfWeek(ddmmyyyy: String): Int {
        return try {
            val sdf = SimpleDateFormat("dd/MM/yyyy")
            val cal = Calendar.getInstance()
            cal.time = sdf.parse(ddmmyyyy)!!
            cal.get(Calendar.DAY_OF_WEEK)
        } catch (_: Exception) { -1 }
    }

    fun getRidesByDriverPaged(driverUserId: String, page: Int, size: Int): List<RideResponse> {
        val allRides = rideRepository.findByDriverUserId(driverUserId).filter { it.status == "ACTIVE" }
        val fromIndex = page * size

        if (fromIndex >= allRides.size) 
            return emptyList()

        val toIndex = minOf(fromIndex + size, allRides.size)

        return allRides.subList(fromIndex, toIndex).map { toResponse(it) }
    }

    //Passa o time para minutos para ser mais facil saber se a viagem esta dentro da janela de partida defenida pelo user
    private fun parseTimeToMinutes(time: String): Int {
        return try {
            val parts = time.split(":")
            parts[0].toInt() * 60 + parts[1].toInt()
        } catch (_: Exception) { 0 }
    }

    //como o mundo é redondo, a distância entre dois pontos é dada pela fórmula de Haversine, que leva em conta a curvatura da Terra
    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val R = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return R * c
    }


    private fun toResponse(ride: Ride, occurrenceDate: String = ""): RideResponse {
        val photos: List<String> = try {
            mapper.readValue(ride.vehiclePhotosJson)
        } catch (e: Exception) { emptyList() }
    
        val activeCount = if (ride.recurrence != "NONE" && occurrenceDate.isNotBlank()) {
            reservationRepository.countByRideIdAndStatusAndOccurrenceDate(
                ride.id ?: "", "ACTIVE", occurrenceDate
            ).toInt()
        } else {
            reservationRepository.countByRideIdAndStatus(ride.id ?: "", "ACTIVE").toInt()
        }
    
        return RideResponse(
            id = ride.id ?: "",
            driverUserId = ride.driverUserId,
            departureLat = ride.departureLat,
            departureLng = ride.departureLng,
            departureAddress = ride.departureAddress,
            arrivalLat = ride.arrivalLat,
            arrivalLng = ride.arrivalLng,
            arrivalAddress = ride.arrivalAddress,
            departureTime = ride.departureTime,
            estimatedArrivalTime = ride.estimatedArrivalTime,
            cost = ride.cost,
            capacity = ride.capacity,
            availableSeats = (ride.capacity - activeCount).coerceAtLeast(0),
            cancellationDeadlineHours = ride.cancellationDeadlineHours,
            recurrence = ride.recurrence,
            vehiclePlate = ride.vehiclePlate,
            vehiclePhotosBase64 = photos,
            departurePhotoBase64 = ride.departurePhotoBase64,
            arrivalPhotoBase64 = ride.arrivalPhotoBase64,
            notes = ride.notes,
            isFavoriteDeparture = ride.isFavoriteDeparture,
            status = ride.status,
            version = ride.version,
            occurrenceDate = occurrenceDate
        )
    }



    //fun getRideById(rideId: String): RideResponse? = rideRepository.findById(rideId).orElse(null)?.let { toResponse(it) }
    fun getRideById(rideId: String, occurrenceDate: String = ""): RideResponse? =
        rideRepository.findById(rideId).orElse(null)?.let { toResponse(it, occurrenceDate) }


    fun cancelRide(rideId: String, driverUserId: String) {
        val ride = rideRepository.findById(rideId).orElseThrow { RuntimeException("Viagem não encontrada") }
    
        if (ride.driverUserId != driverUserId)
            throw RuntimeException("Não autorizado")
    
        // Verifica se faltam mais de 24h para a partida
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm")
        //val departure = sdf.parse(ride.departureTime)?: throw RuntimeException("Data de partida inválida")
        val departure = nextOccurrence(ride.departureTime, ride.recurrence)

        val hoursUntilDeparture = (departure.time - Date().time) / 3_600_000L
        if (hoursUntilDeparture < ride.cancellationDeadlineHours)
            throw RuntimeException("Só é possível cancelar com mais antecedência")
    
        // Reembolsa todos os passageiros com reserva ativa
        val activeReservations = reservationRepository.findByRideIdAndStatus(rideId, "ACTIVE")

        val totalToRefund = activeReservations.sumOf { it.amountPaid }

        activeReservations.forEach { reservation ->
            val passenger = userRepository.findById(reservation.passengerId).orElse(null)
            if (passenger != null) {
                userRepository.save(passenger.copy(balance = passenger.balance + reservation.amountPaid))
            }
            reservationRepository.save(reservation.copy(status = "CANCELLED"))
        }

        val driver = userRepository.findById(driverUserId).orElse(null)
        if (driver != null) {
            userRepository.save(driver.copy(balance =  driver.balance - totalToRefund))
        }
    
        // Marca a viagem como cancelada
        rideRepository.save(ride.copy(status = "CANCELLED", version = ride.version + 1))
    }

    fun nextOccurrence(departureTime: String, recurrence: String): Date {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm")
        var next = sdf.parse(departureTime) ?: return Date()
        val now = Date()
        
        if (next.after(now)) return next  // primeira ocorrência ainda não passou
        
        val cal = Calendar.getInstance()
        cal.time = next
        while (!next.after(now)) {
            when (recurrence) {
                "DAILY"  -> cal.add(Calendar.DAY_OF_YEAR, 1)
                "WEEKLY" -> cal.add(Calendar.WEEK_OF_YEAR, 1)
                else     -> return next  // NONE, não há próxima
            }
            next = cal.time
        }
        return next
    }

    fun getRidePassengers(rideId: String): List<String> {
        val reservations = reservationRepository.findByRideIdAndStatus(rideId, "ACTIVE")
        val passengers = mutableListOf<String>()
        for (reservation in reservations) {
            passengers.add(reservation.passengerId)
        }
        return passengers
    }  

    fun syncRides(userId: String, clientVersions: Map<String, Int>): List<RideResponse> {
        val asDriver = rideRepository.findByDriverUserId(userId)
        val asPassengerReservations = reservationRepository.findByPassengerId(userId)
        
        val rideIdsAsPassenger = asPassengerReservations.map { it.rideId }
        val asPassenger = rideRepository.findAllById(rideIdsAsPassenger)

        val allInvolved = (asDriver + asPassenger).distinctBy { it.id }

        val updatedRides = allInvolved.filter { ride ->
            val rideId = ride.id ?: return@filter false
            val clientVersion = clientVersions[rideId]
            clientVersion == null || ride.version > clientVersion
        }

        return updatedRides.map { toResponse(it) }
    }

    // um user nao pode saber a localização exata de uma viagem se não for o condutor e se nao a tiver comprado, mas pode saber se a viagem tem partida ou chegada perto de uma localização de interesse (ex: casa, trabalho) - raio de 1 km é suficiente para isso, e ainda preserva a privacidade do condutor
    private fun toPublicResponse(ride: Ride, occurrenceDate: String = ""): RideResponse {
        val photos: List<String> = try {
            mapper.readValue(ride.vehiclePhotosJson)
        } catch (e: Exception) { emptyList() }
    
        val activeCount = if (ride.recurrence != "NONE" && occurrenceDate.isNotBlank()) {
            reservationRepository.countByRideIdAndStatusAndOccurrenceDate(
                ride.id ?: "", "ACTIVE", occurrenceDate
            ).toInt()
        } else {
            reservationRepository.countByRideIdAndStatus(ride.id ?: "", "ACTIVE").toInt()
        }
    
        return RideResponse(
            id = ride.id ?: "",
            driverUserId = ride.driverUserId,
            departureLat = Math.round(ride.departureLat * 100.0) / 100.0,
            departureLng = Math.round(ride.departureLng * 100.0) / 100.0,
            departureAddress = ride.departureAddress,
            arrivalLat = Math.round(ride.arrivalLat * 100.0) / 100.0,
            arrivalLng = Math.round(ride.arrivalLng * 100.0) / 100.0,
            arrivalAddress = ride.arrivalAddress,
            departureTime = ride.departureTime,
            estimatedArrivalTime = ride.estimatedArrivalTime,
            cost = ride.cost,
            capacity = ride.capacity,
            availableSeats = (ride.capacity - activeCount).coerceAtLeast(0),
            passengers = getRidePassengers(ride.id ?: ""),
            cancellationDeadlineHours = ride.cancellationDeadlineHours,
            recurrence = ride.recurrence,
            vehiclePlate = ride.vehiclePlate,
            vehiclePhotosBase64 = photos,
            departurePhotoBase64 = ride.departurePhotoBase64,
            arrivalPhotoBase64 = ride.arrivalPhotoBase64,
            notes = ride.notes,
            isFavoriteDeparture = ride.isFavoriteDeparture,
            status = ride.status,
            version = ride.version,
            occurrenceDate = occurrenceDate
        )
    }
}