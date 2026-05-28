package com.example.project.data.remote

import com.example.project.data.model.*
import retrofit2.http.*

interface UserApi {
    @GET("/users/{id}")
    suspend fun getProfile(
        @Path("id") id: String,
        @Query("requesterId") requesterId: String? = null
    ): UserProfileResponse

    @PUT("/users/{id}")
    suspend fun updateProfile(@Path("id") id: String, @Body request: UpdateUserRequest)

    @PUT("/users/{id}/photo")
    suspend fun updatePhoto(@Path("id") id: String, @Body request: PhotoRequest)

    @POST("/users/{userId}/vehicles")
    suspend fun addVehicle(
        @Path("userId") userId: String,
        @Body request: AddVehicleRequest
    ): VehicleDto

    @DELETE("/users/{userId}/vehicles/{vehicleId}")
    suspend fun removeVehicle(@Path("userId") userId: String, @Path("vehicleId") vehicleId: String)

    @POST("/users/{targetId}/ratings")
    suspend fun submitRating(@Path("targetId") targetId: String, @Body request: RatingRequest)

    @GET("/users/search")
    suspend fun searchUsers(@Query("query") query: String, @Query("page") page: Int = 0, @Query("size") size: Int = 10): List<UserSearchResult>

    @PUT("/users/{id}/balance")
    suspend fun addBalance(@Path("id") id: String, @Body request: AddBalanceRequest): BalanceResponse

    @GET("/users/{id}/balance")
    suspend fun getBalance(@Path("id") id: String): BalanceResponse

    // UserApi.kt
    @GET("/users/{targetId}/can-rate")
    suspend fun canRate(@Path("targetId") targetId: String, @Query("authorUserId") authorUserId: String): CanRateResponse
}