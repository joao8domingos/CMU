package com.example.backend.controller

import com.example.backend.dto.AddVehicleRequest
import com.example.backend.dto.PhotoRequest
import com.example.backend.service.VehicleService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/users/{userId}/vehicles")
@CrossOrigin(origins = ["*"])
class VehicleController(private val vehicleService: VehicleService) {

    @PostMapping
    fun addVehicle(@PathVariable userId: String, @RequestBody request: AddVehicleRequest): ResponseEntity<*> {
        val vehicle = vehicleService.addVehicle(userId, request)

        return ResponseEntity.ok(vehicle)
    }

    @DeleteMapping("/{vehicleId}")
    fun removeVehicle(@PathVariable userId: String, @PathVariable vehicleId: String): ResponseEntity<*> {
        vehicleService.removeVehicle(userId, vehicleId)

        return ResponseEntity.ok().build<Any>()
    }

    @PutMapping("/{vehicleId}/photo")
    fun updateVehiclePhoto(@PathVariable vehicleId: String, @RequestBody request: PhotoRequest): ResponseEntity<*> {
        
        return if (vehicleService.updateVehiclePhoto(vehicleId, request.photoBase64))
            ResponseEntity.ok().build<Any>()
        else
            ResponseEntity.notFound().build<Any>()
    }
}