package com.example.project.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.model.CreateRideRequest
import com.example.project.data.model.FavoriteLocationResponse
import com.example.project.data.model.UserSession
import com.example.project.data.remote.RetrofitClient
import com.example.project.data.entity.RideEntity
import com.example.project.data.local.AppDatabase
import com.example.project.workers.SyncWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.InputStream
import java.util.UUID
import com.google.gson.Gson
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
    val arrivalDate: String = "",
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

class CreateRideViewModel(application: Application) : AndroidViewModel(application) {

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

    fun setArrivalDate(date: String) {
        _state.value = _state.value.copy(arrivalDate = date)
    }

    fun setEstimatedArrivalTime(time: String) {
        _state.value = _state.value.copy(estimatedArrivalTime = time)
    }

    private fun isArrivalAfterDeparture(depDate: String, depTime: String, arrDate: String, arrTime: String): Boolean {
        return try {
            val sdf = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
            val departure = sdf.parse("$depDate $depTime") ?: return false
            val arrival   = sdf.parse("$arrDate $arrTime") ?: return false
            arrival.after(departure)
        } catch (_: Exception) { false }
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
            _state.value = _state.value.copy(errorMessage = "Sessão expirada"); return
        }
        if (s.departureAddress.isBlank()) {
            _state.value = _state.value.copy(errorMessage = "Define o ponto de partida"); return
        }
        if (s.arrivalAddress.isBlank()) {
            _state.value = _state.value.copy(errorMessage = "Define o ponto de chegada"); return
        }
        if (s.departureDate.isBlank() || s.departureTime.isBlank()) {
            _state.value = _state.value.copy(errorMessage = "Define a data e hora de partida"); return
        }
        if (s.arrivalDate.isBlank() || s.estimatedArrivalTime.isBlank()) {
            _state.value = _state.value.copy(errorMessage = "Define a data e hora de chegada"); return
        }
        if (!isArrivalAfterDeparture(s.departureDate, s.departureTime, s.arrivalDate, s.estimatedArrivalTime)) {
            _state.value = _state.value.copy(errorMessage = "A chegada tem de ser depois da partida"); return
        }
        if (s.vehiclePlate.isBlank()) {
            _state.value = _state.value.copy(errorMessage = "Introduz a matrícula do veículo"); return
        }
        val costDouble = s.cost.replace(",", ".").toDoubleOrNull() ?: run {
            _state.value = _state.value.copy(errorMessage = "Custo inválido"); return
        }
        val capacityInt = s.capacity.toIntOrNull()?.takeIf { it > 0 } ?: run {
            _state.value = _state.value.copy(errorMessage = "Capacidade inválida (mínimo 1)"); return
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
                        estimatedArrivalTime = "${s.arrivalDate} ${s.estimatedArrivalTime}",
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
                // Modo Offline: Falhou a chamada à API, guardar localmente com isPendingSync = true
                try {
                    val rideEntity = RideEntity(
                        id = UUID.randomUUID().toString(),
                        driverUserId = userId,
                        departureLat = s.departureLat,
                        departureLng = s.departureLng,
                        departureAddress = s.departureAddress,
                        arrivalLat = s.arrivalLat,
                        arrivalLng = s.arrivalLng,
                        arrivalAddress = s.arrivalAddress,
                        departureTime = "${s.departureDate} ${s.departureTime}",
                        estimatedArrivalTime = "${s.arrivalDate} ${s.estimatedArrivalTime}",
                        cost = costDouble,
                        capacity = capacityInt,
                        cancellationDeadlineHours = s.cancellationDeadlineHours.toInt(),
                        recurrence = s.recurrence.value,
                        vehiclePlate = s.vehiclePlate,
                        vehiclePhotosJson = Gson().toJson(s.vehiclePhotosBase64),
                        departurePhotoBase64 = s.departurePhotoBase64,
                        arrivalPhotoBase64 = s.arrivalPhotoBase64,
                        notes = s.notes.ifBlank { null },
                        isFavoriteDeparture = s.isFavoriteDeparture,
                        isPendingSync = true,
                        clientCreatedAt = System.currentTimeMillis()
                    )
                    AppDatabase.getDatabase(getApplication()).rideDao().insertRide(rideEntity)
                    SyncWorker.enqueueWork(getApplication())
                    _state.value = _state.value.copy(isLoading = false, isSuccess = true) // Sucesso na criação offline
                } catch (dbError: Exception) {
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = "Erro ao guardar viagem offline."
                    )
                }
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