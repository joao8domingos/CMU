package com.example.project.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.project.data.model.UserSearchResult
import com.example.project.data.remote.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class UsersViewModel : ViewModel() {

    private val _users = MutableStateFlow<List<UserSearchResult>>(emptyList())
    val users: StateFlow<List<UserSearchResult>> = _users.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _hasMore = MutableStateFlow(true)
    val hasMore: StateFlow<Boolean> = _hasMore.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var currentQuery = ""
    private var currentPage = 0
    private val pageSize = 10

    fun newSearch(query: String) {
        if (query.isBlank()) {
            _users.value = emptyList()
            _hasMore.value = true
            return
        }
        // reset para nova pesquisa
        currentQuery = query
        currentPage = 0
        _users.value = emptyList()
        _hasMore.value = true
        loadNextPage()
    }

    fun loadNextPage() {
        if (_isLoading.value || !_hasMore.value) return

        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val results = RetrofitClient.userApi.searchUsers(
                    query = currentQuery,
                    page = currentPage,
                    size = pageSize
                )
                if (results.isEmpty() || results.size < pageSize) {
                    _hasMore.value = false  // não há mais resultados
                }
                _users.value = _users.value + results  // acumula resultados
                currentPage++
            } catch (e: Exception) {
                android.util.Log.e("UsersViewModel", "Erro: ${e.message}")
                _error.value = "Erro ao pesquisar utilizadores"
            } finally {
                _isLoading.value = false
            }
        }
    }
}