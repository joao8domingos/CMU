package com.example.project.data.remote

import com.example.project.data.model.CreateRideRequest
import com.example.project.data.model.FavoriteLocationResponse
import com.example.project.data.model.RideResponse
import retrofit2.http.*

interface RideApi {
    @POST("/rides")
    suspend fun createRide(@Body request: CreateRideRequest): RideResponse

    @GET("/rides/driver/{driverUserId}")
    suspend fun getRidesByDriver(
        @Path("driverUserId") driverUserId: String
    ): List<RideResponse>

    @GET("/rides/driver/{driverUserId}/favorites")
    suspend fun getFavoriteLocations(
        @Path("driverUserId") driverUserId: String
    ): List<FavoriteLocationResponse>
}