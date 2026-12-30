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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _sessionState = MutableLiveData<Resource<Boolean>>()
    val sessionState: LiveData<Resource<Boolean>> = _sessionState

    private val _authState = MutableLiveData<Resource<AuthData>?>()
    val authState: LiveData<Resource<AuthData>?> = _authState

    /**
     * Checks local JWT presence on Dispatchers.IO and navigates immediately without
     * blocking cold start on /api/auth/me. Any 401 from subsequent API calls triggers
     * global session expiration redirect via AuthInterceptor + MainActivity.
     */
    fun checkAuthStatus() {
        _sessionState.value = Resource.Loading
        viewModelScope.launch {
            val hasToken = withContext(Dispatchers.IO) {
                authRepository.isLoggedIn()
            }
            _sessionState.value = Resource.Success(hasToken)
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
