package com.example.project.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.model.CreateRideRequest
import com.example.project.data.model.FavoriteLocationResponse
import com.example.project.data.model.UserSession
import com.example.project.data.remote.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.InputStream

enum class Recurrence(val label: String, val value: String) {
    NONE("Sem recorrência", "NONE"),
    DAILY("Diária", "DAILY"),
    WEEKLY("Semanal", "WEEKLY")
}

data class CreateRideState(
    val departureAddress: String = "",
    val departureLat: Double = 0.0,
    val departureLng: Double = 0.0,
    val departurePhotoBase64: String? = null,
    val isFavoriteDeparture: Boolean = false,
    val arrivalAddress: String = "",
    val arrivalLat: Double = 0.0,
    val arrivalLng: Double = 0.0,
    val arrivalPhotoBase64: String? = null,
    val departureDate: String = "",
    val departureTime: String = "",
    val estimatedArrivalTime: String = "",
    val recurrence: Recurrence = Recurrence.NONE,
    val vehiclePlate: String = "",
    val vehiclePhotosBase64: List<String> = emptyList(),
    val cost: String = "",
    val capacity: String = "",
    val cancellationDeadlineHours: Float = 24f,
    val notes: String = "",
    val favoriteLocations: List<FavoriteLocationResponse> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSuccess: Boolean = false
)

class CreateRideViewModel : ViewModel() {

    private val _state = MutableStateFlow(CreateRideState())
    val state: StateFlow<CreateRideState> = _state.asStateFlow()

    init {
        loadFavoriteLocations()
    }

    private fun loadFavoriteLocations() {
        val userId = UserSession.userId ?: return
        viewModelScope.launch {
            try {
                val favorites = RetrofitClient.rideApi.getFavoriteLocations(userId)
                _state.value = _state.value.copy(favoriteLocations = favorites)
            } catch (e: Exception) {

            }
        }
    }

    fun setDepartureLocation(address: String, lat: Double, lng: Double) {
        _state.value = _state.value.copy(
            departureAddress = address,
            departureLat = lat,
            departureLng = lng
        )
    }

    fun setArrivalLocation(address: String, lat: Double, lng: Double) {
        _state.value = _state.value.copy(
            arrivalAddress = address,
            arrivalLat = lat,
            arrivalLng = lng
        )
    }

    fun setFavoriteDeparture(favorite: Boolean) {
        _state.value = _state.value.copy(isFavoriteDeparture = favorite)
    }

    fun setDeparturePhoto(context: Context, uri: Uri) {
        viewModelScope.launch {
            val base64 = uriToBase64(context, uri)
            _state.value = _state.value.copy(departurePhotoBase64 = base64)
        }
    }

    fun removeDeparturePhoto() {
        _state.value = _state.value.copy(departurePhotoBase64 = null)
    }

    fun setArrivalPhoto(context: Context, uri: Uri) {
        viewModelScope.launch {
            val base64 = uriToBase64(context, uri)
            _state.value = _state.value.copy(arrivalPhotoBase64 = base64)
        }
    }

    fun removeArrivalPhoto() {
        _state.value = _state.value.copy(arrivalPhotoBase64 = null)
    }

    fun setDepartureDate(date: String) {
        _state.value = _state.value.copy(departureDate = date)
    }

    fun setDepartureTime(time: String) {
        _state.value = _state.value.copy(departureTime = time)
    }

    fun setEstimatedArrivalTime(time: String) {
        _state.value = _state.value.copy(estimatedArrivalTime = time)
    }

    fun setRecurrence(r: Recurrence) {
        _state.value = _state.value.copy(recurrence = r)
    }

    fun setVehiclePlate(plate: String) {
        _state.value = _state.value.copy(vehiclePlate = plate)
    }

    fun setCost(cost: String) {
        _state.value = _state.value.copy(cost = cost)
    }

    fun setCapacity(capacity: String) {
        _state.value = _state.value.copy(capacity = capacity)
    }

