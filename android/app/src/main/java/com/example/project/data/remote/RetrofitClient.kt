package com.example.project.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private val retrofit = Retrofit.Builder()
        .baseUrl("http://194.210.156.61:8080/")  // 10.0.2.2 = localhost no emulador
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val weatherRetrofit = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/") // era https://api.ipma.pt/
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val authApi: AuthApi = retrofit.create(AuthApi::class.java)
    val userApi: UserApi = retrofit.create(UserApi::class.java)
    val settingsApi: SettingsApi = retrofit.create(SettingsApi::class.java)

    val rideApi: RideApi = retrofit.create(RideApi::class.java)
    val reservationApi: ReservationApi = retrofit.create(ReservationApi::class.java)
    val weatherApi: WeatherApi = weatherRetrofit.create(WeatherApi::class.java)
    val rideRequestApi: RideRequestApi = retrofit.create(RideRequestApi::class.java)

    val reportApi: ReportApi by lazy { retrofit.create(ReportApi::class.java) }
}