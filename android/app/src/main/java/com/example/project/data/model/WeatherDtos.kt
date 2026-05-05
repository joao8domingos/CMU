package com.example.project.data.model

data class OpenMeteoResponse(
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val daily: OpenMeteoDailyData
)

data class OpenMeteoDailyData(
    val time: List<String>,
    val precipitation_probability_max: List<Int?>,
    val weathercode: List<Int?>,
    val temperature_2m_max: List<Double?>,
    val temperature_2m_min: List<Double?>
)

data class DayWeather(
    val date: String,
    val precipitationProbability: Int,
    val weatherCode: Int,
    val tempMax: Double,
    val tempMin: Double
)