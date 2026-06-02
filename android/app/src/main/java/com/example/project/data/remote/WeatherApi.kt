package com.example.project.data.remote

import com.example.project.data.model.OpenMeteoResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface
WeatherApi {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("daily") daily: String = "precipitation_probability_max,weathercode,temperature_2m_max,temperature_2m_min",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 16
    ): OpenMeteoResponse
}