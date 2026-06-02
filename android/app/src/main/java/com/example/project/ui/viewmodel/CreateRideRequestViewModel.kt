package com.example.project.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.model.CreateRideRequestRequest
import com.example.project.data.model.FavoriteLocationResponse
import com.example.project.data.model.UserSession
import com.example.project.data.remote.RetrofitClient
import com.example.project.data.entity.RideRequestEntity
import com.example.project.data.local.AppDatabase
import com.example.project.workers.SyncWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

enum class RequestWeatherCondition(val label: String, val value: String) {
    NONE("Sem condição meteorológica", "NONE"),
    ONLY_IF_RAIN("Só se chover", "ONLY_IF_RAIN"),
    ONLY_IF_NO_RAIN("Só se não chover", "ONLY_IF_NO_RAIN")
}

data class CreateRideRequestState(
    val departureAddress: String = "",
    val departureLat: Double = 0.0,
    val departureLng: Double = 0.0,
    val departureRadiusKm: Int = 5,

    val arrivalAddress: String = "",
    val arrivalLat: Double = 0.0,
    val arrivalLng: Double = 0.0,
    val arrivalRadiusKm: Int = 5,

    val departureDate: String = "",
    val departureTime: String = "",
    val toleranceBeforeMin: Int = 0,
    val toleranceAfterMin: Int = 0,
    val recurrence: Recurrence = Recurrence.NONE,

    val maxCost: String = "",
    val weatherCondition: RequestWeatherCondition = RequestWeatherCondition.NONE,

    val notes: String = "",
    val favoriteLocations: List<FavoriteLocationResponse> = emptyList(),

    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false
)

class CreateRideRequestViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(CreateRideRequestState())
    val state: StateFlow<CreateRideRequestState> = _state.asStateFlow()

    init { loadFavorites() }

    private fun loadFavorites() {
        val userId = UserSession.userId ?: return
        viewModelScope.launch {
            try {
                val favs = RetrofitClient.rideApi.getFavoriteLocations(userId)
                _state.value = _state.value.copy(favoriteLocations = favs)
            } catch (_: Exception) {}
        }
    }

    fun setDepartureLocation(address: String, lat: Double, lng: Double) {
        _state.value = _state.value.copy(departureAddress = address, departureLat = lat, departureLng = lng)
    }

    fun setArrivalLocation(address: String, lat: Double, lng: Double) {
        _state.value = _state.value.copy(arrivalAddress = address, arrivalLat = lat, arrivalLng = lng)
    }

    fun setDepartureRadius(km: Int) { _state.value = _state.value.copy(departureRadiusKm = km) }
    fun setArrivalRadius(km: Int)   { _state.value = _state.value.copy(arrivalRadiusKm = km) }
    fun setDepartureDate(date: String) { _state.value = _state.value.copy(departureDate = date) }
    fun setDepartureTime(time: String) { _state.value = _state.value.copy(departureTime = time) }
    fun setToleranceBefore(min: Int) { _state.value = _state.value.copy(toleranceBeforeMin = min) }
    fun setToleranceAfter(min: Int)  { _state.value = _state.value.copy(toleranceAfterMin = min) }
    fun setRecurrence(r: Recurrence) { _state.value = _state.value.copy(recurrence = r) }
    fun setMaxCost(v: String)        { _state.value = _state.value.copy(maxCost = v) }
    fun setWeatherCondition(c: RequestWeatherCondition) {
        _state.value = _state.value.copy(weatherCondition = c)
    }
    fun setNotes(n: String) { _state.value = _state.value.copy(notes = n) }

    fun createRequest() {
        val s = _state.value
        val userId = UserSession.userId ?: run {
            _state.value = s.copy(errorMessage = "Sessão expirada"); return
        }
        if (s.departureAddress.isBlank()) {
            _state.value = s.copy(errorMessage = "Define o ponto de partida"); return
        }
        if (s.arrivalAddress.isBlank()) {
            _state.value = s.copy(errorMessage = "Define o ponto de chegada"); return
        }
        if (s.departureDate.isBlank() || s.departureTime.isBlank()) {
            _state.value = s.copy(errorMessage = "Define a data e hora de partida"); return
        }
        val maxCostDouble = if (s.maxCost.isBlank()) null
        else s.maxCost.replace(",", ".").toDoubleOrNull()?.also {
            if (it < 0) { _state.value = s.copy(errorMessage = "Custo inválido"); return }
        }

        viewModelScope.launch {
            _state.value = s.copy(isLoading = true, errorMessage = null)
            try {
                RetrofitClient.rideRequestApi.createRequest(
                    CreateRideRequestRequest(
                        passengerId = userId,
                        departureLat = s.departureLat,
                        departureLng = s.departureLng,
                        departureAddress = s.departureAddress,
                        departureRadiusKm = s.departureRadiusKm,
                        arrivalLat = s.arrivalLat,
                        arrivalLng = s.arrivalLng,
                        arrivalAddress = s.arrivalAddress,
                        arrivalRadiusKm = s.arrivalRadiusKm,
                        departureDate = s.departureDate,
                        departureTime = s.departureTime,
                        toleranceBeforeMin = s.toleranceBeforeMin,
                        toleranceAfterMin = s.toleranceAfterMin,
                        recurrence = s.recurrence.value,
                        maxCost = maxCostDouble,
                        weatherCondition = s.weatherCondition.value,
                        notes = s.notes.ifBlank { null }
                    )
                )
                _state.value = _state.value.copy(isLoading = false, isSuccess = true)
            } catch (e: Exception) {
                try {
                    val entity = RideRequestEntity(
                        id = UUID.randomUUID().toString(),
                        passengerId = userId,
                        departureLat = s.departureLat,
                        departureLng = s.departureLng,
                        departureAddress = s.departureAddress,
                        departureRadiusKm = s.departureRadiusKm,
                        arrivalLat = s.arrivalLat,
                        arrivalLng = s.arrivalLng,
                        arrivalAddress = s.arrivalAddress,
                        arrivalRadiusKm = s.arrivalRadiusKm,
                        departureDate = s.departureDate,
                        departureTime = s.departureTime,
                        toleranceBeforeMin = s.toleranceBeforeMin,
                        toleranceAfterMin = s.toleranceAfterMin,
                        recurrence = s.recurrence.value,
                        maxCost = maxCostDouble,
                        weatherCondition = s.weatherCondition.value,
                        notes = s.notes.ifBlank { null },
                        status = "ACTIVE",
                        isPendingSync = true,
                        clientCreatedAt = System.currentTimeMillis()
                    )
                    AppDatabase.getDatabase(getApplication()).rideRequestDao().insertRideRequest(entity)
                    SyncWorker.enqueueWork(getApplication())
                    _state.value = _state.value.copy(isLoading = false, isSuccess = true) // Sucesso offline
                } catch (dbError: Exception) {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = "Erro ao guardar pedido offline."
                    )
                }
            }
        }
    }

    fun resetSuccess() { _state.value = _state.value.copy(isSuccess = false) }
}