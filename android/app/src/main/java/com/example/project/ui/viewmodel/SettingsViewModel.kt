package com.example.project.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.model.UserSession
import com.example.project.data.model.UserSettingsRequest
import com.example.project.data.remote.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class Currency(val label: String) {
    EUR("Euro (€)"),
    USD("Dólar ($)"),
    GBP("Libra (£)")
}

data class SettingsState(
    val defaultSearchRadiusKm: Int = 5,
    val showRecurringOnly: Boolean = false,
    val currency: Currency = Currency.EUR,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class SettingsViewModel : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {
        val userId = UserSession.userId ?: return

        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            try {
                val response = RetrofitClient.settingsApi.getSettings(userId)
                _state.value = SettingsState(
                    defaultSearchRadiusKm = response.searchRadiusKm,
                    showRecurringOnly = response.showRecurringOnly,
                    currency = Currency.valueOf(response.currency)
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = "Erro ao carregar definições"
                )
            }
        }
    }

    private fun saveSettings() {
        val userId = UserSession.userId ?: return

        viewModelScope.launch {
            try {
                RetrofitClient.settingsApi.updateSettings(
                    userId,
                    UserSettingsRequest(
                        searchRadiusKm = _state.value.defaultSearchRadiusKm,
                        showRecurringOnly = _state.value.showRecurringOnly,
                        currency = _state.value.currency.name
                    )
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = "Erro ao guardar definições")
            }
        }
    }

    fun setDefaultSearchRadius(km: Int) {
        _state.value = _state.value.copy(defaultSearchRadiusKm = km)
        saveSettings()
    }

    fun setShowRecurringOnly(enabled: Boolean) {
        _state.value = _state.value.copy(showRecurringOnly = enabled)
        saveSettings()
    }

    fun setCurrency(currency: Currency) {
        _state.value = _state.value.copy(currency = currency)
        saveSettings()
    }
}