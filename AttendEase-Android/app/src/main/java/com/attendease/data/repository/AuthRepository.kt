package com.attendease.data.repository

import com.attendease.data.api.ApiService
import com.attendease.data.models.AuthData
import com.attendease.data.models.LoginRequest
import com.attendease.data.models.RegisterRequest
import com.attendease.data.models.UpdateProfileRequest
import com.attendease.data.models.UserDto
import com.attendease.utils.NetworkUtils
import com.attendease.utils.SessionManager

class AuthRepository(
    private val apiService: ApiService,
    private val sessionManager: SessionManager
) {
    suspend fun register(request: RegisterRequest): Resource<AuthData> {
        val result = NetworkUtils.safeApiCall(
            apiCall = { apiService.register(request) },
            transform = { it.data ?: throw IllegalStateException("Missing auth payload") }
        )
        if (result is Resource.Success) {
            sessionManager.saveSession(result.data.token, result.data.user)
        }
        return result
    }

    suspend fun login(identifier: String, password: String): Resource<AuthData> {
        val result = NetworkUtils.safeApiCall(
            apiCall = { apiService.login(LoginRequest(identifier.trim(), password)) },
            transform = { it.data ?: throw IllegalStateException("Missing auth payload") }
        )
        if (result is Resource.Success) {
            sessionManager.saveSession(result.data.token, result.data.user)
        }
        return result
    }

    suspend fun verifySession(): Resource<UserDto> {
        val result = NetworkUtils.safeApiCall(
            apiCall = { apiService.getMe() },
            transform = { it.data?.user ?: throw IllegalStateException("Missing user payload") }
        )
        if (result is Resource.Success) {
            sessionManager.saveUser(result.data)
        }
        return result
    }

    suspend fun getProfile(): Resource<UserDto> {
        val result = NetworkUtils.safeApiCall(
            apiCall = { apiService.getProfile() },
            transform = { it.data?.user ?: throw IllegalStateException("Missing user payload") }
        )
        if (result is Resource.Success) {
            sessionManager.saveUser(result.data)
        }
        return result
    }

    suspend fun updateProfile(request: UpdateProfileRequest): Resource<UserDto> {
        val result = NetworkUtils.safeApiCall(
            apiCall = { apiService.updateProfile(request) },
            transform = { it.data?.user ?: throw IllegalStateException("Missing user payload") }
        )
        if (result is Resource.Success) {
            sessionManager.saveUser(result.data)
        }
        return result
    }

    fun getCachedUser(): UserDto? = sessionManager.getUser()

    fun isLoggedIn(): Boolean = sessionManager.isLoggedIn()

    fun logout() {
        sessionManager.clearSession()
    }
}
