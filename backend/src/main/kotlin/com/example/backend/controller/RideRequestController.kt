package com.example.backend.controller

import com.example.backend.dto.CreateRideRequestRequest
import com.example.backend.dto.RideRequestResponse
import com.example.backend.service.RideRequestService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/ride-requests")
@CrossOrigin(origins = ["*"])
class RideRequestController(private val rideRequestService: RideRequestService) {

    @PostMapping
    fun create(@RequestBody req: CreateRideRequestRequest): ResponseEntity<RideRequestResponse> =
        try { ResponseEntity.ok(rideRequestService.createRequest(req)) }
        catch (e: Exception) { ResponseEntity.badRequest().build() }

    @GetMapping("/passenger/{passengerId}")
    fun getByPassenger(@PathVariable passengerId: String): ResponseEntity<List<RideRequestResponse>> =
        ResponseEntity.ok(rideRequestService.getRequestsByPassenger(passengerId))

    @DeleteMapping("/{requestId}")
    fun cancel(
        @PathVariable requestId: String,
        @RequestParam passengerId: String
    ): ResponseEntity<RideRequestResponse> =
        try { ResponseEntity.ok(rideRequestService.cancelRequest(requestId, passengerId)) }
        catch (e: Exception) { ResponseEntity.badRequest().build() }

    @GetMapping("/matches/{passengerId}")
    fun getMatches(@PathVariable passengerId: String): ResponseEntity<List<String>> =
        ResponseEntity.ok(rideRequestService.findMatchingRides(passengerId))
    
    @GetMapping("/active")
    fun getAllActive(): ResponseEntity<List<RideRequestResponse>> =
        ResponseEntity.ok(rideRequestService.getAllActive())

    @GetMapping("/passenger/pages/{passengerId}")
    fun getRequestsByPassengerPaged(@PathVariable passengerId: String, @RequestParam(defaultValue = "0") page: Int, @RequestParam(defaultValue = "10") size: Int
    ): ResponseEntity<List<RideRequestResponse>> = ResponseEntity.ok(rideRequestService.getRequestsByPassengerPaged(passengerId, page, size))
    
}