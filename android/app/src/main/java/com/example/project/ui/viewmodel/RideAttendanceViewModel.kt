package com.example.project.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.model.ConfirmAttendanceRequest
import com.example.project.data.model.UserSession
import com.example.project.data.remote.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PassengerUiState(
    val reservationId: String,
    val passengerName: String,
    val attended: Boolean?,
    val pinInput: String = "",
    val isConfirming: Boolean = false,
    val error: String? = null
)

data class RideAttendanceState(
    val passengers: List<PassengerUiState> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)

class RideAttendanceViewModel : ViewModel() {

    private val _state = MutableStateFlow(RideAttendanceState())
    val state: StateFlow<RideAttendanceState> = _state.asStateFlow()

    fun loadPassengers(rideId: String) {
        val driverUserId = UserSession.userId ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)
            try {
                val passengers = RetrofitClient.reservationApi.getActivePassengers(rideId, driverUserId)
                _state.value = _state.value.copy(
                    isLoading = false,
                    passengers = passengers.map {
                        PassengerUiState(
                            reservationId = it.reservationId,
                            passengerName = it.passengerName,
                            attended = it.attended
                        )
                    }
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = "Erro ao carregar passageiros"
                )
            }
        }
    }

    fun updatePin(reservationId: String, pin: String) {
        _state.value = _state.value.copy(
            passengers = _state.value.passengers.map { p ->
                if (p.reservationId == reservationId) p.copy(pinInput = pin, error = null) else p
            }
        )
    }

    fun confirmAttendance(rideId: String, reservationId: String) {
        val driverUserId = UserSession.userId ?: return
        val passenger = _state.value.passengers.find { it.reservationId == reservationId } ?: return

        _state.value = _state.value.copy(
            passengers = _state.value.passengers.map { p ->
                if (p.reservationId == reservationId) p.copy(isConfirming = true, error = null) else p
            }
        )

        viewModelScope.launch {
            try {
                val response = RetrofitClient.reservationApi.confirmAttendance(
                    rideId,
                    reservationId,
                    ConfirmAttendanceRequest(driverUserId, passenger.pinInput)
                )
                _state.value = _state.value.copy(
                    passengers = _state.value.passengers.map { p ->
                        if (p.reservationId == reservationId) {
                            if (response.success)
                                p.copy(attended = true, isConfirming = false, pinInput = "")
                            else
                                p.copy(isConfirming = false, error = response.message)
                        } else p
                    }
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    passengers = _state.value.passengers.map { p ->
                        if (p.reservationId == reservationId)
                            p.copy(isConfirming = false, error = "Erro de ligação")
                        else p
                    }
                )
            }
        }
    }
}