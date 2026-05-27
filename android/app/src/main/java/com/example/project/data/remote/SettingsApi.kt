package com.example.project.data.remote

import com.example.project.data.model.UserSettingsRequest
import com.example.project.data.model.UserSettingsResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path

import com.example.project.data.local.dao.SettingsDao

interface SettingsApi {
    @GET("/users/{id}/settings")
    suspend fun getSettings(@Path("id") userId: String): UserSettingsResponse

    @PUT("/users/{id}/settings")
    suspend fun updateSettings(
        @Path("id") userId: String,
        @Body request: UserSettingsRequest
    ): UserSettingsResponse
}