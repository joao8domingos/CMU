package com.example.project.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.model.*
import com.example.project.data.remote.RetrofitClient
import com.example.project.data.entity.VehicleEntity
import com.example.project.data.local.AppDatabase
import com.example.project.utils.NetworkUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.InputStream
import java.util.UUID
import com.example.project.data.model.CreateReportRequest
import com.example.project.data.model.ReportReason

import com.example.project.workers.SyncWorker

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val _profileState = MutableStateFlow<ProfileState>(ProfileState.Loading)
    val profileState: StateFlow<ProfileState> = _profileState.asStateFlow()

    private val _actionState = MutableStateFlow<ActionState>(ActionState.Idle)
    val actionState: StateFlow<ActionState> = _actionState.asStateFlow()

    private val _canRate = MutableStateFlow(CanRateResponse(false, false))
    val canRate: StateFlow<CanRateResponse> = _canRate.asStateFlow()

    //Report states
    private val _reportedReasons = MutableStateFlow<Set<String>>(emptySet())
    val reportedReasons: StateFlow<Set<String>> = _reportedReasons.asStateFlow()

    private val _hasPendingWarning = MutableStateFlow(false)
    val hasPendingWarning: StateFlow<Boolean> = _hasPendingWarning.asStateFlow()

    private val _reportSuccess = MutableStateFlow(false)
    val reportSuccess: StateFlow<Boolean> = _reportSuccess.asStateFlow()

    private val _canReport = MutableStateFlow(false)
    val canReport: StateFlow<Boolean> = _canReport.asStateFlow()

    fun loadReportStatus(requesterId: String, targetId: String) {
        viewModelScope.launch {
            try {
                val status = RetrofitClient.reportApi.getReportStatus(requesterId, targetId)
                _reportedReasons.value = status.reportedReasons.toSet()
                _hasPendingWarning.value = status.hasPendingWarning
                _canReport.value = status.canReport  // ← novo
            } catch (_: Exception) { /* silent */ }
        }
    }

    fun submitReport(reporterId: String, targetId: String, reason: String) {
        viewModelScope.launch {
            try {
                RetrofitClient.reportApi.createReport(
                    CreateReportRequest(reporterId, targetId, reason)
                )
                _reportedReasons.value = _reportedReasons.value + reason
                _reportSuccess.value = true
            } catch (_: Exception) { /* silent */ }
        }
    }

    fun resetReportSuccess() { _reportSuccess.value = false }

    private var currentProfileUserId: String? = null

    fun loadProfile(userId: String) {
        // Só reinicia o estado se for um perfil diferente do atual
        if (userId != currentProfileUserId) {
            _reportedReasons.value = emptySet()
            _hasPendingWarning.value = false
            _canRate.value = CanRateResponse(false, false)
            currentProfileUserId = userId
        }

        viewModelScope.launch {
            _profileState.value = ProfileState.Loading
            try {
                val profile = RetrofitClient.userApi.getProfile(userId, UserSession.userId)
                _profileState.value = ProfileState.Success(profile)
            } catch (e: Exception) {
                android.util.Log.e("ProfileViewModel", "Erro: ${e.message}")
                _profileState.value = ProfileState.Error("Erro ao carregar perfil")
            }
        }
    }

    fun loadCanRate(targetUserId: String, currentUserId: String) {
        viewModelScope.launch {
            try {
                _canRate.value = RetrofitClient.userApi.canRate(targetUserId, currentUserId)
            } catch (_: Exception) {}
        }
    }

    fun updatePhoto(userId: String, uri: Uri, context: Context) {
        viewModelScope.launch {
            try {
                val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
                val bytes = inputStream?.readBytes() ?: return@launch
                val base64 = Base64.encodeToString(bytes, Base64.DEFAULT)
                RetrofitClient.userApi.updatePhoto(userId, PhotoRequest(base64))
                loadProfile(userId)  // recarrega o perfil
            } catch (e: Exception) {
                android.util.Log.e("ProfileViewModel", "Erro foto: ${e.message}")
            }
        }
    }

    fun addVehicle(userId: String, request: AddVehicleRequest) {
        viewModelScope.launch {
            _actionState.value = ActionState.Loading
            try {
                RetrofitClient.userApi.addVehicle(userId, request)
                _actionState.value = ActionState.Success
                loadProfile(userId)
            } catch (e: Exception) {
                // Offline fallback
                try {
                    val db = AppDatabase.getDatabase(getApplication())
                    db.vehicleDao().insertVehicle(
                        VehicleEntity(
                            id = UUID.randomUUID().toString(),
                            userId = userId,
                            brand = request.brand,
                            model = request.model,
                            plate = request.plate,
                            capacity = request.capacity,
                            photoBase64 = request.photoBase64,
                            isPendingSync = true,
                            clientCreatedAt = System.currentTimeMillis()
                        )
                    )
                    SyncWorker.enqueueWork(getApplication())
                    _actionState.value = ActionState.Success
                } catch (dbError: Exception) {
                    _actionState.value = ActionState.Error("Erro ao adicionar veículo offline")
                }
            }
        }
    }

    fun removeVehicle(userId: String, vehicleId: String) {
        viewModelScope.launch {
            try {
                RetrofitClient.userApi.removeVehicle(userId, vehicleId)
                loadProfile(userId)
            } catch (e: Exception) {
                android.util.Log.e("ProfileViewModel", "Erro ao remover veículo: ${e.message}")
            }
        }
    }

    fun submitRating(targetUserId: String, authorUserId: String, stars: Int, comment: String, role: String) {
        viewModelScope.launch {
            try {
                RetrofitClient.userApi.submitRating(
                    targetUserId,
                    RatingRequest(authorUserId, stars, comment, role)
                )
                loadProfile(targetUserId)
            } catch (e: Exception) {
                android.util.Log.e("ProfileViewModel", "Erro ao avaliar: ${e.message}")
            }
        }
    }

    fun resetActionState() {
        _actionState.value = ActionState.Idle
    }

    fun setBalance(userId: String, newBalance: Double) {
        viewModelScope.launch {
            try {
                RetrofitClient.userApi.addBalance(userId, AddBalanceRequest(newBalance))
                loadProfile(userId)
            } catch (e: Exception) {
                android.util.Log.e("ProfileViewModel", "Erro ao definir saldo: ${e.message}")
            }
        }
    }
}

sealed class ProfileState {
    object Loading : ProfileState()
    data class Success(val profile: UserProfileResponse) : ProfileState()
    data class Error(val message: String) : ProfileState()
}

sealed class ActionState {
    object Idle : ActionState()
    object Loading : ActionState()
    object Success : ActionState()
    data class Error(val message: String) : ActionState()
}