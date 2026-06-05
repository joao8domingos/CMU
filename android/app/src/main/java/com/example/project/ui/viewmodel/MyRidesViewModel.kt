package com.example.project.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.entity.ReservationEntity
import com.example.project.data.entity.RideRequestEntity
import com.example.project.data.local.AppDatabase
import com.example.project.data.model.ReservationResponse
import com.example.project.data.model.RideResponse
import com.example.project.data.remote.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.project.data.remote.ReservationApi
import com.example.project.data.model.RideRequestResponse

class MyRidesViewModel(application: Application) : AndroidViewModel(application) {

    // Funções de mapeamento para Cache
    private fun ReservationEntity.toResponse() = ReservationResponse(
        id = id, rideId = rideId, passengerId = passengerId, weatherCondition = weatherCondition,
        status = status, amountPaid = amountPaid, createdAt = createdAt,
        confirmationPin = confirmationPin, attended = attended
    )

    private fun ReservationResponse.toEntity() = ReservationEntity(
        id = id, rideId = rideId, passengerId = passengerId, weatherCondition = weatherCondition,
        status = status, amountPaid = amountPaid, createdAt = createdAt,
        confirmationPin = confirmationPin, attended = attended
    )

    private fun RideRequestEntity.toResponse() = RideRequestResponse(
        id = id, passengerId = passengerId, departureLat = departureLat, departureLng = departureLng,
        departureAddress = departureAddress, departureRadiusKm = departureRadiusKm,
        arrivalLat = arrivalLat, arrivalLng = arrivalLng, arrivalAddress = arrivalAddress,
        arrivalRadiusKm = arrivalRadiusKm, departureDate = departureDate, departureTime = departureTime,
        toleranceBeforeMin = toleranceBeforeMin, toleranceAfterMin = toleranceAfterMin,
        recurrence = recurrence, maxCost = maxCost, weatherCondition = weatherCondition,
        notes = notes, status = status, createdAt = clientCreatedAt.toString()
    )

    private fun RideRequestResponse.toEntity() = RideRequestEntity(
        id = id, passengerId = passengerId, departureLat = departureLat, departureLng = departureLng,
        departureAddress = departureAddress, departureRadiusKm = departureRadiusKm,
        arrivalLat = arrivalLat, arrivalLng = arrivalLng, arrivalAddress = arrivalAddress,
        arrivalRadiusKm = arrivalRadiusKm, departureDate = departureDate, departureTime = departureTime,
        toleranceBeforeMin = toleranceBeforeMin, toleranceAfterMin = toleranceAfterMin,
        recurrence = recurrence, maxCost = maxCost, weatherCondition = weatherCondition,
        notes = notes, status = status, isPendingSync = false
    )

    //Como Condutor
    private val _driverRides = MutableStateFlow<List<RideResponse>>(emptyList())
    val driverRides: StateFlow<List<RideResponse>> = _driverRides.asStateFlow()

    private val _driverLoading = MutableStateFlow(false)
    val driverLoading: StateFlow<Boolean> = _driverLoading.asStateFlow()

    private val _driverHasMore = MutableStateFlow(true)
    val driverHasMore: StateFlow<Boolean> = _driverHasMore.asStateFlow()

    private var driverPage = 0

    //Como Passageiro
    private val _passengerReservations = MutableStateFlow<List<ReservationResponse>>(emptyList())
    val passengerReservations: StateFlow<List<ReservationResponse>> = _passengerReservations.asStateFlow()

    private val _passengerLoading = MutableStateFlow(false)
    val passengerLoading: StateFlow<Boolean> = _passengerLoading.asStateFlow()

    private val _passengerHasMore = MutableStateFlow(true)
    val passengerHasMore: StateFlow<Boolean> = _passengerHasMore.asStateFlow()

    private var passengerPage = 0


    //RideRequests
    private val _requestsRides = MutableStateFlow<List<RideRequestResponse>>(emptyList())
    val requestsRides: StateFlow<List<RideRequestResponse>> = _requestsRides.asStateFlow()

    private val _requestLoading = MutableStateFlow(false)
    val requestLoading: StateFlow<Boolean> = _requestLoading.asStateFlow()

    private val _requestHasMore = MutableStateFlow(true)
    val requestHasMore: StateFlow<Boolean> = _requestHasMore.asStateFlow()

    private var requestPage = 0

    private val pageSize = 10

    // erro condutor
    private val _error_conductor = MutableStateFlow<String?>(null)
    val error_conductor: StateFlow<String?> = _error_conductor.asStateFlow()

    private val _error_passanger = MutableStateFlow<String?>(null)
    val error_passanger: StateFlow<String?> = _error_passanger.asStateFlow()

    private val _error_request = MutableStateFlow<String?>(null)
    val error_request: StateFlow<String?> = _error_request.asStateFlow()

    private val _cancelError = MutableStateFlow<String?>(null)
    val cancelError: StateFlow<String?> = _cancelError.asStateFlow()

    private val _cancelSuccess = MutableStateFlow<String?>(null)
    val cancelSuccess: StateFlow<String?> = _cancelSuccess.asStateFlow()

    private val _rideInfoMap = MutableStateFlow<Map<String, RideResponse>>(emptyMap())
    val rideInfoMap: StateFlow<Map<String, RideResponse>> = _rideInfoMap.asStateFlow()

