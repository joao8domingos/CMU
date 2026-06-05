package com.example.project.data.remote

import com.example.project.data.model.CreateReservationRequest
import com.example.project.data.model.ReservationResponse
import retrofit2.http.*
import com.example.project.data.model.*

interface ReservationApi {
    @POST("/rides/{rideId}/reservations")
    suspend fun createReservation(
        @Path("rideId") rideId: String,
        @Body request: CreateReservationRequest
    ): ReservationResponse

    @DELETE("/rides/{rideId}/reservations/{reservationId}")
    suspend fun cancelReservation(
        @Path("rideId") rideId: String,
        @Path("reservationId") reservationId: String,
        @Query("passengerId") passengerId: String,
        @Query("weatherCancellation") weatherCancellation: Boolean = false
    ): ReservationResponse

    @GET("/rides/{rideId}/reservations/user/{passengerId}")
    suspend fun getUserReservation(
        @Path("rideId") rideId: String,
        @Path("passengerId") passengerId: String,
        @Query("occurrenceDate") occurrenceDate: String = ""
    ): ReservationResponse

    @GET("/rides/passenger/{passengerId}")
    suspend fun getReservationsByPassenger(
        @Path("passengerId") passengerId: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10
    ): List<ReservationResponse>


    @GET("/rides/passenger/pages/{passengerId}")
    suspend fun getReservationsByPassengerPaged(
        @Path("passengerId") passengerId: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10
    ): List<ReservationResponse>


    @GET("/rides/reservations/passenger/{passengerId}")
    suspend fun getPassengerReservations(
        @Path("passengerId") passengerId: String
    ): List<ReservationResponse>

    @GET("/rides/{rideId}/passengers")
    suspend fun getActivePassengers(
        @Path("rideId") rideId: String,
        @Query("driverUserId") driverUserId: String
    ): List<PassengerAttendanceDto>

    @POST("/rides/{rideId}/reservations/{reservationId}/confirm")
    suspend fun confirmAttendance(
        @Path("rideId") rideId: String,
        @Path("reservationId") reservationId: String,
        @Body request: ConfirmAttendanceRequest
    ): ConfirmAttendanceResponse

    @GET("/rides/{rideId}/occurrences")
    suspend fun getOccurrences(
        @Path("rideId") rideId: String,
        @Query("driverUserId") driverUserId: String
    ): Map<String, List<PassengerAttendanceDto>>
}