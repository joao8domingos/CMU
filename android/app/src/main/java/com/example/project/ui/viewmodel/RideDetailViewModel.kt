package com.example.project.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.model.*
import com.example.project.data.remote.RetrofitClient
import com.example.project.workers.WeatherCheckWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class WeatherCondition(val label: String, val value: String) {
    NONE("Sem condição meteorológica", "NONE"),
    ONLY_IF_RAIN("Só viajo se chover", "ONLY_IF_RAIN"),
    ONLY_IF_NO_RAIN("Só viajo se não chover", "ONLY_IF_NO_RAIN")
}

data class RideDetailState(
    val ride: RideResponse? = null,
    val driverProfile: UserProfileResponse? = null,
    val weatherForecast: DayWeather? = null,
    val isRaining: Boolean = false,
    val weatherLoaded: Boolean = false,
    val passengers: List<PassengerAttendanceDto>? = null,
    val userReservation: ReservationResponse? = null,
    val userBalance: Double = 0.0,
    val selectedCondition: WeatherCondition = WeatherCondition.NONE,
    val conditionViolated: Boolean = false,
    val conditionViolationMessage: String = "",
    val isLoading: Boolean = true,
    val isReserving: Boolean = false,
    val isCancelling: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val selectedOccurrenceDate: String = "",
    val availableOccurrences: List<String> = emptyList()
)

class RideDetailViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(RideDetailState())
    val state: StateFlow<RideDetailState> = _state.asStateFlow()

    private val loadCount = java.util.concurrent.atomic.AtomicInteger(0)
    private val currentLoadSessionId = java.util.concurrent.atomic.AtomicInteger(0)

    fun loadRide(rideId: String, initialDate: String = "") {
        val userId = UserSession.userId ?: return
        val sessionId = currentLoadSessionId.incrementAndGet()
        loadCount.set(0)

        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            try {
                val rideRaw     = RetrofitClient.rideApi.getRideById(rideId)
                val occurrences = generateOccurrences(rideRaw.departureTime, rideRaw.recurrence)

                val selectedDate = if (initialDate.isNotBlank() && occurrences.contains(initialDate))
                    initialDate
                else
                    occurrences.firstOrNull() ?: ""

                val ride = if (selectedDate.isNotBlank() && rideRaw.recurrence != "NONE")
                    RetrofitClient.rideApi.getRideById(rideId, selectedDate)
                else
                    rideRaw

                if (currentLoadSessionId.get() != sessionId) return@launch

                _state.value = _state.value.copy(
                    ride                 = ride,
                    availableOccurrences = occurrences,
                    selectedOccurrenceDate = selectedDate
                )

                loadDriver(ride.driverUserId, sessionId)
                loadUserReservation(rideId, userId, sessionId, selectedDate)
                loadUserBalance(userId, sessionId)
                loadWeather(ride, sessionId)

                if (ride.driverUserId == userId) {
                    loadPassengers(rideId, userId)
                }
            } catch (e: Exception) {
                if (currentLoadSessionId.get() != sessionId) return@launch
                _state.value = _state.value.copy(
                    isLoading    = false,
                    errorMessage = "Erro ao carregar viagem"
                )
            }
        }
    }

    fun generateOccurrences(departureTime: String, recurrence: String): List<String> {
        if (recurrence == "NONE") return emptyList()
        val sdf     = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val fullSdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val start   = fullSdf.parse(departureTime) ?: return emptyList()
        val cal     = Calendar.getInstance()
        cal.time = start
        while (!cal.time.after(Date())) {
            when (recurrence) {
                "DAILY"  -> cal.add(Calendar.DAY_OF_YEAR, 1)
                "WEEKLY" -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            }
        }
        val result = mutableListOf<String>()
        repeat(14) {
            result.add(sdf.format(cal.time))
            when (recurrence) {
                "DAILY"  -> cal.add(Calendar.DAY_OF_YEAR, 1)
                "WEEKLY" -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            }
        }
        return result
    }

    fun setOccurrenceDate(date: String) {
        _state.value = _state.value.copy(selectedOccurrenceDate = date, userReservation = null)
        val rideId = _state.value.ride?.id ?: return
        val userId = UserSession.userId ?: return
        viewModelScope.launch {
            try {
                val ride = RetrofitClient.rideApi.getRideById(rideId, date)
                _state.value = _state.value.copy(ride = ride)
            } catch (_: Exception) {}
            try {
                val reservation = RetrofitClient.reservationApi.getUserReservation(rideId, userId, date)
                _state.value = _state.value.copy(userReservation = reservation)
            } catch (_: Exception) {
                _state.value = _state.value.copy(userReservation = null)
            }
        }
    }

    private fun loadDriver(driverId: String, sessionId: Int) {
        viewModelScope.launch {
            try {
                val driver = RetrofitClient.userApi.getProfile(driverId)
                if (currentLoadSessionId.get() != sessionId) return@launch
                _state.value = _state.value.copy(driverProfile = driver)
            } catch (_: Exception) {}
            if (currentLoadSessionId.get() == sessionId) checkLoadingComplete(sessionId)
        }
    }

    private fun loadPassengers(rideId: String, driverId: String) {
        viewModelScope.launch {
            try {
                val passengers = RetrofitClient.reservationApi.getActivePassengers(rideId, driverId)
                _state.value = _state.value.copy(passengers = passengers)
            } catch (_: Exception) {}
        }
    }

    private fun loadUserReservation(
        rideId: String,
        userId: String,
        sessionId: Int,
        occurrenceDate: String = ""
    ) {
        viewModelScope.launch {
            try {
                val reservation = RetrofitClient.reservationApi.getUserReservation(
                    rideId, userId, occurrenceDate
                )
                if (currentLoadSessionId.get() != sessionId) return@launch

                _state.value = _state.value.copy(userReservation = reservation)
                val condition = WeatherCondition.entries
                    .find { it.value == reservation.weatherCondition } ?: WeatherCondition.NONE
                _state.value = _state.value.copy(selectedCondition = condition)

                // NOVO: verificar se o WeatherCheckWorker já detectou violação
                // persistida nas SharedPreferences — cobre o caso offline
                val notifiedPrefs = getApplication<Application>()
                    .getSharedPreferences(WeatherCheckWorker.PREFS_NOTIFIED, Context.MODE_PRIVATE)
                val workerDetectedViolation = notifiedPrefs
                    .getBoolean(WeatherCheckWorker.conditionViolatedKey(reservation.id), false)

                if (workerDetectedViolation) {
                    val sdf = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault())
                    val departure = try { sdf.parse(_state.value.ride?.departureTime ?: "") } catch (_: Exception) { null }
                    val viagemAindaNaoAconteceu = departure != null && departure.after(java.util.Date())

                    if (viagemAindaNaoAconteceu) {
                        val msg = when (reservation.weatherCondition) {
                            "ONLY_IF_RAIN"    -> "⚠️ Não está prevista chuva. A tua reserva requer chuva para se manter."
                            "ONLY_IF_NO_RAIN" -> "⚠️ Está prevista chuva. A tua reserva requer tempo seco para se manter."
                            else -> ""
                        }
                        _state.value = _state.value.copy(
                            conditionViolated         = true,
                            conditionViolationMessage = msg
                        )
                    } else {
                        notifiedPrefs.edit()
                            .remove(WeatherCheckWorker.conditionViolatedKey(reservation.id))
                            .apply()
                    }
                }
            } catch (_: Exception) { }
            if (currentLoadSessionId.get() == sessionId) checkLoadingComplete(sessionId)
        }
    }

    private fun loadUserBalance(userId: String, sessionId: Int) {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.userApi.getBalance(userId)
                if (currentLoadSessionId.get() != sessionId) return@launch
                _state.value = _state.value.copy(userBalance = response.balance)
            } catch (_: Exception) {}
            if (currentLoadSessionId.get() == sessionId) checkLoadingComplete(sessionId)
        }
    }

    private fun loadWeather(ride: RideResponse, sessionId: Int) {
        viewModelScope.launch {
            try {
                val response = RetrofitClient.weatherApi.getForecast(
                    latitude  = ride.departureLat,
                    longitude = ride.departureLng
                )
                val targetDate = convertToIsoDate(ride.departureTime.substringBefore(" ").trim())
                val idx = response.daily.time.indexOf(targetDate).takeIf { it >= 0 } ?: 0

                val dayWeather = DayWeather(
                    date                    = response.daily.time.getOrElse(idx) { "" },
                    precipitationProbability = response.daily.precipitation_probability_max.getOrElse(idx) { 0 } ?: 0,
                    weatherCode             = response.daily.weathercode.getOrElse(idx) { 0 } ?: 0,
                    tempMax                 = response.daily.temperature_2m_max.getOrElse(idx) { 0.0 } ?: 0.0,
                    tempMin                 = response.daily.temperature_2m_min.getOrElse(idx) { 0.0 } ?: 0.0
                )

                val rainCodes = setOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99)
                val isRaining = dayWeather.precipitationProbability > 50 ||
                        dayWeather.weatherCode in rainCodes

                if (currentLoadSessionId.get() != sessionId) return@launch
                _state.value = _state.value.copy(
                    weatherForecast = dayWeather,
                    isRaining       = isRaining,
                    weatherLoaded   = true
                )
                checkWeatherConditionViolation()
            } catch (_: Exception) {
                if (currentLoadSessionId.get() != sessionId) return@launch
                _state.value = _state.value.copy(weatherLoaded = true)
            }
            if (currentLoadSessionId.get() == sessionId) checkLoadingComplete(sessionId)
        }
    }

    private fun checkLoadingComplete(sessionId: Int) {
        if (currentLoadSessionId.get() != sessionId) return
        if (loadCount.incrementAndGet() >= 4) {
            _state.value = _state.value.copy(isLoading = false)
        }
    }

    private fun checkWeatherConditionViolation() {
        val reservation = _state.value.userReservation ?: return
        val isRaining   = _state.value.isRaining
        val (violated, message) = when (reservation.weatherCondition) {
            "ONLY_IF_RAIN"    -> if (!isRaining)
                true to "⚠️ Não está prevista chuva. A tua reserva requer chuva para se manter."
            else false to ""
            "ONLY_IF_NO_RAIN" -> if (isRaining)
                true to "⚠️ Está prevista chuva. A tua reserva requer tempo seco para se manter."
            else false to ""
            else -> false to ""
        }
        _state.value = _state.value.copy(
            conditionViolated         = violated,
            conditionViolationMessage = message
        )
    }

    fun setSelectedCondition(condition: WeatherCondition) {
        _state.value = _state.value.copy(selectedCondition = condition)
    }

    fun reserve() {
        val userId = UserSession.userId ?: return
        val ride   = _state.value.ride ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(isReserving = true, errorMessage = null)
            try {
                val reservation = RetrofitClient.reservationApi.createReservation(
                    ride.id,
                    CreateReservationRequest(
                        passengerId     = userId,
                        weatherCondition = _state.value.selectedCondition.value,
                        occurrenceDate  = if (ride.recurrence != "NONE")
                            _state.value.selectedOccurrenceDate else ""
                    )
                )
                val newBalance = _state.value.userBalance - ride.cost
                _state.value = _state.value.copy(
                    isReserving      = false,
                    userReservation  = reservation,
                    userBalance      = newBalance,
                    successMessage   = "Reserva efetuada com sucesso!",
                    ride             = _state.value.ride?.copy(
                        availableSeats = (_state.value.ride!!.availableSeats - 1).coerceAtLeast(0)
                    )
                )
                checkWeatherConditionViolation()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isReserving  = false,
                    errorMessage = "Erro ao reservar. Verifica o teu saldo ou a disponibilidade."
                )
            }
        }
    }

    fun cancelReservation() {
        val userId      = UserSession.userId ?: return
        val ride        = _state.value.ride ?: return
        val reservation = _state.value.userReservation ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(isCancelling = true, errorMessage = null)
            try {
                RetrofitClient.reservationApi.cancelReservation(
                    rideId              = ride.id,
                    reservationId       = reservation.id,
                    passengerId         = userId,
                    weatherCancellation = _state.value.conditionViolated // sem alteração
                )
                loadUserBalance(userId, currentLoadSessionId.get())
                _state.value = _state.value.copy(
                    isCancelling              = false,
                    userReservation           = null,
                    conditionViolated         = false,
                    conditionViolationMessage = "",
                    successMessage            = "Reserva cancelada.",
                    ride = _state.value.ride?.copy(
                        availableSeats = _state.value.ride!!.availableSeats + 1
                    )
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isCancelling = false,
                    errorMessage = "Erro ao cancelar reserva."
                )
            }
        }
    }

    fun clearMessages() {
        _state.value = _state.value.copy(errorMessage = null, successMessage = null)
    }

    fun getWeatherDescription(weatherCode: Int): String = when (weatherCode) {
        0    -> "Céu limpo"
        1    -> "Maioritariamente limpo"
        2    -> "Parcialmente nublado"
        3    -> "Nublado"
        45, 48 -> "Nevoeiro"
        51   -> "Chuvisco fraco";  53 -> "Chuvisco moderado"; 55 -> "Chuvisco intenso"
        56, 57 -> "Chuvisco gelado"
        61   -> "Chuva fraca";     63 -> "Chuva moderada";    65 -> "Chuva forte"
        66, 67 -> "Chuva gelada"
        71   -> "Neve fraca";      73 -> "Neve moderada";     75 -> "Neve forte"
        77   -> "Granizo"
        80   -> "Aguaceiros fracos"; 81 -> "Aguaceiros moderados"; 82 -> "Aguaceiros fortes"
        85, 86 -> "Aguaceiros de neve"
        95   -> "Trovoada"
        96, 99 -> "Trovoada com granizo"
        else -> "Sem dados"
    }

    fun getWeatherEmoji(weatherCode: Int): String = when (weatherCode) {
        0        -> "☀️"
        1, 2     -> "🌤️"
        3        -> "☁️"
        45, 48   -> "🌫️"
        in 51..67 -> "🌧️"
        in 71..77 -> "🌨️"
        in 80..82 -> "🌧️"
        85, 86   -> "🌨️"
        95, 96, 99 -> "⛈️"
        else     -> "🌤️"
    }

    private fun convertToIsoDate(ddmmyyyy: String): String = try {
        val p = ddmmyyyy.split("/")
        "${p[2]}-${p[1]}-${p[0]}"
    } catch (_: Exception) { "" }
}