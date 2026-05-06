package com.example.project.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.model.ReservationResponse
import com.example.project.data.model.RideResponse
import com.example.project.data.remote.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.project.data.remote.ReservationApi

class MyRidesViewModel : ViewModel() {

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

    private val pageSize = 10

    // erro condutor
    private val _error_conductor = MutableStateFlow<String?>(null)
    val error_conductor: StateFlow<String?> = _error_conductor.asStateFlow()

    private val _error_passanger = MutableStateFlow<String?>(null)
    val error_passanger: StateFlow<String?> = _error_passanger.asStateFlow()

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
                _driverRides.value = _driverRides.value + results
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
                _passengerReservations.value = _passengerReservations.value + results
                passengerPage++
            } catch (e: Exception) {
                android.util.Log.e("MyRidesViewModel", "Erro passageiro: ${e.message}")
                _error_passanger.value = "Erro ao carregar reservas"
            } finally {
                _passengerLoading.value = false
            }
        }
    }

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
}