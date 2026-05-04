package com.example.project.data.remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private val retrofit = Retrofit.Builder()
        .baseUrl("http://192.168.1.136:8080/")  // 10.0.2.2 = localhost no emulador
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val authApi: AuthApi = retrofit.create(AuthApi::class.java)
    val userApi: UserApi = retrofit.create(UserApi::class.java)
    val settingsApi: SettingsApi = retrofit.create(SettingsApi::class.java)

    val rideApi: RideApi = retrofit.create(RideApi::class.java)
}