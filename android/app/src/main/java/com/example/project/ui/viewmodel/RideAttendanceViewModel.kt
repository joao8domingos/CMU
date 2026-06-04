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
    val occurrences: Map<String, List<PassengerUiState>> = emptyMap(),
    val isRecurring: Boolean = false,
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
                val occurrencesMap = RetrofitClient.reservationApi.getOccurrences(rideId, driverUserId)
                android.util.Log.d("RideAttendance", "occurrencesMap: $occurrencesMap")

                // é recorrente se tiver pelo menos uma chave não vazia
                val isRecurring = occurrencesMap.keys.any { it.isNotBlank() }

                if (!isRecurring) {
                    val passengers = RetrofitClient.reservationApi.getActivePassengers(rideId, driverUserId)
                    _state.value = _state.value.copy(
                        isLoading = false,
                        isRecurring = false,
                        passengers = passengers.map {
                            PassengerUiState(
                                reservationId = it.reservationId,
                                passengerName = it.passengerName,
                                attended = it.attended
                            )
                        }
                    )
                } else {
                    val occurrences = occurrencesMap.mapValues { (_, passengers) ->
                        passengers.map {
                            PassengerUiState(
                                reservationId = it.reservationId,
                                passengerName = it.passengerName,
                                attended = it.attended
                            )
                        }
                    }
                    _state.value = _state.value.copy(
                        isLoading = false,
                        isRecurring = true,
                        occurrences = occurrences
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("RideAttendance", "Erro: ${e.message}")
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = "Erro ao carregar passageiros"
                )
            }
        }
    }

    fun updatePin(reservationId: String, pin: String) {
        if (_state.value.isRecurring) {
            _state.value = _state.value.copy(
                occurrences = _state.value.occurrences.mapValues { (_, passengers) ->
                    passengers.map { p ->
                        if (p.reservationId == reservationId) p.copy(pinInput = pin, error = null) else p
                    }
                }
            )
        } else {
            _state.value = _state.value.copy(
                passengers = _state.value.passengers.map { p ->
                    if (p.reservationId == reservationId) p.copy(pinInput = pin, error = null) else p
                }
            )
        }
    }


    fun confirmAttendance(rideId: String, reservationId: String) {
        val driverUserId = UserSession.userId ?: return

        // procura o passageiro em passengers ou em occurrences
        val passenger = if (_state.value.isRecurring) {
            _state.value.occurrences.values.flatten().find { it.reservationId == reservationId }
        } else {
            _state.value.passengers.find { it.reservationId == reservationId }
        } ?: return

        // marca como a confirmar
        fun updateConfirming(confirming: Boolean, error: String? = null, success: Boolean = false) {
            if (_state.value.isRecurring) {
                _state.value = _state.value.copy(
                    occurrences = _state.value.occurrences.mapValues { (_, passengers) ->
                        passengers.map { p ->
                            if (p.reservationId == reservationId) {
                                if (success) p.copy(attended = true, isConfirming = false, pinInput = "")
                                else p.copy(isConfirming = confirming, error = error)
                            } else p
                        }
                    }
                )
            } else {
                _state.value = _state.value.copy(
                    passengers = _state.value.passengers.map { p ->
                        if (p.reservationId == reservationId) {
                            if (success) p.copy(attended = true, isConfirming = false, pinInput = "")
                            else p.copy(isConfirming = confirming, error = error)
                        } else p
                    }
                )
            }
        }

        updateConfirming(true)

        viewModelScope.launch {
            try {
                val response = RetrofitClient.reservationApi.confirmAttendance(
                    rideId,
                    reservationId,
                    ConfirmAttendanceRequest(driverUserId, passenger.pinInput)
                )
                if (response.success) {
                    updateConfirming(false, success = true)
                } else {
                    updateConfirming(false, error = response.message)
                }
            } catch (e: Exception) {
                updateConfirming(false, error = "Erro de ligação")
            }
        }
    }
}