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

    @GET("/rides/search")
    suspend fun searchRides(
        @Query("departureLat") departureLat: Double,
        @Query("departureLng") departureLng: Double,
        @Query("departureRadiusKm") departureRadiusKm: Double,
        @Query("arrivalLat") arrivalLat: Double?,
        @Query("arrivalLng") arrivalLng: Double?,
        @Query("arrivalRadiusKm") arrivalRadiusKm: Double,
        @Query("date") date: String?,
        @Query("timeFrom") timeFrom: String?,
        @Query("timeTo") timeTo: String?,
        @Query("page") page: Int,
        @Query("size") size: Int
    ): List<RideResponse>

    @GET("/rides/{rideId}")
    suspend fun getRideById(
        @Path("rideId") rideId: String,
        @Query("occurrenceDate") occurrenceDate: String = ""
    ): RideResponse

    @GET("/rides/driver/pages/{driverUserId}")
    suspend fun getRidesByDriverPaged(
        @Path("driverUserId") driverUserId: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10
    ): List<RideResponse>

    @DELETE("/rides/{rideId}")
    suspend fun cancelRide(@Path("rideId") rideId: String, @Query("driverUserId") driverUserId: String)

    @POST("/rides/sync/{userId}")
    suspend fun syncRides(
        @Path("userId") userId: String,
        @Body request: com.example.project.data.model.SyncRidesRequest
    ): List<RideResponse>
}