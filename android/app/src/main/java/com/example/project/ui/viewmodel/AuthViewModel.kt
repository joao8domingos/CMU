package com.example.project.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.model.LoginRequest
import com.example.project.data.model.RegisterRequest
import com.example.project.data.remote.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.project.data.model.UserSession

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    var currentUserId: String? = null
        private set

    var currentUserName: String? = null
        private set

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _sessionValidated = MutableStateFlow(false)
    val sessionValidated: StateFlow<Boolean> = _sessionValidated.asStateFlow()


    init {
        val sharedPrefs = getApplication<Application>().getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
        val savedUserId = sharedPrefs.getString("user_id", null)
        if (savedUserId != null) {
            currentUserId = savedUserId
            UserSession.userId = savedUserId
            validateSession(savedUserId)
        } else {
            _sessionValidated.value = true
        }
    }

    private fun validateSession(userId: String) {
        viewModelScope.launch {
            try {
                RetrofitClient.userApi.getProfile(userId)
                // utilizador existe, sessão válida
            } catch (e: Exception) {
                // utilizador não existe no servidor, limpar sessão
                logout()
            } finally {
                _sessionValidated.value = true
            }
        }
    }

    fun isLoggedIn(): Boolean {
        return currentUserId != null
    }

    fun logout() {
        currentUserId = null
        currentUserName = null
        UserSession.userId = null
        UserSession.userName = null
        
        getApplication<Application>()
            .getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
            
        getApplication<Application>()
            .getSharedPreferences("sync_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
            
        _authState.value = AuthState.Idle
    }

    fun login(username: String, password: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                val response = RetrofitClient.authApi.login(LoginRequest(username, password))
                if (response.success) {
                    currentUserId = response.userId
                    currentUserName = response.name

                    UserSession.userId = response.userId
                    UserSession.userName = response.name

                    getApplication<Application>()
                        .getSharedPreferences("user_prefs", Context.MODE_PRIVATE)
                        .edit()
                        .putString("user_id", response.userId)
                        .apply()

                    _authState.value = AuthState.Success(response.name ?: "")
                } else {
                    _authState.value = AuthState.Error(response.message)
                }
            } catch (e: Exception) {
                android.util.Log.e("AuthViewModel", "Erro: ${e::class.simpleName} - ${e.message}")
                _authState.value = AuthState.Error("Erro de ligação ao servidor")
            }
        }
    }

    fun register(name: String, username: String, password: String, email: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                val response = RetrofitClient.authApi.register(
                    RegisterRequest(name, username, email, password)
                )
                if (response.success) {
                    _authState.value = AuthState.Success(response.name ?: "")
                } else {
                    _authState.value = AuthState.Error(response.message)
                }
            } catch (e: Exception) {
                android.util.Log.e("AuthViewModel", "Erro: ${e::class.simpleName} - ${e.message}")
                _authState.value = AuthState.Error("Erro de ligação ao servidor")
            }
        }
    }

    fun resetState() {
        _authState.value = AuthState.Idle
    }
}

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    data class Success(val name: String) : AuthState()
    data class Error(val message: String) : AuthState()
}