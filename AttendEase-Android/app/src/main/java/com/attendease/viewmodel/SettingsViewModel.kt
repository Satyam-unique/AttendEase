package com.attendease.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.attendease.data.models.UpdateProfileRequest
import com.attendease.data.models.UserDto
import com.attendease.data.repository.AuthRepository
import com.attendease.data.repository.Resource
import kotlinx.coroutines.launch

class SettingsViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _profileState = MutableLiveData<Resource<UserDto>>()
    val profileState: LiveData<Resource<UserDto>> = _profileState

    private val _updateState = MutableLiveData<Resource<UserDto>?>()
    val updateState: LiveData<Resource<UserDto>?> = _updateState

    fun loadProfile() {
        val cached = authRepository.getCachedUser()
        if (cached != null) {
            _profileState.value = Resource.Success(cached)
        } else {
            _profileState.value = Resource.Loading
        }
        viewModelScope.launch {
            val res = authRepository.getProfile()
            if (res is Resource.Success || cached == null) {
                _profileState.value = res
            }
        }
    }

    fun updateProfile(name: String?, college: String?, course: String?, attendanceTarget: Int?) {
        _updateState.value = Resource.Loading
        viewModelScope.launch {
            val res = authRepository.updateProfile(
                UpdateProfileRequest(
                    name = name,
                    college = college,
                    course = course,
                    attendanceTarget = attendanceTarget
                )
            )
            _updateState.value = res
            if (res is Resource.Success) {
                _profileState.value = res
            }
        }
    }

    fun clearUpdateState() {
        _updateState.value = null
    }

    fun logout() {
        authRepository.logout()
    }
}
