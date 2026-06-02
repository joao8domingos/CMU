package com.example.project.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.model.UserSession
import com.example.project.data.model.UserSettingsRequest
import com.example.project.data.remote.RetrofitClient
import com.example.project.data.entity.SettingsEntity
import com.example.project.data.local.AppDatabase
import com.example.project.workers.SyncWorker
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
    val currency: Currency = Currency.EUR,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {
        val userId = UserSession.userId ?: return

        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            val db = AppDatabase.getDatabase(getApplication())
            val dao = db.settingsDao()
            
            // 1. Tentar ler localmente primeiro
            try {
                val localSettings = dao.getSettingsByUser(userId)
                if (localSettings != null) {
                    _state.value = SettingsState(
                        defaultSearchRadiusKm = localSettings.searchRadiusKm,
                        currency = Currency.valueOf(localSettings.currency)
                    )
                }
            } catch (e: Exception) {}

            // 2. Tentar atualizar via Retrofit
            try {
                val response = RetrofitClient.settingsApi.getSettings(userId)
                _state.value = SettingsState(
                    defaultSearchRadiusKm = response.searchRadiusKm,
                    currency = Currency.valueOf(response.currency)
                )
                // Atualiza a cache local
                dao.insertSettings(
                    SettingsEntity(
                        userId = userId,
                        searchRadiusKm = response.searchRadiusKm,
                        currency = response.currency,
                        isPendingSync = false
                    )
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(isLoading = false) // Mantém a versão local
            }
        }
    }

    private fun saveSettings() {
        val userId = UserSession.userId ?: return

        viewModelScope.launch {
            val db = AppDatabase.getDatabase(getApplication())
            val dao = db.settingsDao()
            val currentSettings = SettingsEntity(
                userId = userId,
                searchRadiusKm = _state.value.defaultSearchRadiusKm,
                currency = _state.value.currency.name,
                isPendingSync = false
            )

            try {
                RetrofitClient.settingsApi.updateSettings(
                    userId,
                    UserSettingsRequest(
                        searchRadiusKm = _state.value.defaultSearchRadiusKm,
                        currency = _state.value.currency.name
                    )
                )
                dao.insertSettings(currentSettings)
            } catch (e: Exception) {
                // Modo offline: guardar local com isPendingSync
                try {
                    dao.insertSettings(currentSettings.copy(
                        isPendingSync = true, 
                        clientUpdatedAt = System.currentTimeMillis()
                    ))
                    SyncWorker.enqueueWork(getApplication())
                } catch (dbError: Exception) {}
            }
        }
    }

    fun setDefaultSearchRadius(km: Int) {
        _state.value = _state.value.copy(defaultSearchRadiusKm = km)
        saveSettings()
    }


    fun setCurrency(currency: Currency) {
        _state.value = _state.value.copy(currency = currency)
        saveSettings()
    }
}