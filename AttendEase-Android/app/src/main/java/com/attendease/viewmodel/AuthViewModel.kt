package com.attendease.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendease.data.models.AuthData
import com.attendease.data.models.RegisterRequest
import com.attendease.data.models.UserDto
import com.attendease.data.repository.AuthRepository
import com.attendease.data.repository.Resource
import kotlinx.coroutines.launch

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _sessionState = MutableLiveData<Resource<Boolean>>()
    val sessionState: LiveData<Resource<Boolean>> = _sessionState

    private val _authState = MutableLiveData<Resource<AuthData>?>()
    val authState: LiveData<Resource<AuthData>?> = _authState

    fun checkAuthStatus() {
        if (!authRepository.isLoggedIn()) {
            _sessionState.value = Resource.Success(false)
            return
        }
        _sessionState.value = Resource.Loading
        viewModelScope.launch {
            when (val res = authRepository.verifySession()) {
                is Resource.Success -> _sessionState.value = Resource.Success(true)
                is Resource.Error -> {
                    if (res.code == 401) {
                        authRepository.logout()
                        _sessionState.value = Resource.Success(false)
                    } else {
                        // Offline fallback if cached user & token exist
                        val hasCached = authRepository.getCachedUser() != null && authRepository.isLoggedIn()
                        _sessionState.value = Resource.Success(hasCached)
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun login(identifier: String, password: String) {
        _authState.value = Resource.Loading
        viewModelScope.launch {
            _authState.value = authRepository.login(identifier, password)
        }
    }

    fun register(request: RegisterRequest) {
        _authState.value = Resource.Loading
        viewModelScope.launch {
            _authState.value = authRepository.register(request)
        }
    }

    fun clearAuthState() {
        _authState.value = null
    }

    fun getCachedUser(): UserDto? = authRepository.getCachedUser()
}