    fun loadDriverRides(userId: String, reset: Boolean = false) {
        if (_driverLoading.value || (!_driverHasMore.value && !reset))
            return

        if (reset) {
            driverPage = 0
            _driverRides.value = emptyList()
            _driverHasMore.value = true
        }
        viewModelScope.launch {
            _driverLoading.value = true
            try {
                val results = RetrofitClient.rideApi.getRidesByDriverPaged(userId, driverPage, pageSize)
                if (results.size < pageSize)
                    _driverHasMore.value = false
                //_driverRides.value = _driverRides.value + results
                _driverRides.value = if (reset) results else _driverRides.value + results
                driverPage++
            } catch (e: Exception) {
                android.util.Log.e("MyRidesViewModel", "Erro condutor: ${e.message}")
                _error_conductor.value = "Erro ao carregar viagens"
            } finally {
                _driverLoading.value = false
            }
        }
    }

    fun loadPassengerReservations(userId: String, reset: Boolean = false) {
        if (_passengerLoading.value || (!_passengerHasMore.value && !reset))
            return

        if (reset) {
            passengerPage = 0
            _passengerReservations.value = emptyList()
            _passengerHasMore.value = true
        }
        viewModelScope.launch {
            _passengerLoading.value = true
            try {


                val results = RetrofitClient.reservationApi.getReservationsByPassengerPaged(userId, passengerPage, pageSize)
                if (results.size < pageSize) _passengerHasMore.value = false
                
                // Atualizar cache
                try {
                    AppDatabase.getDatabase(getApplication()).reservationDao().insertReservations(results.map { it.toEntity() })
                } catch (e: Exception) {}

                _passengerReservations.value = if (reset) results else _passengerReservations.value + results
                passengerPage++

                val rideIds = results.map { it.rideId }.distinct()
                val rideMap = mutableMapOf<String, RideResponse>()
                rideIds.forEach { id ->
                    try {
                        val ride = RetrofitClient.rideApi.getRideById(id)
                        rideMap[id] = ride
                    } catch (_: Exception) {}
                }
                _rideInfoMap.value = _rideInfoMap.value + rideMap


            } catch (e: Exception) {
                // Offline fallback
                if (reset) {
                    try {
                        val cached = AppDatabase.getDatabase(getApplication()).reservationDao().getReservationsByPassenger(userId)
                        _passengerReservations.value = cached.map { it.toResponse() }
                        _passengerHasMore.value = false
                    } catch (dbError: Exception) {
                        _error_passanger.value = "Erro ao carregar reservas offline"
                    }
                } else {
                    _error_passanger.value = "Modo offline: impossível carregar mais reservas"
                }
            } finally {
                _passengerLoading.value = false
            }
        }
    }

    fun loadRideRequests(userId: String, reset: Boolean = false) {
        if (_requestLoading.value || (!_requestHasMore.value && !reset))
            return

        if (reset) {
            requestPage = 0
            _requestsRides.value = emptyList()
            _requestHasMore.value = true
        }
        viewModelScope.launch {
            _requestLoading.value = true
            try {
                val results = RetrofitClient.rideRequestApi.getByPassengerPaged(userId, requestPage, pageSize)
                if (results.size < pageSize) _requestHasMore.value = false

                // Atualizar cache
                try {
                    AppDatabase.getDatabase(getApplication()).rideRequestDao().insertRideRequests(results.map { it.toEntity() })
                } catch (e: Exception) {}

                _requestsRides.value = if (reset) results else _requestsRides.value + results
                requestPage++
            } catch (e: Exception) {
                // Offline fallback
                if (reset) {
                    try {
                        val cached = AppDatabase.getDatabase(getApplication()).rideRequestDao().getRideRequestsByPassenger(userId)
                        _requestsRides.value = cached.map { it.toResponse() }
                        _requestHasMore.value = false
                    } catch (dbError: Exception) {
                        _error_request.value = "Erro ao carregar pedidos offline"
                    }
                } else {
                    _error_request.value = "Modo offline: impossível carregar mais pedidos"
                }
            } finally {
                _requestLoading.value = false
            }
        }
    }

    /*
    fun cancelReservation(rideId: String, reservationId: String, passengerId: String) {
        viewModelScope.launch {
            try {
                RetrofitClient.reservationApi.cancelReservation(rideId, reservationId, passengerId)
                // recarrega as reservas do passageiro
                loadPassengerReservations(passengerId, reset = true)
            } catch (e: Exception) {
                _error_passanger.value = "Erro ao cancelar reserva"
            }
        }
    }
    */

    fun cancelReservation(rideId: String, reservationId: String, passengerId: String, weatherCondition: String = "NONE") {
        viewModelScope.launch {
            try {
                RetrofitClient.reservationApi.cancelReservation(
                    rideId, reservationId, passengerId,
                    weatherCancellation = weatherCondition != "NONE"
                )
                loadPassengerReservations(passengerId, reset = true)
            } catch (e: Exception) {
                _error_passanger.value = "Erro ao cancelar reserva"
            }
        }
    }

    fun cancelRideRequest(requestId: String, userId: String) {
        viewModelScope.launch {
            try {
                RetrofitClient.rideRequestApi.cancel(requestId, userId)
                loadRideRequests(userId, reset = true)
            } catch (e: Exception) {
                _error_request.value = "Erro ao cancelar pedido"
            }
        }
    }

    fun cancelRide(rideId: String, driverUserId: String) {
        viewModelScope.launch {
            try {
                RetrofitClient.rideApi.cancelRide(rideId, driverUserId)
                _cancelSuccess.value = "Viagem cancelada e passageiros reembolsados."
                loadDriverRides(driverUserId, reset = true)
            } catch (e: Exception) {
                _cancelError.value = "Não foi possível cancelar. Verifica se faltam mais de 24h."
            }
        }
    }

    fun clearCancelMessages() {
        _cancelError.value = null
        _cancelSuccess.value = null
    }
}