    fun setCancellationDeadline(hours: Float) {
        _state.value = _state.value.copy(cancellationDeadlineHours = hours)
    }

    fun setNotes(notes: String) {
        _state.value = _state.value.copy(notes = notes)
    }

    fun addVehiclePhoto(context: Context, uri: Uri) {
        viewModelScope.launch {
            val base64 = uriToBase64(context, uri) ?: return@launch
            val photos = _state.value.vehiclePhotosBase64.toMutableList()
            photos.add(base64)
            _state.value = _state.value.copy(vehiclePhotosBase64 = photos)
        }
    }

    fun removeVehiclePhoto(index: Int) {
        val photos = _state.value.vehiclePhotosBase64.toMutableList()
        if (index in photos.indices) {
            photos.removeAt(index)
            _state.value = _state.value.copy(vehiclePhotosBase64 = photos)
        }
    }

    fun createRide() {
        val s = _state.value
        val userId = UserSession.userId ?: run {
            _state.value = _state.value.copy(errorMessage = "Sessão expirada")
            return
        }
        if (s.departureAddress.isBlank() || s.departureLat == 0.0) {
            _state.value = _state.value.copy(errorMessage = "Define o ponto de partida no mapa")
            return
        }
        if (s.arrivalAddress.isBlank() || s.arrivalLat == 0.0) {
            _state.value = _state.value.copy(errorMessage = "Define o ponto de chegada no mapa")
            return
        }
        if (s.departureDate.isBlank() || s.departureTime.isBlank() || s.estimatedArrivalTime.isBlank()) {
            _state.value = _state.value.copy(errorMessage = "Define a data e hora da viagem")
            return
        }
        if (s.vehiclePlate.isBlank()) {
            _state.value = _state.value.copy(errorMessage = "Introduz a matrícula do veículo")
            return
        }
        val costDouble = s.cost.replace(",", ".").toDoubleOrNull() ?: run {
            _state.value = _state.value.copy(errorMessage = "Custo inválido")
            return
        }
        val capacityInt = s.capacity.toIntOrNull()?.takeIf { it > 0 } ?: run {
            _state.value = _state.value.copy(errorMessage = "Capacidade inválida (mínimo 1)")
            return
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)
            try {
                RetrofitClient.rideApi.createRide(
                    CreateRideRequest(
                        driverUserId = userId,
                        departureLat = s.departureLat,
                        departureLng = s.departureLng,
                        departureAddress = s.departureAddress,
                        arrivalLat = s.arrivalLat,
                        arrivalLng = s.arrivalLng,
                        arrivalAddress = s.arrivalAddress,
                        departureTime = "${s.departureDate} ${s.departureTime}",
                        estimatedArrivalTime = "${s.departureDate} ${s.estimatedArrivalTime}",
                        cost = costDouble,
                        capacity = capacityInt,
                        cancellationDeadlineHours = s.cancellationDeadlineHours.toInt(),
                        recurrence = s.recurrence.value,
                        vehiclePlate = s.vehiclePlate,
                        vehiclePhotosBase64 = s.vehiclePhotosBase64,
                        departurePhotoBase64 = s.departurePhotoBase64,
                        arrivalPhotoBase64 = s.arrivalPhotoBase64,
                        notes = s.notes.ifBlank { null },
                        isFavoriteDeparture = s.isFavoriteDeparture
                    )
                )
                _state.value = _state.value.copy(isLoading = false, isSuccess = true)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = "Erro ao criar viagem. Verifica a ligação."
                )
            }
        }
    }

    fun resetError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun resetSuccess() {
        _state.value = _state.value.copy(isSuccess = false)
    }

    private fun uriToBase64(context: Context, uri: Uri): String? {
        return try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            val bytes = inputStream?.readBytes() ?: return null
            Base64.encodeToString(bytes, Base64.DEFAULT)
        } catch (e: Exception) {
            null
        }
    }
}