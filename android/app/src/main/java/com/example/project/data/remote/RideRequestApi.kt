package com.example.project.data.remote

import com.example.project.data.model.CreateRideRequestRequest
import com.example.project.data.model.RideRequestResponse
import retrofit2.http.*

interface RideRequestApi {

    @POST("/ride-requests")
    suspend fun createRequest(@Body req: CreateRideRequestRequest): RideRequestResponse

    @GET("/ride-requests/passenger/{passengerId}")
    suspend fun getByPassenger(@Path("passengerId") passengerId: String): List<RideRequestResponse>

    @DELETE("/ride-requests/{requestId}")
    suspend fun cancel(
        @Path("requestId") requestId: String,
        @Query("passengerId") passengerId: String
    ): RideRequestResponse

    @GET("/ride-requests/matches/{passengerId}")
    suspend fun getMatches(@Path("passengerId") passengerId: String): List<String>

    @GET("/ride-requests/active")
    suspend fun getAllActive(): List<RideRequestResponse>

    @GET("/ride-requests/passenger/pages/{passengerId}")
    suspend fun getByPassengerPaged(
        @Path("passengerId") passengerId: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10
    ): List<RideRequestResponse>
}