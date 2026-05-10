package com.example.project.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.model.FavoriteLocationResponse
import com.example.project.data.model.RideResponse
import com.example.project.data.model.UserSession
import com.example.project.data.remote.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.project.data.model.RideRequestResponse

private const val PAGE_SIZE = 10

data class SearchRideState(
    // Filtros de localização
    val departureAddress: String = "",
    val departureLat: Double = 0.0,
    val departureLng: Double = 0.0,
    val departureRadiusKm: Int = 5,

    val arrivalAddress: String = "",
    val arrivalLat: Double = 0.0,
    val arrivalLng: Double = 0.0,
    val arrivalRadiusKm: Int = 5,

    // Filtros de data/hora
    val date: String = "",       // "dd/MM/yyyy"
    val timeFrom: String = "",   // "HH:mm"
    val timeTo: String = "",     // "HH:mm"

    // Resultados
    val rides: List<RideResponse> = emptyList(),
    val favoriteLocations: List<FavoriteLocationResponse> = emptyList(),

    // Paginação
    val currentPage: Int = 0,
    val hasMore: Boolean = false,

    // Estados
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val hasSearched: Boolean = false,

    val rideRequests: List<RideRequestResponse> = emptyList(),
)

class SearchRideViewModel : ViewModel() {

    private val _state = MutableStateFlow(SearchRideState())
    val state: StateFlow<SearchRideState> = _state.asStateFlow()

    init {
        loadDefaultSettings()
        loadFavoriteLocations()
        loadRideRequests()
    }

    private fun loadDefaultSettings() {
        val userId = UserSession.userId ?: return
        viewModelScope.launch {
            try {
                val settings = RetrofitClient.settingsApi.getSettings(userId)
                _state.value = _state.value.copy(
                    departureRadiusKm = settings.searchRadiusKm,
                    arrivalRadiusKm = settings.searchRadiusKm
                )
            } catch (_: Exception) {}
        }
    }

    private fun loadFavoriteLocations() {
        val userId = UserSession.userId ?: return
        viewModelScope.launch {
            try {
                val favorites = RetrofitClient.rideApi.getFavoriteLocations(userId)
                _state.value = _state.value.copy(favoriteLocations = favorites)
            } catch (_: Exception) {}
        }
    }

    fun setDepartureLocation(address: String, lat: Double, lng: Double) {
        _state.value = _state.value.copy(
            departureAddress = address, departureLat = lat, departureLng = lng
        )
    }

    fun setArrivalLocation(address: String, lat: Double, lng: Double) {
        _state.value = _state.value.copy(
            arrivalAddress = address, arrivalLat = lat, arrivalLng = lng
        )
    }

    fun clearArrival() {
        _state.value = _state.value.copy(
            arrivalAddress = "", arrivalLat = 0.0, arrivalLng = 0.0
        )
    }

    fun setDepartureRadius(km: Int) {
        _state.value = _state.value.copy(departureRadiusKm = km)
    }

    fun setArrivalRadius(km: Int) {
        _state.value = _state.value.copy(arrivalRadiusKm = km)
    }

    fun setDate(date: String) {
        _state.value = _state.value.copy(date = date)
    }

    fun clearDate() {
        _state.value = _state.value.copy(date = "", timeFrom = "", timeTo = "")
    }

    fun setTimeFrom(time: String) {
        _state.value = _state.value.copy(timeFrom = time)
    }

    fun setTimeTo(time: String) {
        _state.value = _state.value.copy(timeTo = time)
    }

    fun search() {
        val s = _state.value
        if (s.departureLat == 0.0 && s.departureLng == 0.0) {
            _state.value = s.copy(errorMessage = "Define o ponto de partida")
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoading = true, errorMessage = null,
                rides = emptyList(), currentPage = 0
            )
            try {
                val results = fetchPage(0)
                _state.value = _state.value.copy(
                    isLoading = false,
                    rides = results,
                    currentPage = 0,
                    hasMore = results.size == PAGE_SIZE,
                    hasSearched = true
                )
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = "Erro na pesquisa. Verifica a ligação."
                )
            }
        }
    }

    fun loadMore() {
        val s = _state.value
        if (s.isLoadingMore || !s.hasMore) return
        viewModelScope.launch {
            val nextPage = s.currentPage + 1
            _state.value = s.copy(isLoadingMore = true)
            try {
                val results = fetchPage(nextPage)
                _state.value = _state.value.copy(
                    isLoadingMore = false,
                    rides = _state.value.rides + results,
                    currentPage = nextPage,
                    hasMore = results.size == PAGE_SIZE
                )
            } catch (_: Exception) {
                _state.value = _state.value.copy(isLoadingMore = false)
            }
        }
    }

    private suspend fun fetchPage(page: Int): List<RideResponse> {
        val s = _state.value
        return RetrofitClient.rideApi.searchRides(
            departureLat = s.departureLat,
            departureLng = s.departureLng,
            departureRadiusKm = s.departureRadiusKm.toDouble(),
            arrivalLat = if (s.arrivalLat != 0.0) s.arrivalLat else null,
            arrivalLng = if (s.arrivalLng != 0.0) s.arrivalLng else null,
            arrivalRadiusKm = s.arrivalRadiusKm.toDouble(),
            date = s.date.ifBlank { null },
            timeFrom = s.timeFrom.ifBlank { null },
            timeTo = s.timeTo.ifBlank { null },
            page = page,
            size = PAGE_SIZE
        )
    }

    private fun loadRideRequests() {
        viewModelScope.launch {
            try {
                val requests = RetrofitClient.rideRequestApi.getAllActive()
                _state.value = _state.value.copy(rideRequests = requests)
            } catch (_: Exception) {}
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }
}