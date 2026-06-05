package com.example.backend.controller

import com.example.backend.dto.CreateRideRequest
import com.example.backend.dto.FavoriteLocationResponse
import com.example.backend.dto.RideResponse
import com.example.backend.service.RideService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/rides")
@CrossOrigin(origins = ["*"])
class RideController(private val rideService: RideService) {

    @PostMapping
    fun createRide(@RequestBody request: CreateRideRequest): ResponseEntity<RideResponse> {
        return try {
            ResponseEntity.ok(rideService.createRide(request))
        } catch (e: Exception) {
            ResponseEntity.badRequest().build()
        }
    }

    @GetMapping("/driver/{driverUserId}")
    fun getRidesByDriver(
        @PathVariable driverUserId: String
    ): ResponseEntity<List<RideResponse>> =
        ResponseEntity.ok(rideService.getRidesByDriver(driverUserId))

    @GetMapping("/driver/{driverUserId}/favorites")
    fun getFavoriteLocations(
        @PathVariable driverUserId: String
    ): ResponseEntity<List<FavoriteLocationResponse>> =
        ResponseEntity.ok(rideService.getFavoriteLocations(driverUserId))

    @GetMapping("/search")
    fun searchRides(
        @RequestParam departureLat: Double,
        @RequestParam departureLng: Double,
        @RequestParam(defaultValue = "5") departureRadiusKm: Double,
        @RequestParam(required = false) arrivalLat: Double?,
        @RequestParam(required = false) arrivalLng: Double?,
        @RequestParam(defaultValue = "5") arrivalRadiusKm: Double,
        @RequestParam(required = false) date: String?,
        @RequestParam(required = false) timeFrom: String?,
        @RequestParam(required = false) timeTo: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int
    ): ResponseEntity<List<RideResponse>> =
        ResponseEntity.ok(
            rideService.searchRides(
                departureLat, departureLng, departureRadiusKm,
                arrivalLat, arrivalLng, arrivalRadiusKm,
                date, timeFrom, timeTo, page, size
            )
        )

    @DeleteMapping("/{rideId}")
    fun cancelRide(@PathVariable rideId: String, @RequestParam driverUserId: String
    ): ResponseEntity<*> = try {
        rideService.cancelRide(rideId, driverUserId)
        ResponseEntity.ok().build<Any>()
    } catch (e: Exception) {
        ResponseEntity.badRequest().body(mapOf("error" to (e.message ?: "Erro desconhecido")))
    }
    
    @GetMapping("/{rideId}")
    fun getRideById(
        @PathVariable rideId: String,
        @RequestParam(required = false, defaultValue = "") occurrenceDate: String
    ): ResponseEntity<RideResponse> {
        val ride = rideService.getRideById(rideId, occurrenceDate)
        return if (ride != null) ResponseEntity.ok(ride) else ResponseEntity.notFound().build()
    }

    @GetMapping("/driver/pages/{driverUserId}")
    fun getRidesByDriverPaged(
        @PathVariable driverUserId: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "10") size: Int
    ): ResponseEntity<List<RideResponse>> =
        ResponseEntity.ok(rideService.getRidesByDriverPaged(driverUserId, page, size))

    @PostMapping("/sync/{userId}")
    fun syncRides(
        @PathVariable userId: String,
        @RequestBody request: com.example.backend.dto.SyncRidesRequest
    ): ResponseEntity<List<RideResponse>> {
        return try {
            ResponseEntity.ok(rideService.syncRides(userId, request.clientVersions))
        } catch (e: Exception) {
            ResponseEntity.badRequest().build()
        }
    }
}